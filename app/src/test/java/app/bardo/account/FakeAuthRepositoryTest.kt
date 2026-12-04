package app.bardo.account

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FakeAuthRepositoryTest {

    private val repository = FakeAuthRepository(delayMillis = 0)

    @Test
    fun `any valid e-mail and password sign in, named after the e-mail`() = runBlocking {
        assertEquals(
            AuthResult.Success(UserAccount("bardopombo", "bardopombo@gmail.com")),
            repository.signIn("bardopombo@gmail.com", "violao"),
        )
    }

    @Test
    fun `invalid e-mail or short password are refused`() = runBlocking {
        assertEquals(AuthResult.Failure(AuthFailure.INVALID_EMAIL), repository.signIn("bardopombo", "violao"))
        assertEquals(AuthResult.Failure(AuthFailure.INVALID_PASSWORD), repository.signIn("bardopombo@gmail.com", "abc"))
    }

    @Test
    fun `a created account signs in only with its password and keeps its name`() = runBlocking {
        assertEquals(
            AuthResult.Success(UserAccount("bardo_o_pombo67", "aluno@bardo.app")),
            repository.signUp("bardo_o_pombo67", "aluno@bardo.app", "violao1"),
        )
        assertEquals(AuthResult.Failure(AuthFailure.WRONG_PASSWORD), repository.signIn("Aluno@Bardo.app", "outra123"))
        assertEquals(
            AuthResult.Success(UserAccount("bardo_o_pombo67", "aluno@bardo.app")),
            repository.signIn("aluno@bardo.app", "violao1"),
        )
    }

    @Test
    fun `the same e-mail cannot create two accounts`() = runBlocking {
        repository.signUp("primeiro", "aluno@bardo.app", "violao1")
        assertEquals(AuthResult.Failure(AuthFailure.EMAIL_ALREADY_USED), repository.signUp("segundo", "ALUNO@bardo.app", "violao2"))
    }

    @Test
    fun `the same user name cannot create two accounts, whatever the capitals`() = runBlocking {
        repository.signUp("bardo_o_pombo67", "aluno@bardo.app", "violao1")
        assertEquals(AuthResult.Failure(AuthFailure.USERNAME_TAKEN), repository.signUp("Bardo_O_Pombo67", "outro@bardo.app", "violao2"))
    }

    @Test
    fun `sign-up checks the user name`() = runBlocking {
        assertEquals(AuthResult.Failure(AuthFailure.INVALID_USERNAME), repository.signUp("ab", "aluno@bardo.app", "violao1"))
    }

    @Test
    fun `after a reset only the new password signs in`() = runBlocking {
        assertEquals(AuthResult.Success(), repository.resetPassword("Aluno@Bardo.app", "123456", "novasenha"))
        assertEquals(AuthResult.Failure(AuthFailure.WRONG_PASSWORD), repository.signIn("aluno@bardo.app", "violao"))
        // The name comes from the e-mail as typed on the reset ("Aluno@Bardo.app").
        assertEquals(AuthResult.Success(UserAccount("Aluno", "aluno@bardo.app")), repository.signIn("aluno@bardo.app", "novasenha"))
        // Other e-mails are not affected.
        assertEquals(AuthResult.Success(UserAccount("outro", "outro@bardo.app")), repository.signIn("outro@bardo.app", "violao"))
    }

    @Test
    fun `reset e-mail needs a valid address`() = runBlocking {
        assertEquals(AuthResult.Success(), repository.sendPasswordReset("bardopombo@gmail.com"))
        assertEquals(AuthResult.Failure(AuthFailure.INVALID_EMAIL), repository.sendPasswordReset("bardopombo"))
    }

    @Test
    fun `reset needs a well-formed and right code`() = runBlocking {
        assertEquals(AuthResult.Failure(AuthFailure.INVALID_CODE), repository.resetPassword("aluno@bardo.app", "12345", "novasenha"))
        assertEquals(
            AuthResult.Failure(AuthFailure.INVALID_CODE),
            repository.resetPassword("aluno@bardo.app", FakeAuthRepository.WRONG_CODE, "novasenha"),
        )
        assertEquals(AuthResult.Success(), repository.resetPassword("aluno@bardo.app", "123 456", "novasenha"))
    }

    @Test
    fun `Sair ends the session that the sign-in started`() = runBlocking {
        assertNull(repository.signedInEmail)
        repository.signIn("bardopombo@gmail.com", "violao")
        assertEquals("bardopombo@gmail.com", repository.signedInEmail)

        repository.signOut()

        assertNull(repository.signedInEmail)
    }

    @Test
    fun `a wrong password does not start a session`() = runBlocking {
        repository.signUp("bardo_o_pombo67", "aluno@bardo.app", "violao1")
        repository.signIn("aluno@bardo.app", "errada1")
        assertNull(repository.signedInEmail)
    }

    @Test
    fun `with e-mail confirmation, a new account needs the code before signing in`() = runBlocking {
        val confirming = FakeAuthRepository(delayMillis = 0, requireEmailConfirmation = true)
        val created = confirming.signUp("bardo_o_pombo67", "aluno@bardo.app", "violao1") as AuthResult.Success
        assertEquals(true, created.needsEmailConfirmation)
        assertEquals(AuthResult.Failure(AuthFailure.EMAIL_NOT_CONFIRMED), confirming.signIn("aluno@bardo.app", "violao1"))

        assertEquals(AuthResult.Failure(AuthFailure.INVALID_CODE), confirming.confirmSignUp("aluno@bardo.app", FakeAuthRepository.WRONG_CODE))
        assertEquals(AuthResult.Success(), confirming.confirmSignUp("aluno@bardo.app", "123456"))
        assertEquals(
            AuthResult.Success(UserAccount("bardo_o_pombo67", "aluno@bardo.app")),
            confirming.signIn("aluno@bardo.app", "violao1"),
        )
    }

    @Test
    fun `without e-mail confirmation, sign-up works as before`() = runBlocking {
        val created = repository.signUp("bardo_o_pombo67", "aluno@bardo.app", "violao1") as AuthResult.Success
        assertEquals(false, created.needsEmailConfirmation)
    }

    @Test
    fun `resending the code is counted`() = runBlocking {
        assertEquals(AuthResult.Success(), repository.resendSignUpCode("aluno@bardo.app"))
        assertEquals(1, repository.codesResent)
    }

    @Test
    fun `the saved session is the account signed in, until Sair`() = runBlocking {
        assertNull(repository.savedSessionEmail())
        repository.signIn("bardopombo@gmail.com", "violao")
        assertEquals("bardopombo@gmail.com", repository.savedSessionEmail())
        repository.signOut()
        assertNull(repository.savedSessionEmail())
    }

    @Test
    fun `an expired sign-up code is told apart from a wrong one`() = runBlocking {
        val withCode = FakeAuthRepository(delayMillis = 0, requireEmailConfirmation = true)
        withCode.signUp("aluna_nova", "nova@bardo.app", "violao1")
        assertEquals(AuthResult.Failure(AuthFailure.CODE_EXPIRED), withCode.confirmSignUp("nova@bardo.app", FakeAuthRepository.EXPIRED_CODE))
        assertEquals(AuthResult.Failure(AuthFailure.INVALID_CODE), withCode.confirmSignUp("nova@bardo.app", FakeAuthRepository.WRONG_CODE))
        assertEquals(AuthResult.Failure(AuthFailure.EMAIL_NOT_CONFIRMED), withCode.signIn("nova@bardo.app", "violao1"))
        assertEquals(AuthResult.Success(), withCode.confirmSignUp("nova@bardo.app", "123456"))
        assertEquals("aluna_nova", (withCode.signIn("nova@bardo.app", "violao1") as AuthResult.Success).account?.username)
    }

    @Test
    fun `deleting the account frees the e-mail and the user name`() = runBlocking {
        repository.signUp("bardo_o_pombo67", "aluno@bardo.app", "violao1")
        repository.signIn("aluno@bardo.app", "violao1")

        assertEquals(AuthResult.Success(), repository.deleteAccount())

        assertNull(repository.signedInEmail)
        assertEquals("bardo_o_pombo67", (repository.signUp("bardo_o_pombo67", "aluno@bardo.app", "outra12") as AuthResult.Success).account?.username)
    }

    @Test
    fun `nobody signed in cannot delete an account`() = runBlocking {
        assertEquals(AuthResult.Failure(AuthFailure.UNAVAILABLE), repository.deleteAccount())
    }
}
