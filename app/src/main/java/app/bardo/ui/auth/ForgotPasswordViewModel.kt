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
import app.bardo.account.EmailProblem
import app.bardo.account.PasswordProblem
import app.bardo.account.ResetCodeProblem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Esqueci a senha 1 (e-mail), 2 (e-mail with the code sent) and 3 (code and new password). */
class ForgotPasswordViewModel(private val authRepository: AuthRepository) : ViewModel() {

    private val _state = MutableStateFlow(ForgotPasswordUiState())
    val state: StateFlow<ForgotPasswordUiState> = _state.asStateFlow()

    /** Fills the e-mail with the one typed on the login, if the field is still empty. */
    fun prefillEmail(email: String) = _state.update { if (it.email.isEmpty()) it.copy(email = email) else it }

    fun onEmailChange(email: String) = _state.update { it.copy(email = email, emailProblem = null) }

    fun onCodeChange(code: String) = _state.update { it.copy(code = code, codeProblem = null) }

    fun onNewPasswordChange(password: String) = _state.update { it.copy(newPassword = password, newPasswordProblem = null) }

    fun onConfirmationChange(confirmation: String) =
        _state.update { it.copy(confirmation = confirmation, newPasswordProblem = null) }

    /** "Avançar" (screen 1) and "Reenviar e-mail" (screen 2). */
    fun sendResetEmail() {
        val current = _state.value
        if (current.isLoading) return
        val problem = CredentialRules.checkEmail(current.email)
        if (problem != null) {
            _state.update { it.copy(emailProblem = problem) }
            return
        }
        val email = current.email.trim()
        _state.update { it.copy(isLoading = true) }
        viewModelScope.launch {
            val result = authRepository.sendPasswordReset(email)
            _state.update {
                when {
                    result is AuthResult.Success -> it.copy(isLoading = false, sentTo = email, emailSent = true)
                    result is AuthResult.Failure && result.reason == AuthFailure.UNAVAILABLE ->
                        it.copy(isLoading = false, unavailable = true)
                    else -> it.copy(isLoading = false, emailProblem = EmailProblem.INVALID)
                }
            }
        }
    }

    fun onUnavailableHandled() = _state.update { it.copy(unavailable = false) }

    fun onEmailSentHandled() = _state.update { it.copy(emailSent = false) }

    /** "Confirmar" on Redefinindo sua senha. */
    fun redefinePassword() {
        val current = _state.value
        if (current.isLoading) return
        val codeProblem = CredentialRules.checkResetCode(current.code)
        val problem = CredentialRules.checkNewPassword(current.newPassword, current.confirmation)
        if (codeProblem != null || problem != null) {
            _state.update { it.copy(codeProblem = codeProblem, newPasswordProblem = problem) }
            return
        }
        val email = current.sentTo ?: current.email.trim()
        _state.update { it.copy(isLoading = true) }
        viewModelScope.launch {
            val result = authRepository.resetPassword(email, current.code, current.newPassword)
            _state.update {
                when (result) {
                    is AuthResult.Success -> it.copy(isLoading = false, passwordRedefined = true)
                    is AuthResult.Failure -> when (result.reason) {
                        AuthFailure.INVALID_EMAIL -> it.copy(isLoading = false, emailProblem = EmailProblem.INVALID)
                        AuthFailure.INVALID_CODE -> it.copy(isLoading = false, codeProblem = ResetCodeProblem.WRONG)
                        AuthFailure.UNAVAILABLE -> it.copy(isLoading = false, unavailable = true)
                        else -> it.copy(isLoading = false, newPasswordProblem = PasswordProblem.TOO_SHORT)
                    }
                }
            }
        }
    }

    /** Clears everything once the user is back on the login. */
    fun onPasswordRedefinedHandled() = _state.update { ForgotPasswordUiState() }

    companion object {
        val Factory = viewModelFactory {
            initializer { ForgotPasswordViewModel(AccountServices.authRepository) }
        }
    }
}
