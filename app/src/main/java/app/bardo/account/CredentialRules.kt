package app.bardo.account

/** What a valid e-mail and password look like. Pure Kotlin, so it runs in unit tests without a phone. */
object CredentialRules {

    const val MIN_PASSWORD_LENGTH = 6

    // Deliberately simple: something@something.something, no spaces. The server will have the final say.
    private val EMAIL_PATTERN = Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")

    fun checkEmail(email: String): EmailProblem? = when {
        email.isBlank() -> EmailProblem.EMPTY
        !EMAIL_PATTERN.matches(email.trim()) -> EmailProblem.INVALID
        else -> null
    }

    fun checkPassword(password: String): PasswordProblem? = when {
        password.isEmpty() -> PasswordProblem.EMPTY
        password.length < MIN_PASSWORD_LENGTH -> PasswordProblem.TOO_SHORT
        else -> null
    }

    /** Checks the new password and its confirmation (screen "Redefinindo sua senha"). */
    fun checkNewPassword(password: String, confirmation: String): PasswordProblem? =
        checkPassword(password) ?: if (password != confirmation) PasswordProblem.DOES_NOT_MATCH else null
}
