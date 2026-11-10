package app.bardo.ui.auth

import app.bardo.account.EmailProblem
import app.bardo.account.PasswordProblem

/** What the login screens (Entrar 2 and 3) show. */
data class LoginUiState(
    val email: String = "",
    val emailProblem: EmailProblem? = null,
    val password: String = "",
    val passwordProblem: PasswordProblem? = null,
    /** The fake server said the password is wrong (only after a password was redefined). */
    val wrongPassword: Boolean = false,
    val isLoading: Boolean = false,
    /** One-shot signal: the screen navigates on and then calls [LoginViewModel.onSignedInHandled]. */
    val signedIn: Boolean = false,
)
