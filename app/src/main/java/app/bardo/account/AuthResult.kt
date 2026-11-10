package app.bardo.account

/** What [AuthRepository] answers. */
sealed interface AuthResult {
    data object Success : AuthResult
    data class Failure(val reason: AuthFailure) : AuthResult
}
