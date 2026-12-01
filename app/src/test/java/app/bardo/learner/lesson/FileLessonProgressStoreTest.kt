package app.bardo.learner.lesson

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/** Completed lessons survive closing the app, one file per account. */
class FileLessonProgressStoreTest {

    @get:Rule
    val folder = TemporaryFolder()

    private val file get() = File(folder.root, "learner/lessons.json")

    @Test
    fun `nothing is completed at first`() {
        assertEquals(emptySet<Int>(), FileLessonProgressStore(file).completed())
    }

    @Test
    fun `completed lessons are kept after closing the app`() {
        FileLessonProgressStore(file).markCompleted(1)
        FileLessonProgressStore(file).markCompleted(2)
        FileLessonProgressStore(file).markCompleted(1)
        assertEquals(setOf(1, 2), FileLessonProgressStore(file).completed())
    }

    @Test
    fun `a damaged file counts as nothing completed`() {
        file.parentFile!!.mkdirs()
        file.writeText("{not json")
        assertEquals(emptySet<Int>(), FileLessonProgressStore(file).completed())
    }

    @Test
    fun `each account has its own file and the e-mail is not in the name`() {
        val a = LessonProgressStores.fileNameFor("Aluno@Bardo.app ")
        assertEquals(a, LessonProgressStores.fileNameFor("aluno@bardo.app"))
        assertNotEquals(a, LessonProgressStores.fileNameFor("outro@bardo.app"))
        assertEquals(false, a.contains("aluno"))
    }
}
