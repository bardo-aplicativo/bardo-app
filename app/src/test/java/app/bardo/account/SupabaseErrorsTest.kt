package app.bardo.account

import org.junit.Assert.assertEquals
import org.junit.Test

class SupabaseErrorsTest {

    @Test
    fun `wrong e-mail or password becomes wrong password`() {
        assertEquals(AuthFailure.WRONG_PASSWORD, SupabaseErrors.toAuthFailure("invalid_credentials"))
    }

    @Test
    fun `e-mail already registered is reported as such`() {
        assertEquals(AuthFailure.EMAIL_ALREADY_USED, SupabaseErrors.toAuthFailure("user_already_exists"))
        assertEquals(AuthFailure.EMAIL_ALREADY_USED, SupabaseErrors.toAuthFailure("email_exists"))
    }

    @Test
    fun `wrong or expired reset code becomes invalid code`() {
        assertEquals(AuthFailure.INVALID_CODE, SupabaseErrors.toAuthFailure("otp_expired"))
    }

    @Test
    fun `password refused by the server becomes invalid password`() {
        assertEquals(AuthFailure.INVALID_PASSWORD, SupabaseErrors.toAuthFailure("weak_password"))
        assertEquals(AuthFailure.INVALID_PASSWORD, SupabaseErrors.toAuthFailure("same_password"))
    }

    @Test
    fun `unknown or missing codes never blame the user`() {
        assertEquals(AuthFailure.UNAVAILABLE, SupabaseErrors.toAuthFailure("over_email_send_rate_limit"))
        assertEquals(AuthFailure.UNAVAILABLE, SupabaseErrors.toAuthFailure(null))
    }

    @Test
    fun `an account waiting for the sign-up code is reported as not confirmed`() {
        // Before 2026-12-03 this was UNAVAILABLE: "Confirm email" was off and it could not happen.
        assertEquals(AuthFailure.EMAIL_NOT_CONFIRMED, SupabaseErrors.toAuthFailure("email_not_confirmed"))
    }
}
