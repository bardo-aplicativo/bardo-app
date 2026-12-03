package app.bardo.ui.splash

import app.bardo.account.UserAccount

/** Where the app goes after the splash. */
enum class StartDestination {
    /** Nobody ever signed in on this phone: the onboarding slides, then the sign-up. */
    ONBOARDING,

    /** Someone signed in here before but is signed out now ("Sair"): "Bem vindo de volta" and Entrar. */
    WELCOME_BACK,

    /** Still signed in, but the questionnaire was not answered on this phone. */
    PERSONALIZATION,

    /** Still signed in: straight to the home screen, with no welcome screen (decided on 2026-12-03). */
    HOME,
    ;

    companion object {
        /**
         * @param knownAccount the last account that signed in on this phone.
         * @param sessionEmail the e-mail of the session saved on this phone, or null.
         * @param answeredQuestionnaire whether that account answered "Personalizando o Bardo" here.
         */
        fun decide(knownAccount: UserAccount?, sessionEmail: String?, answeredQuestionnaire: () -> Boolean): StartDestination = when {
            knownAccount == null -> ONBOARDING
            // The session must be the account the app knows: its name says "Olá" on the home screen.
            sessionEmail == null || !sessionEmail.trim().equals(knownAccount.email.trim(), ignoreCase = true) -> WELCOME_BACK
            !answeredQuestionnaire() -> PERSONALIZATION
            else -> HOME
        }
    }
}
