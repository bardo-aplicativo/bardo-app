package app.bardo.account

/** What [AuthRepository] answers. */
sealed interface AuthResult {
    /**
     * It worked. [account] is filled in by sign-in and sign-up; the other calls leave it null.
     * [needsEmailConfirmation]: after sign-up only, the server e-mailed a code that must be typed on
     * "Confirme seu e-mail" before the account can sign in.
     */
    data class Success(val account: UserAccount? = null, val needsEmailConfirmation: Boolean = false) : AuthResult
    data class Failure(val reason: AuthFailure) : AuthResult
}
