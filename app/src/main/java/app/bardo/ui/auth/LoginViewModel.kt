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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Holds what was typed on Entrar 2 (e-mail) and Entrar 3 (password) and asks the account to sign in. */
class LoginViewModel(private val authRepository: AuthRepository) : ViewModel() {

    private val _state = MutableStateFlow(LoginUiState())
    val state: StateFlow<LoginUiState> = _state.asStateFlow()

    fun onEmailChange(email: String) = _state.update { it.copy(email = email, emailProblem = null) }

    fun onPasswordChange(password: String) =
        _state.update { it.copy(password = password, passwordProblem = null, wrongPassword = false) }

    /** "Avançar" on Entrar 2. Returns true when the e-mail looks right and Entrar 3 can open. */
    fun submitEmail(): Boolean {
        val problem = CredentialRules.checkEmail(_state.value.email)
        _state.update { it.copy(emailProblem = problem) }
        return problem == null
    }

    /** "Entrar" on Entrar 3. */
    fun submitPassword() {
        val current = _state.value
        if (current.isLoading) return
        val problem = CredentialRules.checkPassword(current.password)
        if (problem != null) {
            _state.update { it.copy(passwordProblem = problem) }
            return
        }
        _state.update { it.copy(isLoading = true) }
        viewModelScope.launch {
            val result = authRepository.signIn(current.email.trim(), current.password)
            _state.update {
                when (result) {
                    AuthResult.Success -> it.copy(isLoading = false, signedIn = true)
                    is AuthResult.Failure -> when (result.reason) {
                        AuthFailure.WRONG_PASSWORD -> it.copy(isLoading = false, wrongPassword = true)
                        AuthFailure.INVALID_EMAIL -> it.copy(isLoading = false, emailProblem = EmailProblem.INVALID)
                        AuthFailure.INVALID_PASSWORD -> it.copy(isLoading = false, passwordProblem = PasswordProblem.TOO_SHORT)
                    }
                }
            }
        }
    }

    fun onSignedInHandled() = _state.update { LoginUiState() }

    /** After "Redefinindo sua senha": back on Entrar 3 with that e-mail and an empty password. */
    fun onPasswordRedefined(email: String) = _state.update { LoginUiState(email = email) }

    companion object {
        val Factory = viewModelFactory {
            initializer { LoginViewModel(AccountServices.authRepository) }
        }
    }
}
