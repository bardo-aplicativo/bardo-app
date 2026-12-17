package app.bardo.ui.audio

import app.bardo.domain.Chord
import app.bardo.domain.StringTarget
import app.bardo.tutoring.rhythm.ChordTrack
import app.bardo.tutoring.rhythm.MelodyTrack

/**
 * The sound of a "Tocar junto" track, to hear how it goes (asked by the team on 2026-12-17: "as aulas
 * práticas precisam ter referência de uma trilha tocando"). The same timing the screen uses: ticks in
 * the bar to get ready, then each chord strummed downwards on its beat, or each note on its string.
 */
object ReferenceTrack {
    /** Between two strings of a downward strum, from the 6th to the 1st. */
    private const val STRUM_GAP_SECONDS = 0.018

    /** After the last beat, so the last chord rings. */
    private const val TAIL_SECONDS = 1.5

    fun of(track: ChordTrack): FloatArray {
        val events = track.countInSeconds.mapIndexed { i, at -> PluckEvent(at, null, if (i % track.beatsPerBar == 0) 1f else 0.6f) } +
            track.beatChords.zip(track.strumBeatSeconds).flatMap { (chord, at) ->
                chord.strings.filterIsInstance<StringTarget.Play>().mapIndexed { i, string ->
                    PluckEvent(at + i * STRUM_GAP_SECONDS, string.string.frequencyAt(string.fret), 0.55f)
                }
            }
        val end = (track.strumBeatSeconds.lastOrNull() ?: 0.0) + track.beatSeconds + TAIL_SECONDS
        return PluckSynth.render(events, end)
    }

    /** One chord strummed twice, slowly and then again: what "Qual acorde tocou?" plays. */
    fun chord(chord: Chord): FloatArray {
        val strums = listOf(0.1, 1.4)
        val events = strums.flatMap { at ->
            chord.strings.filterIsInstance<StringTarget.Play>().mapIndexed { i, string ->
                PluckEvent(at + i * STRUM_GAP_SECONDS * 2, string.string.frequencyAt(string.fret), 0.55f)
            }
        }
        return PluckSynth.render(events, strums.last() + TAIL_SECONDS + 0.5)
    }

    fun of(melody: MelodyTrack): FloatArray {
        val countIn = (0 until melody.countInBeats).map { i -> PluckEvent(i * melody.beatSeconds, null, if (i % melody.beatsPerBar == 0) 1f else 0.6f) }
        val notes = melody.notes.zip(melody.noteSeconds).map { (note, at) -> PluckEvent(at, note.target.string.frequencyAt(note.target.fret)) }
        val end = (melody.noteSeconds.lastOrNull() ?: 0.0) + melody.notes.last().beats * melody.beatSeconds + TAIL_SECONDS
        return PluckSynth.render(countIn + notes, end)
    }
}
