package app.bardo.ui.auth

import app.bardo.account.EmailProblem
import app.bardo.account.PasswordProblem
import app.bardo.account.ResetCodeProblem

/** What the "Esqueci a senha" screens show. */
data class ForgotPasswordUiState(
    val email: String = "",
    val emailProblem: EmailProblem? = null,
    /** E-mail the instructions were last sent to; null before the first send. */
    val sentTo: String? = null,
    /** Code from the e-mail, typed on "Redefinindo sua senha". */
    val code: String = "",
    val codeProblem: ResetCodeProblem? = null,
    val newPassword: String = "",
    val confirmation: String = "",
    val newPasswordProblem: PasswordProblem? = null,
    val isLoading: Boolean = false,
    /** One-shot signal: the server could not be reached; the app shows a message and calls onUnavailableHandled. */
    val unavailable: Boolean = false,
    /** One-shot signal: "Avançar" worked, open Esqueci a senha 2. */
    val emailSent: Boolean = false,
    /** One-shot signal: the new password was saved, go back to Entrar 2. */
    val passwordRedefined: Boolean = false,
)
