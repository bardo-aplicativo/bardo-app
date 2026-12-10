package app.bardo.ui.sound

import app.bardo.domain.Chord
import app.bardo.domain.GuitarString
import app.bardo.tutoring.practice.PracticeStringState
import app.bardo.tutoring.rhythm.ReferenceSound

/**
 * How a chord should sound, for the student to hear (revised in 2026-12-10, CLAUDE.md, section 11):
 * the whole chord strummed down ("Tocar junto") and each string plucked (the slow demonstration).
 * The notes come from the chord itself, never copied. The sounds are made the first time they are
 * needed, and kept.
 *
 * Only for screens with the microphone closed: the microphone would hear the app.
 *
 * @param notesHz the note of each string that sounds, by string number (1 to 6).
 */
class ChordSounds(private val notesHz: Map<Int, Double>) : ReferenceSound {
    private var strumClip: SoundClip? = null
    private val plucks = mutableMapOf<Int, SoundClip>()
    private var released = false

    /** Makes the strum now and lets sound play (call it inside a tap: the browser asks for one). */
    fun prepare() {
        unlockSound()
        strumClip()
    }

    /** The whole chord, strummed down. */
    override fun strum() {
        strumClip()?.play()
    }

    /** The string [stringNumber] (1 to 6), as the chord has it. Nothing for a string the chord does not play. */
    fun pluck(stringNumber: Int) {
        if (released) return
        val hz = notesHz[stringNumber] ?: return
        plucks.getOrPut(stringNumber) { loadSoundClip(GuitarSynth.pluck(hz)) }.play()
    }

    fun release() {
        released = true
        strumClip?.release()
        strumClip = null
        plucks.values.forEach(SoundClip::release)
        plucks.clear()
    }

    private fun strumClip(): SoundClip? {
        if (released) return null
        return strumClip ?: loadSoundClip(GuitarSynth.strum(strumFrequenciesHz())).also { strumClip = it }
    }

    /** The notes from the lowest string to the highest: a strum down. */
    fun strumFrequenciesHz(): List<Double> = notesHz.entries.sortedByDescending { it.key }.map { it.value }

    companion object {
        fun of(chord: Chord) = ChordSounds(chord.playOrder.associate { it.string.number to it.expectedFrequencyHz })

        /** The chord as the practice shows it (only the strings that sound are in the list). */
        fun of(strings: List<PracticeStringState>) = ChordSounds(
            strings.associate { s -> s.stringNumber to GuitarString.entries.first { it.number == s.stringNumber }.frequencyAt(s.fret) },
        )
    }
}
