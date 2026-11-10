package app.bardo.account

/**
 * Everything the app needs from the account server. Screens never talk to a server directly: they
 * call this interface, so the fake version used today ([FakeAuthRepository]) can be swapped for the
 * real one without touching any screen.
 */
interface AuthRepository {

    suspend fun signIn(email: String, password: String): AuthResult

    /** Sends the "redefinir senha" e-mail. */
    suspend fun sendPasswordReset(email: String): AuthResult

    /** Saves the new password chosen on the "Redefinindo sua senha" screen. */
    suspend fun resetPassword(email: String, newPassword: String): AuthResult
}
