package app.bardo.ui.navigation

import android.net.Uri

/** Names of the screens, used by [BardoNavHost] to go from one to another. */
object BardoDestinations {
    const val SPLASH = "splash"
    const val ONBOARDING = "onboarding"

    /** Group of the account screens: they share what was typed (e-mail, password reset). */
    const val AUTH = "auth"
    const val SIGN_UP_START = "auth/start"
    const val SIGN_UP = "auth/sign-up"
    const val WELCOME_BACK = "auth/welcome"
    const val LOGIN = "auth/login"
    const val FORGOT_PASSWORD = "auth/forgot"
    const val FORGOT_PASSWORD_SENT = "auth/forgot/sent"
    const val RESET_PASSWORD = "auth/forgot/reset"

    /** "Bem vindo de volta, <nome>!" shown for a moment right after signing in. */
    const val SIGNED_IN_ARG_NAME = "name"
    const val SIGNED_IN = "signed-in/{$SIGNED_IN_ARG_NAME}"
    fun signedIn(name: String) = "signed-in/${Uri.encode(name)}"

    /** "Personalizando o Bardo": the questionnaire right after sign-up. */
    const val PERSONALIZATION = "personalization"

    /** TEMPORARY: the TarsosDSP test screen opens until the real home exists. */
    const val HOME = "home"

    /** Lesson 3 practice: Mi menor string by string (provisional entry from the test screen). */
    const val PRACTICE_E_MINOR = "lesson3/practice"
}
