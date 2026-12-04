package app.bardo.account

/**
 * Everything the app needs from the account server. Screens never talk to a server directly: they
 * call this interface. The app uses [SupabaseAuthRepository]; [FakeAuthRepository] stays for tests.
 */
interface AuthRepository {

    /**
     * "Criar conta" on "Criando a sua conta". Every new account confirms its e-mail with a 6-digit
     * code (decided on 2026-12-04): the result says [AuthResult.Success.needsEmailConfirmation] and the
     * code is on its way. Leaves the user signed out.
     */
    suspend fun signUp(username: String, email: String, password: String): AuthResult

    /**
     * "Confirmar" on "Confirme seu e-mail": compares the [code] typed with the one the server keeps for
     * this account. Wrong: [AuthFailure.INVALID_CODE]; ran out: [AuthFailure.CODE_EXPIRED]. Leaves the
     * user signed out: next, they sign in on Entrar 2, like everyone else.
     */
    suspend fun confirmSignUp(email: String, code: String): AuthResult

    /**
     * "Reenviar código" on "Confirme seu e-mail": a new code (the old one stops working). The server
     * sends at most one per minute and 10 per day ([AuthFailure.TOO_MANY_CODES]).
     */
    suspend fun resendSignUpCode(email: String): AuthResult

    /**
     * "Entrar". An account that has not confirmed its e-mail answers [AuthFailure.EMAIL_NOT_CONFIRMED],
     * stays signed out and has a valid code in its e-mail (a new one if the old ran out).
     */
    suspend fun signIn(email: String, password: String): AuthResult

    /**
     * The e-mail of the account whose session is saved on this phone, or null if nobody is signed in.
     * The app asks it on the splash: whoever already signed in goes straight to the home screen,
     * without signing in again (decided on 2026-12-03). Works offline. Never fails: any problem is null.
     */
    suspend fun savedSessionEmail(): String?

    /** Sends the "redefinir senha" e-mail, with a code of [CredentialRules.RESET_CODE_LENGTH] digits. */
    suspend fun sendPasswordReset(email: String): AuthResult

    /**
     * Checks the [code] from the e-mail and saves the new password chosen on the "Redefinindo sua
     * senha" screen. Leaves the user signed out: next, they sign in with the new password.
     */
    suspend fun resetPassword(email: String, code: String, newPassword: String): AuthResult

    /**
     * "Sair" in the Home menu: ends the session on this phone. Never fails: without internet the
     * session is still forgotten here. The name and e-mail stay in [KnownAccountStore], so the app
     * opens on "Bem vindo de volta" next time.
     */
    suspend fun signOut()

    /**
     * TEMPORARY "Excluir conta" in the Home menu (decided on 2026-12-04, to test the sign-up code
     * with the same e-mail): deletes the signed-in account and everything that is its on the server,
     * then signs out.
     */
    suspend fun deleteAccount(): AuthResult
}
