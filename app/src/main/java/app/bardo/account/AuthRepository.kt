package app.bardo.account

/**
 * Everything the app needs from the account server. Screens never talk to a server directly: they
 * call this interface. The app uses [SupabaseAuthRepository]; [FakeAuthRepository] stays for tests.
 */
interface AuthRepository {

    /**
     * "Criar conta" on "Criando a sua conta". When the server asks for e-mail confirmation, the
     * result says [AuthResult.Success.needsEmailConfirmation] and a code is on its way.
     */
    suspend fun signUp(username: String, email: String, password: String): AuthResult

    /**
     * "Confirmar" on "Confirme seu e-mail": checks the [code] e-mailed after sign-up. Leaves the user
     * signed out: next, they sign in on Entrar 2, like everyone else.
     */
    suspend fun confirmSignUp(email: String, code: String): AuthResult

    /** "Reenviar código" on "Confirme seu e-mail". The server allows about one per minute. */
    suspend fun resendSignUpCode(email: String): AuthResult

    suspend fun signIn(email: String, password: String): AuthResult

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
}
