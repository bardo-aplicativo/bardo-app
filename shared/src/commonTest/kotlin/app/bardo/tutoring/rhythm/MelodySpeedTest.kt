package app.bardo.tutoring.rhythm

import app.bardo.tutoring.lesson.PlayAlongCatalog
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class MelodySpeedTest {
    private val track = PlayAlongCatalog.melodies.first()

    @Test
    fun normalIsTheUsualTempo() {
        assertEquals(track.beatsPerMinute, MelodySpeed.NORMAL.apply(track).beatsPerMinute)
    }

    @Test
    fun slowGivesMoreTimeBetweenNotesWithTheSameNotes() {
        val slow = MelodySpeed.SLOW.apply(track)
        assertEquals(track.notes, slow.notes)
        assertTrue(slow.noteSeconds.last() > track.noteSeconds.last())
        assertTrue(MelodySpeed.FAST.apply(track).noteSeconds.last() < track.noteSeconds.last())
    }
}
