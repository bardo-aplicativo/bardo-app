package app.bardo.tutoring.lesson

import app.bardo.tutoring.lesson.PartsTutorial.BODY
import app.bardo.tutoring.lesson.PartsTutorial.HEAD_AND_NECK
import app.bardo.tutoring.lesson.PartsTutorial.SUPPORT
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PartsProgressTest {

    @Test
    fun `a new student has no stars and only the first tutorial open`() {
        val p = PartsProgress()
        assertEquals(0, p.stars)
        assertTrue(p.isUnlocked(BODY))
        assertFalse(p.isUnlocked(HEAD_AND_NECK))
        assertFalse(p.isUnlocked(SUPPORT))
        assertFalse(p.moduleOneDone)
        assertEquals(0, p.percent)
    }

    @Test
    fun `O corpo do violao needs the video and the exercise for its star`() {
        assertFalse(PartsProgress().withWatched(BODY).hasStar(BODY))
        assertFalse(PartsProgress().withExerciseDone(BODY).hasStar(BODY))
        assertTrue(PartsProgress().withWatched(BODY).withExerciseDone(BODY).hasStar(BODY))
    }

    @Test
    fun `the other tutorials need only the video`() {
        assertTrue(PartsProgress().withWatched(HEAD_AND_NECK).hasStar(HEAD_AND_NECK))
        assertTrue(PartsProgress().withWatched(SUPPORT).hasStar(SUPPORT))
    }

    @Test
    fun `each star opens the next tutorial, and three finish the module`() {
        val one = PartsProgress().withWatched(BODY).withExerciseDone(BODY)
        assertTrue(one.isUnlocked(HEAD_AND_NECK))
        assertFalse(one.isUnlocked(SUPPORT))
        assertEquals(33, one.percent)

        val two = one.withWatched(HEAD_AND_NECK)
        assertTrue(two.isUnlocked(SUPPORT))
        assertEquals(67, two.percent)

        val three = two.withWatched(SUPPORT)
        assertEquals(3, three.stars)
        assertTrue(three.moduleOneDone)
        assertEquals(100, three.percent)
    }

    @Test
    fun `the marks on the phone come back the same`() {
        val p = PartsProgress().withWatched(BODY).withExerciseDone(BODY).withWatched(SUPPORT)
        assertEquals(p, PartsProgress.fromMarks(p.toMarks()))
        assertEquals(PartsProgress(), PartsProgress.fromMarks(setOf("OLD:video", "nonsense")))
    }

    @Test
    fun `the tutorials follow one another`() {
        assertEquals(HEAD_AND_NECK, BODY.next)
        assertEquals(SUPPORT, HEAD_AND_NECK.next)
        assertEquals(null, SUPPORT.next)
    }
}
