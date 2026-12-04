package app.bardo.account

/**
 * Turns the error codes Supabase Auth answers with (e.g. "invalid_credentials") into [AuthFailure].
 * Pure Kotlin, so the translation is tested without a server.
 *
 * Codes: https://supabase.com/docs/guides/auth/debugging/error-codes
 */
internal object SupabaseErrors {

    /** [code] is the "error_code" of the answer; null when the server did not send one. */
    fun toAuthFailure(code: String?): AuthFailure = when (code) {
        "invalid_credentials" -> AuthFailure.WRONG_PASSWORD
        "user_already_exists", "email_exists" -> AuthFailure.EMAIL_ALREADY_USED
        "email_address_invalid", "validation_failed" -> AuthFailure.INVALID_EMAIL
        "weak_password", "same_password" -> AuthFailure.INVALID_PASSWORD
        "otp_expired", "otp_disabled", "bad_jwt", "session_not_found" -> AuthFailure.INVALID_CODE
        "email_not_confirmed" -> AuthFailure.EMAIL_NOT_CONFIRMED
        else -> AuthFailure.UNAVAILABLE
    }
}
