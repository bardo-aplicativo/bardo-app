package app.bardo.account

/** What a valid e-mail and password look like. Pure Kotlin, so it runs in unit tests without a phone. */
object CredentialRules {

    const val MIN_PASSWORD_LENGTH = 6
    const val MIN_USERNAME_LENGTH = 3

    /** Digits in the "redefinir senha" code. Must match "Email OTP Length" on Supabase (docs/supabase-configuracao.md). */
    const val RESET_CODE_LENGTH = 6

    // Letters (accents included), digits, "_" and ".": e.g. "bardo_o_pombo67", as in Figma.
    private val USERNAME_PATTERN = Regex("^[\\p{L}0-9_.]+$")

    // Deliberately simple: something@something.something, no spaces. The server will have the final say.
    private val EMAIL_PATTERN = Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")

    fun checkUsername(username: String): UsernameProblem? = when {
        username.isBlank() -> UsernameProblem.EMPTY
        username.trim().length < MIN_USERNAME_LENGTH -> UsernameProblem.TOO_SHORT
        !USERNAME_PATTERN.matches(username.trim()) -> UsernameProblem.INVALID_CHARACTERS
        else -> null
    }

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

    /** Checks the code typed from the "redefinir senha" e-mail (spaces are ignored). */
    fun checkResetCode(code: String): ResetCodeProblem? {
        val digits = code.filterNot(Char::isWhitespace)
        return when {
            digits.isEmpty() -> ResetCodeProblem.EMPTY
            digits.length != RESET_CODE_LENGTH || !digits.all(Char::isDigit) -> ResetCodeProblem.INVALID_FORMAT
            else -> null
        }
    }

    /** Checks the new password and its confirmation (screen "Redefinindo sua senha"). */
    fun checkNewPassword(password: String, confirmation: String): PasswordProblem? =
        checkPassword(password) ?: if (password != confirmation) PasswordProblem.DOES_NOT_MATCH else null
}
