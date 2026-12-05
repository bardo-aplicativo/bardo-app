package app.bardo.learner.profile

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/** The answers saved on the phone survive closing the app; a damaged file counts as "not answered". */
class FilePersonalizationStoreTest {

    @get:Rule
    val folder = TemporaryFolder()

    private fun file() = File(folder.root, "learner/personalization-test.json")

    @Test
    fun `before answering there is nothing saved`() {
        assertNull(FilePersonalizationStore(file()).load())
    }

    @Test
    fun `answers survive closing and opening the app`() {
        val answers = mapOf("experience" to "NEVER", "reminder" to "true")
        FilePersonalizationStore(file()).save(answers)
        assertEquals(answers, FilePersonalizationStore(file()).load())
    }

    @Test
    fun `saving again replaces the old answers`() {
        val store = FilePersonalizationStore(file())
        store.save(mapOf("experience" to "NEVER"))
        store.save(mapOf("experience" to "OFTEN"))
        assertEquals(mapOf("experience" to "OFTEN"), FilePersonalizationStore(file()).load())
    }

    @Test
    fun `a damaged file counts as not answered`() {
        file().parentFile!!.mkdirs()
        file().writeText("{ not json")
        assertNull(FilePersonalizationStore(file()).load())
    }

    @Test
    fun `one file per e-mail, whatever the capitals or spaces`() {
        val name = PersonalizationStores.fileNameFor("Aluno@Bardo.app")
        assertEquals(name, PersonalizationStores.fileNameFor("  aluno@bardo.app "))
        assertNotEquals(name, PersonalizationStores.fileNameFor("outra@bardo.app"))
        // The e-mail itself never appears in the file name.
        assertEquals(false, name.contains("bardo"))
    }

    @Test
    fun `answers count as on the server only after markSynced`() {
        val store = FilePersonalizationStore(file())
        store.save(mapOf("experience" to "OFTEN"))
        assertFalse(store.isSynced())
        store.markSynced()
        assertTrue(FilePersonalizationStore(file()).isSynced())
        assertEquals(mapOf("experience" to "OFTEN"), FilePersonalizationStore(file()).load())
        // Answering again (or changing an answer) waits for the server again.
        store.save(mapOf("experience" to "NEVER"))
        assertFalse(store.isSynced())
    }
}

