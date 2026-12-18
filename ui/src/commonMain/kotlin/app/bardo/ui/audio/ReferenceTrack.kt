package app.bardo.ui.audio

import app.bardo.domain.Chord
import app.bardo.domain.GuitarString
import app.bardo.domain.StringTarget
import app.bardo.tutoring.rhythm.ChordTrack
import app.bardo.tutoring.rhythm.MelodyTrack

/**
 * The sound of a "Tocar junto" track, to hear how it goes (asked by the team on 2026-12-17: "as aulas
 * práticas precisam ter referência de uma trilha tocando"). The same timing the screen uses: ticks in
 * the bar to get ready, then each chord strummed downwards on its beat, or each note on its string.
 *
 * Since 2026-12-17, the 1st and 3rd beats to get ready also play the first chord (or note) alone
 * ([ChordTrack.soundCheckSeconds]): the app hears how loud the track is in the microphone, so the track
 * playing from the speaker during the pass is not taken for the student ([app.bardo.tutoring.rhythm.TrackEchoCheck]).
 */
object ReferenceTrack {
    /** Between two strings of a downward strum, from the 6th to the 1st. */
    private const val STRUM_GAP_SECONDS = 0.018

    /** After the last beat, so the last chord rings. */
    private const val TAIL_SECONDS = 1.5

    fun of(track: ChordTrack): FloatArray {
        val strums = track.soundCheckSeconds.map { track.bars.first() to it } + track.beatChords.zip(track.strumBeatSeconds)
        val events = track.countInSeconds.mapIndexed { i, at -> PluckEvent(at, null, if (i % track.beatsPerBar == 0) 1f else 0.6f) } +
            strums.flatMap { (chord, at) ->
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

    /** One string plucked once: the finger-placement demo plays each string as it shakes (2026-12-18). */
    fun note(string: GuitarString, fret: Int): FloatArray =
        PluckSynth.render(listOf(PluckEvent(0.05, string.frequencyAt(fret), 0.7f)), TAIL_SECONDS + 0.3)

    fun of(melody: MelodyTrack): FloatArray {
        val countIn = (0 until melody.countInBeats).map { i -> PluckEvent(i * melody.beatSeconds, null, if (i % melody.beatsPerBar == 0) 1f else 0.6f) }
        val first = melody.notes.first().target
        val soundCheck = melody.soundCheckSeconds.map { at -> PluckEvent(at, first.string.frequencyAt(first.fret)) }
        val notes = soundCheck + melody.notes.zip(melody.noteSeconds).map { (note, at) -> PluckEvent(at, note.target.string.frequencyAt(note.target.fret)) }
        val end = (melody.noteSeconds.lastOrNull() ?: 0.0) + melody.notes.last().beats * melody.beatSeconds + TAIL_SECONDS
        return PluckSynth.render(countIn + notes, end)
    }
}
