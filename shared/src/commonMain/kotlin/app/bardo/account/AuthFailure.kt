package app.bardo.account

/** Why an [AuthRepository] call failed. Screens turn each one into a message from strings.xml. */
enum class AuthFailure {
    INVALID_USERNAME,
    INVALID_EMAIL,
    INVALID_PASSWORD,
    WRONG_PASSWORD,
    EMAIL_ALREADY_USED,
    /** Another account already has this user name. */
    USERNAME_TAKEN,
    /** The code from the e-mail ("redefinir senha" or "confirme seu e-mail") is wrong or expired. */
    INVALID_CODE,
    /** The account exists but its e-mail was not confirmed with the code yet. */
    EMAIL_NOT_CONFIRMED,
    /** The sign-up code ran out (15 minutes or 5 wrong tries): ask for a new one with "Reenviar código". */
    CODE_EXPIRED,
    /** Too many sign-up codes today (10 per account): try again tomorrow. */
    TOO_MANY_CODES,
    /** No internet, the server did not answer or refused for another reason (e.g. too many tries). */
    UNAVAILABLE,
}
