package app.bardo.storage

import java.security.MessageDigest
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * The SHA-256 of the shared module gives the same names as Java's MessageDigest, which named the
 * learner files before: files saved by older versions of the app are still found.
 */
class Sha256MatchesJavaTest {

    private fun java(text: String) =
        MessageDigest.getInstance("SHA-256").digest(text.toByteArray()).joinToString("") { "%02x".format(it) }

    @Test
    fun `same digest as MessageDigest`() {
        val texts = listOf("", "aluno@bardo.app", "açaí.joão@bardo.app", "x".repeat(55), "y".repeat(56), "z".repeat(64), "w".repeat(1000))
        texts.forEach { assertEquals(it, java(it), Sha256.hex(it)) }
    }
}
