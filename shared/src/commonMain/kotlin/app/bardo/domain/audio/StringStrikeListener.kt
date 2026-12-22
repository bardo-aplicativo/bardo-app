package app.bardo.domain.audio

import app.bardo.concurrency.guarded
import app.bardo.concurrency.newGuard
import app.bardo.domain.GuitarString
import app.bardo.domain.StringTarget
import kotlin.math.abs
import kotlin.math.log10

/**
 * Listens to the readings of one string and gives one [StringCheckResult] per pluck
 * (docs/componentes.md, sections 2 and 3). Protected zone (CLAUDE.md, section 7).
 *
 * Reviewed in 2026-12-09, after the team saw right strings marked wrong and plucks not heard. Both
 * came from the string played before, still ringing when the next one is plucked:
 *
 * - **What was already ringing:** the notes heard clearly in the first [LEARN_READINGS] readings
 *   (and their octaves) are the strings still sounding from before. Hearing them again after a pluck
 *   is not a mistake by the student: the listener keeps waiting.
 * - **Pluck:** the volume rises by [ONSET_RISE_DB] above the quietest of the last [FLOOR_READINGS]
 *   readings, above silence. If the expected note itself was already ringing ("Repetir esta corda"),
 *   it must rise by [STRONG_ONSET_RISE_DB], so the old string ringing on is not taken as a new pluck.
 *   A softer pluck, which a ringing string hides, also counts when the expected note appears steady.
 * - **Attack:** the [ATTACK_READINGS] readings right after the pluck still hold the sound from
 *   before in their window: they are skipped.
 * - **Steady note:** a note counts when [EXPECTED_STEADY_READINGS] readings in a row agree and it
 *   is the expected note (correct), or when [STEADY_READINGS] agree and it is another note, which
 *   goes to [StringChecker] (wrong). Saying "wrong" needs more evidence than saying "right".
 * - **No clear note:** if [NO_CLEAR_NOTE_READINGS] readings pass after the pluck with no steady
 *   note, the string is wrong with [StringErrorType.MUTED]. If the only notes heard were the strings
 *   already ringing, the pluck is forgotten and the listener waits for the next one.
 * - **Silence:** gives no result; the listener keeps waiting.
 *
 * Reviewed in 2026-12-18, after the team still saw right strings marked wrong or "não ouvi" in the
 * string-by-string practice (`StringStrikeBenchTest`). With the string before still ringing, YIN reads
 * the period the two notes share (B3 and E4 repeat together every E2 period), half or a quarter of the
 * new note, or no clear note at all:
 *
 * - **Fraction of the expected note:** such a reading is the expected note ([unfold]), unless the
 *   spectrum shows a new string below it ([lowerStringRose]).
 * - **Spectrum:** with the raw sound ([onSamples]), the expected note also counts as right when its
 *   peak rises after the pluck ([expectedRoseAlone]), even if YIN finds no clear note. The spectrum only
 *   ever says "right"; a wrong note still needs YIN. Without samples, all as before.
 *
 * After the first result it ignores everything else: create a new listener for the next string.
 * [onResult] is called on the thread that delivers the readings.
 */
