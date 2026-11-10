package app.bardo.account

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class FakeAuthRepositoryTest {

    private val repository = FakeAuthRepository(delayMillis = 0)

    @Test
    fun `any valid e-mail and password sign in`() = runBlocking {
        assertEquals(AuthResult.Success, repository.signIn("bardopombo@gmail.com", "violao"))
    }

    @Test
    fun `invalid e-mail or short password are refused`() = runBlocking {
        assertEquals(AuthResult.Failure(AuthFailure.INVALID_EMAIL), repository.signIn("bardopombo", "violao"))
        assertEquals(AuthResult.Failure(AuthFailure.INVALID_PASSWORD), repository.signIn("bardopombo@gmail.com", "abc"))
    }

    @Test
    fun `after a reset only the new password signs in`() = runBlocking {
        assertEquals(AuthResult.Success, repository.resetPassword("Aluno@Bardo.app", "novasenha"))
        assertEquals(AuthResult.Failure(AuthFailure.WRONG_PASSWORD), repository.signIn("aluno@bardo.app", "violao"))
        assertEquals(AuthResult.Success, repository.signIn("aluno@bardo.app", "novasenha"))
        // Other e-mails are not affected.
        assertEquals(AuthResult.Success, repository.signIn("outro@bardo.app", "violao"))
    }

    @Test
    fun `reset e-mail needs a valid address`() = runBlocking {
        assertEquals(AuthResult.Success, repository.sendPasswordReset("bardopombo@gmail.com"))
        assertEquals(AuthResult.Failure(AuthFailure.INVALID_EMAIL), repository.sendPasswordReset("bardopombo"))
    }
}
