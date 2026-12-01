package app.bardo.tutoring.lesson

import app.bardo.ui.components.YouTubeEmbed
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LessonVideoTest {

    @Test
    fun everyVideoHasAValidYouTubeId() {
        LessonVideo.entries.forEach { assertTrue(it.name, YouTubeEmbed.isValidId(it.youtubeId)) }
    }

    @Test
    fun noVideoIsListedTwice() {
        assertEquals(LessonVideo.entries.size, LessonVideo.entries.map { it.youtubeId }.toSet().size)
    }

    @Test
    fun eachLessonOfTheSliceHasItsVideos() {
        assertEquals(listOf(LessonVideo.GUITAR_PARTS, LessonVideo.HOLDING_THE_GUITAR), LessonVideo.forLesson(1))
        assertEquals(listOf(LessonVideo.LEFT_HAND_FINGERS, LessonVideo.STRINGS_AND_FRETS), LessonVideo.forLesson(2))
        assertEquals(listOf(LessonVideo.E_MINOR_CHORD), LessonVideo.forLesson(3))
        assertTrue(LessonVideo.forLesson(4).isEmpty())
    }
}
