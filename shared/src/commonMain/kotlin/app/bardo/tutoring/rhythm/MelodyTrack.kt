package app.bardo.tutoring.rhythm

import app.bardo.domain.GuitarString
import app.bardo.domain.NoteMapper
import app.bardo.domain.StringTarget
import app.bardo.tutoring.lesson.PlayAlong

/**
 * A melody to play along, scrolling sideways (decided on 2026-12-15): one note at a time, each on its
 * string and fret, coming to the yellow line on its beat. Evaluated (the note and the time), but
 * **outside the BKT**: the skill in the BKT is the chord (CLAUDE.md, section 5), decided by the team on 2026-12-15.
 *
 * @property notes the notes in order, each with how many beats it lasts.
 */
data class MelodyTrack(
    val id: String,
    val notes: List<MelodyNote>,
    val beatsPerMinute: Int = PlayAlong.BEATS_PER_MINUTE,
    val beatsPerBar: Int = PlayAlong.BEATS_PER_BAR,
    val countInBars: Int = PlayAlong.COUNT_IN_BARS,
) {
    init {
        require(notes.isNotEmpty()) { "a melody has at least one note" }
    }

    /** One note: where to play it and how many beats it lasts. */
    data class MelodyNote(val target: StringTarget.Play, val beats: Double = 1.0) {
        init {
            require(beats > 0)
        }
    }

    val beatSeconds: Double get() = 60.0 / beatsPerMinute
    val countInBeats: Int get() = countInBars * beatsPerBar

    /** When each note comes, in seconds since the track started. */
    val noteSeconds: List<Double>
        get() {
            var beat = countInBeats.toDouble()
            return notes.map { note -> (beat * beatSeconds).also { beat += note.beats } }
        }

    /** When each beat to get ready comes, in seconds since the track started. */
    val countInSeconds: List<Double> get() = (0 until countInBeats).map { it * beatSeconds }

    /**
     * Since 2026-12-17: the beats to get ready on which the reference track also plays the first note alone
     * (the 1st and the 3rd), so the app hears how loud the track is in the microphone ([TrackEchoCheck]).
     */
    val soundCheckSeconds: List<Double> get() = countInSeconds.filterIndexed { i, _ -> i % 2 == 0 && i < countInBeats - 1 }

    /** The name of each note in Portuguese ("Mi", "Fá#"), for the screen. */
    val noteNames: List<String>
        get() = notes.map { NoteMapper.fromFrequency(it.target.expectedFrequencyHz)?.solfege ?: it.target.string.openNote }

    /** The shortest note, in seconds: a pluck counts for the nearest note if it is less than half of this away. */
    val shortestNoteSeconds: Double get() = notes.minOf { it.beats } * beatSeconds

    /**
     * The string to practise after a pass (2026-12-18): of the strings the melody plays, the one with the
     * lowest share of notes right and in time, the lowest string number on a tie. Null with one string, or
     * when every string came out whole. [results] has one result per note, in order. Outside the BKT.
     */
    fun stringToPractise(results: List<BeatResult>): GuitarString? {
        val byString = notes.indices.filter { it < results.size }.groupBy { notes[it].target.string }
        if (byString.size < 2) return null
        return byString
            .filter { (_, idx) -> idx.any { results[it] != BeatResult.RIGHT } }
            .entries.sortedBy { it.key.number }
            .minByOrNull { (_, idx) -> idx.count { results[it] == BeatResult.RIGHT }.toDouble() / idx.size }?.key
    }
}
