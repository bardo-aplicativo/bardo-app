package app.bardo.tutoring.lesson

import app.bardo.ui.components.YouTubeEmbed
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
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
        assertEquals(listOf(LessonVideo.STRINGS_AND_FRETS, LessonVideo.LEFT_HAND_FINGERS), LessonVideo.forLesson(2))
        assertEquals(listOf(LessonVideo.E_MINOR_CHORD), LessonVideo.forLesson(3))
        assertTrue(LessonVideo.forLesson(4).isEmpty())
    }

    @Test
    fun eachVideoOfLessons1And2SitsOnAStepOfItsOwnLesson() {
        assertEquals(LessonVideo.GUITAR_PARTS, LessonVideo.forStep(LessonStep.PARTS_INTRO))
        assertEquals(LessonVideo.HOLDING_THE_GUITAR, LessonVideo.forStep(LessonStep.POSTURE))
        assertEquals(LessonVideo.STRINGS_AND_FRETS, LessonVideo.forStep(LessonStep.STRINGS_NUMBERS))
        assertEquals(LessonVideo.LEFT_HAND_FINGERS, LessonVideo.forStep(LessonStep.READING_FINGERS))
        assertNull(LessonVideo.forStep(LessonStep.TUNING_HOW))
        LessonVideo.entries.filter { it.lesson in 1..2 }.forEach { video ->
            val lesson = if (video.lesson == 1) LessonId.LESSON_1 else LessonId.LESSON_2
            assertTrue(video.name, video.step in LessonCatalog.steps(lesson))
        }
    }
}
