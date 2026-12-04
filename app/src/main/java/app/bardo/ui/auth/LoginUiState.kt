package app.bardo.ui.auth

import app.bardo.account.EmailProblem
import app.bardo.account.PasswordProblem
import app.bardo.account.UserAccount

/** What the login form (Entrar 2) shows. */
data class LoginUiState(
    val email: String = "",
    val emailProblem: EmailProblem? = null,
    val password: String = "",
    val passwordProblem: PasswordProblem? = null,
    /** The server said the e-mail and password do not match an account. */
    val wrongPassword: Boolean = false,
    val isLoading: Boolean = false,
    /** One-shot signal: the server could not be reached; the app shows a message and calls onUnavailableHandled. */
    val unavailable: Boolean = false,
    /** One-shot signal: signed in; the screen moves on and then calls [LoginViewModel.onSignedInHandled]. */
    val signedInAccount: UserAccount? = null,
    /** With [signedInAccount]: this account has not answered "Personalizando o Bardo" on this phone yet. */
    val firstTime: Boolean = false,
    /** One-shot signal: this e-mail still needs the sign-up code; the app opens "Confirme seu e-mail". */
    val emailNotConfirmed: String? = null,
)
