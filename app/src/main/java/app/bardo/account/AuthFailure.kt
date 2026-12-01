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
    /** The code from the "redefinir senha" e-mail is wrong or expired. */
    INVALID_CODE,
    /** No internet, the server did not answer or refused for another reason (e.g. too many tries). */
    UNAVAILABLE,
}
