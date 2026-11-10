package app.bardo.account

import kotlinx.coroutines.delay

/**
 * TEMPORARY login with no server, so the screens can be tested before real accounts exist.
 *
 * Rules:
 * - "Criar conta" saves the account in memory; a second account with the same e-mail is refused;
 * - an e-mail created (or whose password was redefined) in this session only signs in with its
 *   password: this is how "senha incorreta" can be seen;
 * - any other valid e-mail, with a password of [CredentialRules.MIN_PASSWORD_LENGTH] or more
 *   characters, signs in, using the part before the "@" as the name;
 * - closing the app forgets every account (the phone only remembers the last name and e-mail, in
 *   [KnownAccountStore]); no e-mail is actually sent.
 *
 * Every call waits [delayMillis] to imitate the network, so the loading state shows on screen.
 */
class FakeAuthRepository(private val delayMillis: Long = 800) : AuthRepository {

    private class StoredAccount(val username: String, var password: String)

    private val accounts = mutableMapOf<String, StoredAccount>()

    override suspend fun signUp(username: String, email: String, password: String): AuthResult {
        delay(delayMillis)
        if (CredentialRules.checkUsername(username) != null) return AuthResult.Failure(AuthFailure.INVALID_USERNAME)
        if (CredentialRules.checkEmail(email) != null) return AuthResult.Failure(AuthFailure.INVALID_EMAIL)
        if (CredentialRules.checkPassword(password) != null) return AuthResult.Failure(AuthFailure.INVALID_PASSWORD)
        if (key(email) in accounts) return AuthResult.Failure(AuthFailure.EMAIL_ALREADY_USED)
        accounts[key(email)] = StoredAccount(username.trim(), password)
        return AuthResult.Success(UserAccount(username.trim(), email.trim()))
    }

    override suspend fun signIn(email: String, password: String): AuthResult {
        delay(delayMillis)
        if (CredentialRules.checkEmail(email) != null) return AuthResult.Failure(AuthFailure.INVALID_EMAIL)
        if (CredentialRules.checkPassword(password) != null) return AuthResult.Failure(AuthFailure.INVALID_PASSWORD)
        val stored = accounts[key(email)]
        return when {
            stored == null -> AuthResult.Success(UserAccount(nameFrom(email), email.trim()))
            stored.password == password -> AuthResult.Success(UserAccount(stored.username, email.trim()))
            else -> AuthResult.Failure(AuthFailure.WRONG_PASSWORD)
        }
    }

    override suspend fun sendPasswordReset(email: String): AuthResult {
        delay(delayMillis)
        return if (CredentialRules.checkEmail(email) == null) {
            AuthResult.Success()
        } else {
            AuthResult.Failure(AuthFailure.INVALID_EMAIL)
        }
    }

    override suspend fun resetPassword(email: String, newPassword: String): AuthResult {
        delay(delayMillis)
        if (CredentialRules.checkEmail(email) != null) return AuthResult.Failure(AuthFailure.INVALID_EMAIL)
        if (CredentialRules.checkPassword(newPassword) != null) return AuthResult.Failure(AuthFailure.INVALID_PASSWORD)
        val stored = accounts[key(email)]
        if (stored != null) stored.password = newPassword else accounts[key(email)] = StoredAccount(nameFrom(email), newPassword)
        return AuthResult.Success()
    }

    private fun key(email: String) = email.trim().lowercase()

    private fun nameFrom(email: String) = email.trim().substringBefore("@")
}