class StringStrikeListener(
    private val target: StringTarget.Play,
    private val onResult: (StringCheckResult) -> Unit,
) : PitchDetector.Listener {
    private val guard = newGuard()

    private val recentLevels = ArrayDeque<Double>()
    private val ringing = mutableListOf<Double>()
    private val steady = ArrayList<Double>()
    private var heardSinceStart = 0
    private var readingsSincePluck: Int? = null
    private var heardOnlyRinging = true
    private var heardRingingAfterPluck = false
    private var done = false

    // The raw sound (onSamples), for the spectrum check below. Empty if the detector gives no samples.
    private var sound = FloatArray(0)
    private var soundRate = 0
    private var soundFilled = 0
    private var samplesSincePluck = 0
    private var beforePluck: List<SpectralPeak>? = null
    private var spectrumAgrees = 0

    override fun onSamples(samples: FloatArray, count: Int, sampleRate: Int) {
        guard.guarded {
            if (done || count <= 0) return
            if (sampleRate != soundRate) {
                soundRate = sampleRate
                sound = FloatArray((sampleRate * (SPECTRUM_SECONDS + BEFORE_GAP_SECONDS)).toInt())
                soundFilled = 0
            }
            val n = minOf(count, sound.size)
            sound.copyInto(sound, 0, n, sound.size)
            samples.copyInto(sound, sound.size - n, count - n, count)
            soundFilled = minOf(sound.size, soundFilled + n)
            if (readingsSincePluck != null) samplesSincePluck += n
        }
    }

    override fun onReading(reading: PitchReading) {
        guard.guarded {
            if (done) return
            heardSinceStart++
            val sincePluck = readingsSincePluck
            if (sincePluck == null) {
                beforePluck(reading)
            } else {
                readingsSincePluck = sincePluck + 1
                if (sincePluck + 1 >= ATTACK_READINGS) afterPluck(reading, sincePluck + 1)
            }
        }
    }

    private fun beforePluck(reading: PitchReading) {
        val floor = recentLevels.minOrNull()
        recentLevels.addLast(reading.levelDb)
        if (recentLevels.size > FLOOR_READINGS) recentLevels.removeFirst()

        val expectedRinging = isRinging(target.expectedFrequencyHz)
        val rise = if (expectedRinging) STRONG_ONSET_RISE_DB else ONSET_RISE_DB
        if (floor != null && reading.levelDb > SILENCE_DB && reading.levelDb - floor >= rise) {
            readingsSincePluck = 0
            samplesSincePluck = 0
            spectrumAgrees = 0
            beforePluck = spectrumBeforePluck()
            steady.clear()
            heardOnlyRinging = true
            heardRingingAfterPluck = false
            return
        }

        val heard = reading.frequencyHz
        if (heard == null) {
            steady.clear()
            return
        }
        addSteady(heard)
        if (heardSinceStart <= LEARN_READINGS) {
            // Still learning what was already sounding when this string's turn began.
            if (steady.size >= 2 && !isRinging(heard)) ringing += median(steady)
            return
        }
        // A softer pluck that a ringing string hides: the expected note, steady, counts by itself.
        if (!expectedRinging && steady.size >= EXPECTED_STEADY_READINGS) {
            val note = median(steady)
            val check = StringChecker.check(target, PitchReading(note, reading.levelDb))
            if (check is StringCheckResult.Correct) finish(check)
        }
    }

    private fun afterPluck(reading: PitchReading, sincePluck: Int) {
        val spectrum = spectrumAfterPluck()
        val raw = reading.frequencyHz
        val heard = raw?.let { unfold(it, spectrum) }
        val rose = spectrum?.let(::expectedRoseAlone)
        val roseCheck = rose?.let { StringChecker.check(target, PitchReading(it.frequencyHz, reading.levelDb)) }
        if (roseCheck is StringCheckResult.Correct) {
            if (++spectrumAgrees >= SPECTRUM_AGREE) {
                finish(roseCheck)
                return
            }
        } else {
            spectrumAgrees = 0
        }
        if (heard != null) {
            addSteady(heard)
            val note = median(steady)
            val check = StringChecker.check(target, PitchReading(note, reading.levelDb))
            when {
                check is StringCheckResult.Correct && steady.size >= EXPECTED_STEADY_READINGS -> {
                    finish(check)
                    return
                }
                check !is StringCheckResult.Correct && steady.size >= STEADY_READINGS -> {
                    if (!isRinging(note)) {
                        finish(check)
                        return
                    }
                }
            }
            if (isRinging(heard)) heardRingingAfterPluck = true else heardOnlyRinging = false
        } else if (raw == null) {
            steady.clear()
        } else {
            heardRingingAfterPluck = true
        }

        if (sincePluck >= NO_CLEAR_NOTE_READINGS) {
            if (heardOnlyRinging && heardRingingAfterPluck) {
                // Only the old strings were heard: not a pluck of this string. Wait for the next one.
                readingsSincePluck = null
                steady.clear()
                recentLevels.clear()
                recentLevels.addLast(reading.levelDb)
            } else {
                finish(StringCheckResult.Wrong(StringErrorType.MUTED, null, target.expectedFrequencyHz))
            }
        }
    }

    private fun addSteady(heard: Double) {
        val last = steady.lastOrNull()
        if (last != null && abs(StringChecker.cents(heard, last)) > AGREE_CENTS) steady.clear()
        steady += heard
        if (steady.size > STEADY_READINGS) steady.removeAt(0)
    }

    /**
     * YIN often reports a whole-number fraction of the new note (half, a third, a quarter…) when the
     * string before still rings: two notes of the same chord share a longer common period (B3 and E4
     * repeat together every E2 period). Such a reading is the expected note itself, unless the spectrum
     * shows a new string at that lower note ([lowerStringRose]: a string an octave below, plucked by
     * mistake). If the lower note is also a string still ringing, or the spectrum is not ready yet,
     * the reading says nothing (null). Without the raw sound (a detector that gives no samples), as before.
     */
    private fun unfold(hz: Double, spectrum: List<SpectralPeak>?): Double? {
        val expected = target.expectedFrequencyHz
        if (soundRate == 0 || hz >= expected * 0.75) return hz
        for (k in 2..MAX_SUBHARMONIC) {
            if (abs(StringChecker.cents(hz * k, expected)) > AGREE_CENTS) continue
            if (spectrum == null) return null // too soon after the pluck to tell: wait
            if (lowerStringRose(spectrum)) return hz
            return if (isRinging(hz)) null else expected
        }
        return hz
    }

    /**
     * A new string sounds an octave or more below the expected note (expected / 2, 3 or 4): a new peak
     * at that note or at one of its harmonics that the expected note does not have (3 and 5 times an
     * octave below…). The phone barely hears the lowest notes, so their harmonics tell more. Such a
     * string, plucked by mistake, also sounds at the expected note, as one of its harmonics.
     */
    private fun lowerStringRose(spectrum: List<SpectralPeak>): Boolean {
        if (target.string == GuitarString.SIXTH) return false // no string is lower
        val loudest = spectrum.maxOfOrNull { it.levelDb } ?: return false
        val expected = target.expectedFrequencyHz
        return (2..4).any { j ->
            (1..6).filter { it % j != 0 }.any { m ->
                val peak = newPeakNear(spectrum, expected / j * m, LOWER_MATCH_CENTS)
                peak != null && peak.levelDb >= loudest - LOWER_STRING_RANGE_DB
            }
        }
    }

    /** The peaks of the sound just before the pluck, or none if too little sound came yet. */
    private fun spectrumBeforePluck(): List<SpectralPeak>? {
        val gap = (soundRate * BEFORE_GAP_SECONDS).toInt()
        val count = soundFilled - gap
        if (soundRate == 0 || count < soundRate * MIN_SPECTRUM_SECONDS) return null
        return SpectrumPeaks.find(sound, soundRate, from = sound.size - soundFilled, count = count)
    }

    /** The peaks of the sound since the pluck (its first moment skipped), or null while too short. */
    private fun spectrumAfterPluck(): List<SpectralPeak>? {
        if (soundRate == 0) return null
        val skip = (soundRate * ATTACK_SKIP_SECONDS).toInt()
        val count = minOf(samplesSincePluck - skip, (soundRate * SPECTRUM_SECONDS).toInt(), soundFilled)
        if (count < soundRate * MIN_SPECTRUM_SECONDS) return null
        return SpectrumPeaks.find(sound, soundRate, from = sound.size - count, count = count)
    }

    /**
     * The expected note is among the loudest sounds since the pluck, rose by [SPECTRUM_RISE_DB] from
     * before it, and no new sound came at a lower note it is a harmonic of (a wrong string an octave
     * below also sounds at the expected note, as its 2nd harmonic). On the 6th string, which the phone
     * barely hears, its octave counts too (CLAUDE.md, section 4).
     */
    private fun expectedRoseAlone(spectrum: List<SpectralPeak>): SpectralPeak? {
        val loudest = spectrum.maxOfOrNull { it.levelDb } ?: return null
        val expected = target.expectedFrequencyHz
        val notes = if (target.string == GuitarString.SIXTH) listOf(expected, expected * 2) else listOf(expected)
        val peak = notes.firstNotNullOfOrNull { newPeakNear(spectrum, it) } ?: return null
        if (peak.levelDb < loudest - SPECTRUM_RANGE_DB) return null
        return peak.takeIf { !lowerStringRose(spectrum) }
    }

    /** The peak near [hz] in [spectrum] that rose by [SPECTRUM_RISE_DB] from before the pluck, if any. */
    private fun newPeakNear(spectrum: List<SpectralPeak>, hz: Double, withinCents: Double = AGREE_CENTS): SpectralPeak? {
        val now = spectrum.filter { abs(StringChecker.cents(it.frequencyHz, hz)) <= withinCents }
            .maxByOrNull { it.levelDb } ?: return null
        val before = beforePluck?.filter { abs(StringChecker.cents(it.frequencyHz, hz)) <= AGREE_CENTS }
            ?.maxOfOrNull { it.levelDb } ?: return now
        return now.takeIf { it.levelDb - before >= SPECTRUM_RISE_DB }
    }

    /** The note [hz], or an octave of it (what YIN often reports), is a string from before still sounding. */
    private fun isRinging(hz: Double): Boolean = ringing.any { old ->
        listOf(old, old * 2, old / 2, old * 3).any { abs(StringChecker.cents(hz, it)) <= AGREE_CENTS }
    }

    private fun finish(result: StringCheckResult) {
        done = true
        onResult(result)
    }

    companion object {
        /** Same silence limit the detector already uses (CLAUDE.md, section 4), in decibels. */
        val SILENCE_DB: Double = 20.0 * log10(PitchDefaults.SILENCE_RMS.toDouble())

        /**
         * PROVISIONAL, confirm in the real guitar test (docs/teste-tarsos.md).
         * How much the volume must rise for a new pluck. Was 6 dB until 2026-12-09: too much when the
         * string before is still ringing. A false pluck costs little now, because the old string's
         * note is recognized and ignored.
         */
        const val ONSET_RISE_DB = 3.0

        /** PROVISIONAL. The rise needed when the expected note itself is still ringing (twice the amplitude). */
        const val STRONG_ONSET_RISE_DB = 6.0

        /** The quietest of this many recent readings (≈ 0.2 s) is the level a pluck rises from. */
        const val FLOOR_READINGS = 8

        /** About 0.14 s at the start in which the notes heard are the strings already ringing. */
        const val LEARN_READINGS = 6

        /** Readings right after the pluck whose window (2 hops) still holds the sound from before. */
        const val ATTACK_READINGS = 2

        /** Readings in a row that must agree on the expected note (≈ 46 ms). */
        const val EXPECTED_STEADY_READINGS = 2

        /** Readings in a row that must agree on another note before calling the string wrong (≈ 70 ms). */
        const val STEADY_READINGS = 3

        /** The deepest fraction of the expected note (1/[MAX_SUBHARMONIC]) still read as that note. */
        const val MAX_SUBHARMONIC = 8

        /**
         * PROVISIONAL, confirm in the real guitar test. The spectrum check (2026-12-18): when YIN gives
         * no clear note because the strings before still ring, the expected note counts if the spectrum
         * of the last [SPECTRUM_SECONDS] (at least [MIN_SPECTRUM_SECONDS], the first
         * [ATTACK_SKIP_SECONDS] after the pluck skipped) shows it rising by [SPECTRUM_RISE_DB] from the
         * sound before the pluck, within [SPECTRUM_RANGE_DB] of the loudest sound, in [SPECTRUM_AGREE]
         * readings in a row. It only ever says "right": a wrong note still needs YIN.
         */
        const val SPECTRUM_SECONDS = 0.2
        const val MIN_SPECTRUM_SECONDS = 0.1
        const val ATTACK_SKIP_SECONDS = 0.02
        const val BEFORE_GAP_SECONDS = 0.05
        const val SPECTRUM_RISE_DB = 6.0
        const val SPECTRUM_RANGE_DB = 20.0
        const val SPECTRUM_AGREE = 2

        /** PROVISIONAL. A new sound this close to the loudest, below the expected note, is a lower string. */
        const val LOWER_STRING_RANGE_DB = 15.0

        /**
         * PROVISIONAL. How close a peak must be to a harmonic of the lower string. Tighter than
         * [AGREE_CENTS]: a harmonic of a lower string sits almost exactly there (a little sharp, a stiff
         * string), while a note of another string often lands 15 to 20 cents away (E5 against 5 × C3).
         */
        const val LOWER_MATCH_CENTS = 15.0

        /** Two readings are the same note within this many cents. */
        const val AGREE_CENTS = 40.0

        /**
         * PROVISIONAL, confirm in the real guitar test. About half a second (43 readings per second)
         * to find a clear note after the pluck; after that the string counts as muted.
         */
        const val NO_CLEAR_NOTE_READINGS = 20
    }

    private fun median(values: List<Double>): Double = values.sorted()[values.size / 2]
}
