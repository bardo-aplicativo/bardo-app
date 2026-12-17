package app.bardo.domain.audio

import app.bardo.concurrency.guarded
import app.bardo.concurrency.newGuard
import app.bardo.domain.Chord
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * Listens to the raw sound of the microphone ([PitchDetector.Listener.onSamples]) and gives one
 * [Strum] each time the whole [chord] is strummed: when it started and whether it was right
 * ([ChordStrumChecker]). Unlike [StringStrikeListener], it keeps listening: one result per strum,
 * for playing along in time. Protected zone (CLAUDE.md, section 7).
 *
 * - **Strum:** the volume of one hop (≈ 23 ms) rises by [ONSET_RISE_DB] above the quietest of the
 *   last [FLOOR_HOPS] hops since the strum before, above silence, at least [MIN_GAP_SECONDS] after it.
 * - **When:** inside that hop, the first [BLOCK_SAMPLES]-sample block whose volume doubles the level
 *   before: a few milliseconds of precision, for checking the timing.
 * - **What:** the sound from [SKIP_SECONDS] after the strum (the pick noise is over and every string
 *   is ringing) and [WINDOW_SECONDS] long goes to [SpectrumPeaks] and [ChordStrumChecker]. The result
 *   arrives about half a second after the strum. If the next strum comes sooner, the shorter stretch is used.
 *
 * - **The reference track in the speaker** (since 2026-12-17, [echo]): once the track alone has been
 *   measured, a strum that is not louder than it by [StrumEcho.MARGIN_DB] comes out with
 *   [Strum.underTrack] (it may be only the track), and the chord check knows how loud the track's notes are.
 *
 * [onStrum] is called on the thread that delivers the sound.
 */
class ChordStrumListener(
    private val chord: Chord,
    private val onStrum: (Strum) -> Unit,
) : PitchDetector.Listener {
    private val guard = newGuard()

    private var sampleRate = 0
    private var buffer = FloatArray(0)
    private var heard = 0L
    private val hopLevels = ArrayDeque<Double>()
    private var lastStrumAt: Long? = null
    private var pending: Long? = null
    private var echoHeard: StrumEcho? = null

    /** The reference track heard alone ([StrumEcho]), or null with no track (or headphones). */
    var echo: StrumEcho?
        get() = guard.guarded { echoHeard }
        set(value) = guard.guarded { echoHeard = value }

    override fun onReading(reading: PitchReading) = Unit

    override fun onSamples(samples: FloatArray, count: Int, sampleRate: Int) {
        guard.guarded {
            if (this.sampleRate != sampleRate) start(sampleRate)
            val hopStart = heard
            for (i in 0 until count) buffer[((heard + i) % buffer.size).toInt()] = samples[i]
            heard += count

            val level = levelDb(samples, 0, count)
            // While a strum is still forming (the pick crossing the strings) its hops are not a reference.
            val gapOk = lastStrumAt?.let { hopStart - it >= MIN_GAP_SECONDS * sampleRate } ?: true
            val floor = hopLevels.minOrNull()
            if (gapOk) {
                hopLevels.addLast(level)
                if (hopLevels.size > FLOOR_HOPS) hopLevels.removeFirst()
            }

            if (floor != null && gapOk && level > SILENCE_DB && level - floor >= ONSET_RISE_DB) {
                val at = hopStart + firstLoudBlock(samples, count, floor)
                pending?.let { analyze(it, until = at) }
                pending = at
                lastStrumAt = at
                // The next strum rises from the level of this one, not from the quiet before it.
                hopLevels.clear()
            }

            pending?.let { at ->
                if (heard >= at + samples(SKIP_SECONDS) + samples(WINDOW_SECONDS)) analyze(at, until = heard)
            }
        }
    }

    private fun start(rate: Int) {
        sampleRate = rate
        buffer = FloatArray(samples(SKIP_SECONDS + WINDOW_SECONDS + 0.5))
        heard = 0
        hopLevels.clear()
        lastStrumAt = null
        pending = null
    }

    private fun analyze(at: Long, until: Long) {
        pending = null
        val from = at + samples(SKIP_SECONDS)
        val count = minOf(until - from, samples(WINDOW_SECONDS).toLong(), buffer.size.toLong()).toInt()
        val atSeconds = at.toDouble() / sampleRate
        if (count < samples(MIN_WINDOW_SECONDS)) {
            onStrum(Strum(atSeconds, StrumCheck.NotHeard, levelDb = PitchDefaults.SILENCE_DB))
            return
        }
        val stretch = FloatArray(count) { buffer[((from + it) % buffer.size).toInt()] }
        val level = levelDb(stretch, 0, count)
        val peaks = SpectrumPeaks.find(stretch, sampleRate)
        val heardEcho = echoHeard
        val strum = if (heardEcho != null && level < heardEcho.levelDb + StrumEcho.MARGIN_DB) {
            Strum(atSeconds, StrumCheck.NotHeard, level, peaks, underTrack = true)
        } else {
            Strum(atSeconds, ChordStrumChecker.check(chord, peaks, heardEcho), level, peaks)
        }
        onStrum(strum)
    }

    /** Where, inside this hop, the sound first doubles the level before the strum. */
    private fun firstLoudBlock(samples: FloatArray, count: Int, floorDb: Double): Int {
        val threshold = 2 * 10.0.pow(floorDb / 20)
        var start = 0
        while (start < count) {
            val end = minOf(count, start + BLOCK_SAMPLES)
            if (rms(samples, start, end) >= threshold) return start
            start = end
        }
        return 0
    }

    private fun samples(seconds: Double): Int = (seconds * sampleRate).roundToInt()

    private fun rms(samples: FloatArray, from: Int, to: Int): Double {
        var sum = 0.0
        for (i in from until to) sum += samples[i].toDouble() * samples[i]
        return if (to > from) sqrt(sum / (to - from)) else 0.0
    }

    private fun levelDb(samples: FloatArray, from: Int, to: Int): Double {
        val r = rms(samples, from, to)
        return if (r > 0) 20 * log10(r) else PitchDefaults.SILENCE_DB
    }

    companion object {
        /** Same silence limit as the pitch detector (CLAUDE.md, section 4), in decibels. */
        val SILENCE_DB: Double = 20.0 * log10(PitchDefaults.SILENCE_RMS.toDouble())

        /** PROVISIONAL. How much one hop must rise above the quiet before it to be a strum (twice the amplitude). */
        const val ONSET_RISE_DB = 6.0

        /** The quietest of this many recent hops (≈ 0.2 s) is the level a strum rises from. */
        const val FLOOR_HOPS = 8

        /** A strum lasts a little (the pick crosses six strings): a new one only after this. */
        const val MIN_GAP_SECONDS = 0.15

        /** Blocks of ≈ 1.5 ms to find when the strum started inside a hop. */
        const val BLOCK_SAMPLES = 64

        /** The pick noise at the start is left out of the check. */
        const val SKIP_SECONDS = 0.06

        /** How much sound is checked: long enough to tell apart notes a semitone apart. */
        const val WINDOW_SECONDS = 0.35

        /** Below this much sound (the next strum came too soon) the strum cannot be checked. */
        const val MIN_WINDOW_SECONDS = 0.1
    }
}
