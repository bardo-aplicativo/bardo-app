package app.bardo.domain.melody

import kotlin.math.ceil
import kotlin.math.log2
import kotlin.math.roundToLong

/**
 * A melody played one note at a time, at a steady tempo. Time is counted in beats from the first
 * note (beat 0); a position in milliseconds turns into a beat with [beatAtMillis].
 */
class Melody(
    val beatsPerMinute: Int,
    val beatsPerBar: Int,
    val notes: List<MelodyNote>,
) {
    init {
        require(beatsPerMinute > 0 && beatsPerBar > 0)
        require(notes.isNotEmpty()) { "a melody needs notes" }
        notes.zipWithNext { a, b -> require(b.beat >= a.endBeat - EPSILON) { "notes overlap at beat ${b.beat}" } }
    }

    /** Where the last note ends. */
    val endBeat: Double = notes.maxOf { it.endBeat }

    val bars: Int get() = ceil(endBeat / beatsPerBar - EPSILON).toInt()

    val durationMillis: Long get() = millisAt(endBeat)

    /** The beat heard [millis] after the first note started (from 0 to [endBeat]). */
    fun beatAtMillis(millis: Long): Double = (millis * beatsPerMinute / 60_000.0).coerceIn(0.0, endBeat)

    /** When [beat] comes, in milliseconds after the first note. */
    fun millisAt(beat: Double): Long = (beat * 60_000.0 / beatsPerMinute).roundToLong()

    /** The note sounding at [beat]: the last one that already started (the first one before it starts). */
    fun indexAt(beat: Double): Int = notes.indexOfLast { it.beat <= beat + EPSILON }.coerceAtLeast(0)

    /** The bar of the note [index], from 1. */
    fun barOf(index: Int): Int = (notes[index].beat / beatsPerBar + EPSILON).toInt() + 1

    /**
     * How far [frequencyHz] is from the note [index], in cents (100 = a semitone), or null when it is
     * not a usable pitch for a guitar (silence, noise, out of range).
     */
    fun centsFrom(frequencyHz: Double, index: Int): Double? =
        if (!frequencyHz.isFinite() || frequencyHz !in LOWEST_HZ..HIGHEST_HZ) null
        else 1200.0 * log2(frequencyHz / notes[index].frequencyHz)

    companion object {
        private const val EPSILON = 1e-8

        /** Lower than the 6th string an octave down, higher than the 1st string at the 24th fret: not a guitar note. */
        const val LOWEST_HZ = 60.0
        const val HIGHEST_HZ = 1400.0
    }
}
