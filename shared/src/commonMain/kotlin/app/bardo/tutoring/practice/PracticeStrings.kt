package app.bardo.tutoring.practice

import app.bardo.domain.Chord
import app.bardo.domain.NoteMapper

/** The strings of a chord as the practice and the neck show them, before any attempt. */
object PracticeStrings {
    /** The strings that sound, from the 6th to the 1st; the muted ones ("X") are left out. */
    fun of(chord: Chord): List<PracticeStringState> = chord.playOrder.map {
        PracticeStringState(
            stringNumber = it.string.number,
            fret = it.fret,
            finger = it.finger,
            noteName = NoteMapper.fromFrequency(it.expectedFrequencyHz)?.solfege ?: it.string.openNote,
        )
    }
}
