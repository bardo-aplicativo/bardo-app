package app.bardo.domain

import kotlin.math.log2
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * Converts a frequency (Hz) into a musical note. Pure Kotlin, nothing from Android.
 * Used by the tuner and by the TarsosDSP test screen. For the six strings, see [GuitarString].
 */
object NoteMapper {

    private val letters = listOf("C", "C#", "D", "D#", "E", "F", "F#", "G", "G#", "A", "A#", "B")
    private val solfege = listOf("Dó", "Dó#", "Ré", "Ré#", "Mi", "Fá", "Fá#", "Sol", "Sol#", "Lá", "Lá#", "Si")

    data class Note(
        val letter: String, // chord-chart name: E, A, D...
        val solfege: String, // Portuguese name: Mi, Lá, Ré...
        val octave: Int,
        val midi: Int, // MIDI number (A at 440 Hz = 69)
        val targetHz: Double, // exact frequency of the nearest note
        val cents: Double, // deviation: negative = below, positive = above (±50)
    ) {
        val label: String get() = "$letter$octave"
    }

    fun fromFrequency(hz: Double, a4: Double = 440.0): Note? {
        if (hz <= 0.0 || hz.isNaN()) return null
        val midi = (69 + 12 * log2(hz / a4)).roundToInt()
        val target = a4 * 2.0.pow((midi - 69) / 12.0)
        val index = midi.mod(12)
        return Note(
            letter = letters[index],
            solfege = solfege[index],
            octave = midi / 12 - 1,
            midi = midi,
            targetHz = target,
            cents = 1200 * log2(hz / target),
        )
    }
}
