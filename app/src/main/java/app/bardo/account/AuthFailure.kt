package app.bardo.account

/** Why an [AuthRepository] call failed. Screens turn each one into a message from strings.xml. */
enum class AuthFailure {
    INVALID_USERNAME,
    INVALID_EMAIL,
    INVALID_PASSWORD,
    WRONG_PASSWORD,
    EMAIL_ALREADY_USED,
}
