package app.bardo.account

import kotlinx.coroutines.delay

/**
 * TEMPORARY login with no server, so the screens can be tested before real accounts exist.
 *
 * Rules:
 * - any valid e-mail with a password of [CredentialRules.MIN_PASSWORD_LENGTH] or more characters
 *   signs in;
 * - after a password is redefined for an e-mail, only that new password signs in for it (this is how
 *   the "senha incorreta" message can be seen);
 * - nothing is saved: closing the app forgets everything;
 * - no e-mail is actually sent.
 *
 * Every call waits [delayMillis] to imitate the network, so the loading state shows on screen.
 */
class FakeAuthRepository(private val delayMillis: Long = 800) : AuthRepository {

    private val redefinedPasswords = mutableMapOf<String, String>()

    override suspend fun signIn(email: String, password: String): AuthResult {
        delay(delayMillis)
        if (CredentialRules.checkEmail(email) != null) return AuthResult.Failure(AuthFailure.INVALID_EMAIL)
        if (CredentialRules.checkPassword(password) != null) return AuthResult.Failure(AuthFailure.INVALID_PASSWORD)
        val expected = redefinedPasswords[key(email)]
        return if (expected == null || expected == password) {
            AuthResult.Success
        } else {
            AuthResult.Failure(AuthFailure.WRONG_PASSWORD)
        }
    }

    override suspend fun sendPasswordReset(email: String): AuthResult {
        delay(delayMillis)
        return if (CredentialRules.checkEmail(email) == null) {
            AuthResult.Success
        } else {
            AuthResult.Failure(AuthFailure.INVALID_EMAIL)
        }
    }

    override suspend fun resetPassword(email: String, newPassword: String): AuthResult {
        delay(delayMillis)
        if (CredentialRules.checkEmail(email) != null) return AuthResult.Failure(AuthFailure.INVALID_EMAIL)
        if (CredentialRules.checkPassword(newPassword) != null) return AuthResult.Failure(AuthFailure.INVALID_PASSWORD)
        redefinedPasswords[key(email)] = newPassword
        return AuthResult.Success
    }

    private fun key(email: String) = email.trim().lowercase()
}
