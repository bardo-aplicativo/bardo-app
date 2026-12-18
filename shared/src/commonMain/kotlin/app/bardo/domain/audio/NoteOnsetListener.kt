package app.bardo.domain.audio

import app.bardo.concurrency.guarded
import app.bardo.concurrency.newGuard
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * Listens to the raw sound of the microphone ([PitchDetector.Listener.onSamples]) and gives one
 * [NoteOnset] for each note plucked: when it was plucked and which note it gave. For the melodies that
 * play along in time (decided on 2026-12-15, approved for this protected zone): unlike
 * [StringStrikeListener] it does not wait for one expected note, it keeps listening and says when
 * each note started. New file; the other detectors do not change. Protected zone (CLAUDE.md, section 7).
 *
 * - **Pluck:** found as in [ChordStrumListener]: the volume of one hop (≈ 23 ms) rises by
 *   [ONSET_RISE_DB] above the quietest of the last [FLOOR_HOPS] hops since the pluck before, above
 *   silence, at least [MIN_GAP_SECONDS] after it; inside that hop, the first [BLOCK_SAMPLES]-sample
 *   block whose volume doubles the level before gives the moment.
 * - **Note:** from [SKIP_SECONDS] after the pluck, [WINDOWS] YIN windows ([PitchDefaults.BUFFER_SIZE]
 *   samples, [PitchDefaults.HOP_SIZE] apart) with the same filter as the rest of the app (confidence
 *   and silence, [PitchDefaults]); the note is the median of the windows that found one. The result
 *   arrives about 0.15 s after the pluck. If the next pluck comes sooner, fewer windows are used.
 *
 * - **The reference track in the speaker** (since 2026-12-17, [echo]): a note that is not louder than
 *   the track alone by [StrumEcho.MARGIN_DB] comes out with [NoteOnset.underTrack].
 *
 * [onNote] is called on the thread that delivers the sound.
 */
class NoteOnsetListener(
    private val onNote: (NoteOnset) -> Unit,
) : PitchDetector.Listener {
    private val guard = newGuard()
    private val yin = YinPitch()

    private var sampleRate = 0
    private var buffer = FloatArray(0)
    private var heard = 0L
    private val hopLevels = ArrayDeque<Double>()
    private var lastOnsetAt: Long? = null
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
            val gapOk = lastOnsetAt?.let { hopStart - it >= MIN_GAP_SECONDS * sampleRate } ?: true
            val floor = hopLevels.minOrNull()
            if (gapOk) {
                hopLevels.addLast(level)
                if (hopLevels.size > FLOOR_HOPS) hopLevels.removeFirst()
            }

            if (floor != null && gapOk && level > SILENCE_DB && level - floor >= ONSET_RISE_DB) {
                val at = hopStart + firstLoudBlock(samples, count, floor)
                pending?.let { analyze(it, until = at) }
                pending = at
                lastOnsetAt = at
                hopLevels.clear()
            }

            pending?.let { at -> if (heard >= at + neededSamples()) analyze(at, until = heard) }
        }
    }

    private fun start(rate: Int) {
        sampleRate = rate
        buffer = FloatArray(neededSamples() + samples(0.5))
        heard = 0
        hopLevels.clear()
        lastOnsetAt = null
        pending = null
    }

    /** From the pluck to the end of the last window. */
    private fun neededSamples(): Int = samples(SKIP_SECONDS) + PitchDefaults.BUFFER_SIZE + (WINDOWS - 1) * PitchDefaults.HOP_SIZE

    private fun analyze(at: Long, until: Long) {
        pending = null
        val from = at + samples(SKIP_SECONDS)
        val readings = (0 until WINDOWS).mapNotNull { w ->
            val start = from + w.toLong() * PitchDefaults.HOP_SIZE
            if (start + PitchDefaults.BUFFER_SIZE > until) return@mapNotNull null
            val window = FloatArray(PitchDefaults.BUFFER_SIZE) { buffer[((start + it) % buffer.size).toInt()] }
            SlidingPitchAnalyzer.toReading(yin.analyze(window, sampleRate.toFloat()), PitchDefaults.MIN_PROBABILITY, PitchDefaults.SILENCE_RMS)
        }
        val notes = readings.mapNotNull { it.frequencyHz }
        val note = notes.sorted().getOrNull(notes.size / 2)
        val level = readings.maxOfOrNull { it.levelDb } ?: PitchDefaults.SILENCE_DB
        val heardEcho = echoHeard
        val under = heardEcho != null && level < heardEcho.levelDb + StrumEcho.MARGIN_DB
        onNote(NoteOnset(at.toDouble() / sampleRate, if (under) null else note, level, underTrack = under))
    }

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

        /** PROVISIONAL. How much one hop must rise above the quiet before it to be a pluck (as a strum). */
        const val ONSET_RISE_DB = 6.0

        /** The quietest of this many recent hops (≈ 0.2 s) is the level a pluck rises from. */
        const val FLOOR_HOPS = 8

        /** PROVISIONAL. A new note only after this: shorter than an eighth note at 120 beats per minute. */
        const val MIN_GAP_SECONDS = 0.12

        /** Blocks of ≈ 1.5 ms to find when the pluck started inside a hop. */
        const val BLOCK_SAMPLES = 64

        /** PROVISIONAL. The pick noise at the start is left out. */
        const val SKIP_SECONDS = 0.03

        /** PROVISIONAL. YIN windows looked at after each pluck. */
        const val WINDOWS = 3
    }
}
