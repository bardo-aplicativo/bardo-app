package app.bardo.account

import kotlinx.coroutines.delay

/**
 * Login with no server, for automated tests (the app itself uses [SupabaseAuthRepository]).
 *
 * Rules:
 * - "Criar conta" saves the account in memory; a second account with the same e-mail, or with the
 *   same user name (whatever the capitals), is refused;
 * - an e-mail created (or whose password was redefined) in this session only signs in with its
 *   password: this is how "senha incorreta" can be seen;
 * - any other valid e-mail, with a password of [CredentialRules.MIN_PASSWORD_LENGTH] or more
 *   characters, signs in, using the part before the "@" as the name;
 * - no e-mail is actually sent: any code of [CredentialRules.RESET_CODE_LENGTH] digits works, except
 *   [WRONG_CODE], which imitates a wrong or expired code;
 * - accounts live only in memory, so they disappear with the object;
 * - [signedInEmail] tells which account is signed in, so tests can check "Sair";
 * - with [requireEmailConfirmation], a new account must be confirmed with a code (any code but
 *   [WRONG_CODE] and [EXPIRED_CODE]) before it signs in; until then sign-in answers
 *   [AuthFailure.EMAIL_NOT_CONFIRMED];
 * - [deleteAccount] removes the signed-in account, so the same e-mail can sign up again.
 *
 * Every call waits [delayMillis] to imitate the network, so the loading state shows on screen.
 */
class FakeAuthRepository(
    private val delayMillis: Long = 800,
    private val requireEmailConfirmation: Boolean = false,
) : AuthRepository {

    private class StoredAccount(val username: String, var password: String, var confirmed: Boolean = true)

    /** How many times a code was resent, so tests can check "Reenviar código". */
    var codesResent: Int = 0
        private set

    private val accounts = mutableMapOf<String, StoredAccount>()

    /** The e-mail of the account signed in now, or null after [signOut] (or before any sign-in). */
    var signedInEmail: String? = null
        private set

    override suspend fun signUp(username: String, email: String, password: String): AuthResult {
        delay(delayMillis)
        if (CredentialRules.checkUsername(username) != null) return AuthResult.Failure(AuthFailure.INVALID_USERNAME)
        if (CredentialRules.checkEmail(email) != null) return AuthResult.Failure(AuthFailure.INVALID_EMAIL)
        if (CredentialRules.checkPassword(password) != null) return AuthResult.Failure(AuthFailure.INVALID_PASSWORD)
        if (key(email) in accounts) return AuthResult.Failure(AuthFailure.EMAIL_ALREADY_USED)
        if (accounts.values.any { it.username.equals(username.trim(), ignoreCase = true) }) {
            return AuthResult.Failure(AuthFailure.USERNAME_TAKEN)
        }
        accounts[key(email)] = StoredAccount(username.trim(), password, confirmed = !requireEmailConfirmation)
        return AuthResult.Success(UserAccount(username.trim(), email.trim()), needsEmailConfirmation = requireEmailConfirmation)
    }

    override suspend fun confirmSignUp(email: String, code: String): AuthResult {
        delay(delayMillis)
        if (code.trim() == EXPIRED_CODE) return AuthResult.Failure(AuthFailure.CODE_EXPIRED)
        if (CredentialRules.checkResetCode(code) != null || code.trim() == WRONG_CODE) {
            return AuthResult.Failure(AuthFailure.INVALID_CODE)
        }
        accounts[key(email)]?.confirmed = true
        return AuthResult.Success()
    }

    override suspend fun resendSignUpCode(email: String): AuthResult {
        delay(delayMillis)
        if (CredentialRules.checkEmail(email) != null) return AuthResult.Failure(AuthFailure.INVALID_EMAIL)
        codesResent++
        return AuthResult.Success()
    }

    override suspend fun signIn(email: String, password: String): AuthResult {
        delay(delayMillis)
        if (CredentialRules.checkEmail(email) != null) return AuthResult.Failure(AuthFailure.INVALID_EMAIL)
        if (CredentialRules.checkPassword(password) != null) return AuthResult.Failure(AuthFailure.INVALID_PASSWORD)
        val stored = accounts[key(email)]
        val result = when {
            stored == null -> AuthResult.Success(UserAccount(nameFrom(email), email.trim()))
            !stored.confirmed -> AuthResult.Failure(AuthFailure.EMAIL_NOT_CONFIRMED)
            stored.password == password -> AuthResult.Success(UserAccount(stored.username, email.trim()))
            else -> AuthResult.Failure(AuthFailure.WRONG_PASSWORD)
        }
        if (result is AuthResult.Success) signedInEmail = email.trim()
        return result
    }

    /** The session lives in memory, so it is the account signed in on this object. */
    override suspend fun savedSessionEmail(): String? = signedInEmail

    override suspend fun signOut() {
        delay(delayMillis)
        signedInEmail = null
    }

    override suspend fun deleteAccount(): AuthResult {
        delay(delayMillis)
        val email = signedInEmail ?: return AuthResult.Failure(AuthFailure.UNAVAILABLE)
        accounts.remove(key(email))
        signedInEmail = null
        return AuthResult.Success()
    }

    override suspend fun sendPasswordReset(email: String): AuthResult {
        delay(delayMillis)
        return if (CredentialRules.checkEmail(email) == null) {
            AuthResult.Success()
        } else {
            AuthResult.Failure(AuthFailure.INVALID_EMAIL)
        }
    }

    override suspend fun resetPassword(email: String, code: String, newPassword: String): AuthResult {
        delay(delayMillis)
        if (CredentialRules.checkEmail(email) != null) return AuthResult.Failure(AuthFailure.INVALID_EMAIL)
        if (CredentialRules.checkResetCode(code) != null || code.trim() == WRONG_CODE) {
            return AuthResult.Failure(AuthFailure.INVALID_CODE)
        }
        if (CredentialRules.checkPassword(newPassword) != null) return AuthResult.Failure(AuthFailure.INVALID_PASSWORD)
        val stored = accounts[key(email)]
        if (stored != null) stored.password = newPassword else accounts[key(email)] = StoredAccount(nameFrom(email), newPassword)
        return AuthResult.Success()
    }

    companion object {
        /** The only well-formed code the fake refuses, to test the "código errado" message. */
        const val WRONG_CODE = "000000"

        /** The well-formed sign-up code the fake treats as run out (15 minutes or 5 tries). */
        const val EXPIRED_CODE = "999999"
    }

    private fun key(email: String) = email.trim().lowercase()

    private fun nameFrom(email: String) = email.trim().substringBefore("@")
}
