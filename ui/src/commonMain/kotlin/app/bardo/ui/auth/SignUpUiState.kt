package app.bardo.ui.auth

import app.bardo.account.EmailProblem
import app.bardo.account.PasswordProblem
import app.bardo.account.UserAccount
import app.bardo.account.UsernameProblem

/** What "Criando a sua conta" (Cadastro 2) shows. */
data class SignUpUiState(
    val username: String = "",
    val usernameProblem: UsernameProblem? = null,
    val email: String = "",
    val emailProblem: EmailProblem? = null,
    val emailAlreadyUsed: Boolean = false,
    val password: String = "",
    val passwordProblem: PasswordProblem? = null,
    val isLoading: Boolean = false,
    /** One-shot signal: the server could not be reached; the app shows a message and calls onUnavailableHandled. */
    val unavailable: Boolean = false,
    /** One-shot signal: account created; the screen moves on and then calls [SignUpViewModel.onSignedUpHandled]. */
    val signedUpAccount: UserAccount? = null,
    /** With [signedUpAccount]: the server e-mailed a code to confirm the e-mail ("Confirme seu e-mail"). */
    val needsEmailConfirmation: Boolean = false,
)
