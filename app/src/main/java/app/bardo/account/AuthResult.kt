package app.bardo.account

/** What [AuthRepository] answers. */
sealed interface AuthResult {
    /** It worked. [account] is filled in by sign-in and sign-up; the password-reset calls leave it null. */
    data class Success(val account: UserAccount? = null) : AuthResult
    data class Failure(val reason: AuthFailure) : AuthResult
}
