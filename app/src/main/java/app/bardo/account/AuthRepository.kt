package app.bardo.account

/**
 * Everything the app needs from the account server. Screens never talk to a server directly: they
 * call this interface, so the fake version used today ([FakeAuthRepository]) can be swapped for the
 * real one without touching any screen.
 */
interface AuthRepository {

    /** "Criar conta" on "Criando a sua conta". */
    suspend fun signUp(username: String, email: String, password: String): AuthResult

    suspend fun signIn(email: String, password: String): AuthResult

    /** Sends the "redefinir senha" e-mail. */
    suspend fun sendPasswordReset(email: String): AuthResult

    /** Saves the new password chosen on the "Redefinindo sua senha" screen. */
    suspend fun resetPassword(email: String, newPassword: String): AuthResult
}
