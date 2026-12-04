package app.bardo.ui.auth

import app.bardo.account.ResetCodeProblem

/** What "Confirme seu e-mail" shows: the code e-mailed after sign-up, "Confirmar" and "Reenviar código". */
data class ConfirmEmailUiState(
    val email: String = "",
    val code: String = "",
    val codeProblem: ResetCodeProblem? = null,
    val isLoading: Boolean = false,
    /** Seconds until "Reenviar código" works again; 0 = it works now. */
    val resendInSeconds: Int = 0,
    val resending: Boolean = false,
    /** One-shot signal: a new code was sent; the app shows a message and calls onResentHandled. */
    val resent: Boolean = false,
    /** One-shot signal: 10 codes today already; the app shows a message and calls onResendLimitHandled. */
    val resendLimit: Boolean = false,
    /** One-shot signal: the server could not be reached; the app shows a message and calls onUnavailableHandled. */
    val unavailable: Boolean = false,
    /** One-shot signal: the e-mail is confirmed; the app shows "Cadastro confirmado!" and calls onConfirmedHandled. */
    val confirmed: Boolean = false,
) {
    val canResend: Boolean get() = resendInSeconds == 0 && !resending
}
