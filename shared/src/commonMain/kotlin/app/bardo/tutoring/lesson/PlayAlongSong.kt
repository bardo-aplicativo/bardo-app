package app.bardo.tutoring.lesson

import app.bardo.tutoring.rhythm.ChordTrack
import app.bardo.tutoring.rhythm.MelodyTrack

/** A song of the play-along list: a melody or a track that changes chords. */
sealed interface PlayAlongSong {
    val id: String

    data class Melody(val track: MelodyTrack) : PlayAlongSong {
        override val id: String get() = track.id
    }

    data class Chords(val track: ChordTrack) : PlayAlongSong {
        override val id: String get() = track.id
    }
}
