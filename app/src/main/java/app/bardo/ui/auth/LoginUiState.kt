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
    /** The fake server said the password is wrong (only for an account created or reset in this session). */
    val wrongPassword: Boolean = false,
    val isLoading: Boolean = false,
    /** One-shot signal: signed in; the screen moves on and then calls [LoginViewModel.onSignedInHandled]. */
    val signedInAccount: UserAccount? = null,
)
