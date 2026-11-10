package app.bardo.ui.auth

import app.bardo.account.EmailProblem
import app.bardo.account.PasswordProblem

/** What the "Esqueci a senha" screens show. */
data class ForgotPasswordUiState(
    val email: String = "",
    val emailProblem: EmailProblem? = null,
    /** E-mail the instructions were last sent to; null before the first send. */
    val sentTo: String? = null,
    val newPassword: String = "",
    val confirmation: String = "",
    val newPasswordProblem: PasswordProblem? = null,
    val isLoading: Boolean = false,
    /** One-shot signal: "Avançar" worked, open Esqueci a senha 2. */
    val emailSent: Boolean = false,
    /** One-shot signal: the new password was saved, go back to Entrar 3. */
    val passwordRedefined: Boolean = false,
)
