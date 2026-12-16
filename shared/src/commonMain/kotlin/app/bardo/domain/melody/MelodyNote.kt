package app.bardo.domain.melody

import app.bardo.domain.GuitarString
import app.bardo.domain.NoteMapper

/**
 * One note of a melody: when it starts and how long it lasts, in beats; where it is played; how; and
 * the chord symbol of that moment. The string, fret, technique and chord are teaching notes: only the
 * pitch can be heard ([frequencyHz]).
 */
data class MelodyNote(
    val beat: Double,
    val beats: Double,
    val string: GuitarString,
    val fret: Int,
    val technique: Technique,
    val chordSymbol: String,
) {
    init {
        require(beat >= 0.0) { "beat must not be negative, was $beat" }
        require(beats > 0.0) { "a note must last, was $beats beats" }
        require(fret in 0..GuitarString.MAX_FRET) { "fret must be between 0 and ${GuitarString.MAX_FRET}, was $fret" }
    }

    /** The pitch of the note, in equal temperament with A at 440 Hz. */
    val frequencyHz: Double get() = string.frequencyAt(fret)

    /** The name of the note (A3, Lá...). */
    val note: NoteMapper.Note get() = checkNotNull(NoteMapper.fromFrequency(frequencyHz))

    val endBeat: Double get() = beat + beats
}
