package app.bardo.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.bardo.account.AccountServices
import app.bardo.account.AuthFailure
import app.bardo.account.AuthRepository
import app.bardo.account.AuthResult
import app.bardo.account.CredentialRules
import app.bardo.account.ResetCodeProblem
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * "Confirme seu e-mail" (decided on 2026-12-03, code made by the database since 2026-12-04): after
 * "Criar conta" the student types the 6-digit code from the e-mail; the 6th digit sends it at once.
 * A right code shows "Cadastro confirmado!", then Entrar 2. "Reenviar código" waits
 * [resendWaitSeconds] between tries, the limit of the server.
 */
class ConfirmEmailViewModel(
    private val authRepository: AuthRepository,
    private val resendWaitSeconds: Int = RESEND_WAIT_SECONDS,
) : ViewModel() {

    private val _state = MutableStateFlow(ConfirmEmailUiState())
    val state: StateFlow<ConfirmEmailUiState> = _state.asStateFlow()

    private var countdown: Job? = null

    /**
     * Opens the screen for [email]. [codeJustSent]: right after "Criar conta" a code is on its way, so
     * "Reenviar código" waits; coming from Entrar 2 it works at once.
     */
    fun start(email: String, codeJustSent: Boolean) {
        countdown?.cancel()
        _state.value = ConfirmEmailUiState(email = email.trim())
        if (codeJustSent) startCountdown()
    }

    /** Keeps only digits, at most [CredentialRules.RESET_CODE_LENGTH]; the last digit sends the code. */
    fun onCodeChange(code: String) {
        val digits = code.filter(Char::isDigit).take(CredentialRules.RESET_CODE_LENGTH)
        val before = _state.value.code
        _state.update { it.copy(code = digits, codeProblem = null) }
        if (digits.length == CredentialRules.RESET_CODE_LENGTH && digits != before) confirm()
    }

    /** "Confirmar". */
    fun confirm() {
        val current = _state.value
        if (current.isLoading) return
        val problem = CredentialRules.checkResetCode(current.code)
        if (problem != null) {
            _state.update { it.copy(codeProblem = problem) }
            return
        }
        _state.update { it.copy(isLoading = true) }
        viewModelScope.launch {
            val result = authRepository.confirmSignUp(current.email, current.code)
            _state.update {
                when {
                    result is AuthResult.Success -> it.copy(isLoading = false, confirmed = true)
                    result is AuthResult.Failure && result.reason == AuthFailure.INVALID_CODE ->
                        it.copy(isLoading = false, codeProblem = ResetCodeProblem.WRONG)
                    result is AuthResult.Failure && result.reason == AuthFailure.CODE_EXPIRED ->
                        it.copy(isLoading = false, codeProblem = ResetCodeProblem.EXPIRED)
                    else -> it.copy(isLoading = false, unavailable = true)
                }
            }
        }
    }

    /** "Reenviar código". */
    fun resend() {
        val current = _state.value
        if (!current.canResend) return
        _state.update { it.copy(resending = true) }
        viewModelScope.launch {
            val result = authRepository.resendSignUpCode(current.email)
            val limit = result is AuthResult.Failure && result.reason == AuthFailure.TOO_MANY_CODES
            _state.update {
                when {
                    // The old code stops working: start the boxes again.
                    result is AuthResult.Success -> it.copy(resending = false, resent = true, code = "", codeProblem = null)
                    limit -> it.copy(resending = false, resendLimit = true)
                    else -> it.copy(resending = false, unavailable = true)
                }
            }
            if (result is AuthResult.Success) startCountdown()
        }
    }

    private fun startCountdown() {
        countdown?.cancel()
        countdown = viewModelScope.launch {
            for (left in resendWaitSeconds downTo 1) {
                _state.update { it.copy(resendInSeconds = left) }
                delay(1_000)
            }
            _state.update { it.copy(resendInSeconds = 0) }
        }
    }

    fun onResentHandled() = _state.update { it.copy(resent = false) }

    fun onUnavailableHandled() = _state.update { it.copy(unavailable = false) }

    fun onResendLimitHandled() = _state.update { it.copy(resendLimit = false) }

    fun onConfirmedHandled() = _state.update { it.copy(confirmed = false, code = "") }

    companion object {
        /** The database sends at most one code per minute to the same account. */
        const val RESEND_WAIT_SECONDS = 60

        val Factory = viewModelFactory {
            initializer { ConfirmEmailViewModel(AccountServices.authRepository) }
        }
    }
}
