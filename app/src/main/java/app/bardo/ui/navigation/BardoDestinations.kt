package app.bardo.ui.navigation

/** Names of the screens, used by [BardoNavHost] to go from one to another. */
object BardoDestinations {
    const val SPLASH = "splash"
    const val ONBOARDING = "onboarding"

    /** Group of the login screens: they share the e-mail typed and the password reset. */
    const val AUTH = "auth"
    const val WELCOME_BACK = "auth/welcome"
    const val LOGIN_EMAIL = "auth/email"
    const val LOGIN_PASSWORD = "auth/password"
    const val FORGOT_PASSWORD = "auth/forgot"
    const val FORGOT_PASSWORD_SENT = "auth/forgot/sent"
    const val RESET_PASSWORD = "auth/forgot/reset"

    /** TEMPORARY: after signing in, the TarsosDSP test screen opens until the real home exists. */
    const val HOME = "home"
}
