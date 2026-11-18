package app.bardo.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.bardo.account.AccountServices
import app.bardo.account.AuthFailure
import app.bardo.account.AuthRepository
import app.bardo.account.AuthResult
import app.bardo.account.CredentialRules
import app.bardo.account.EmailProblem
import app.bardo.account.KnownAccountStore
import app.bardo.account.PasswordProblem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Holds what was typed on Entrar 2 and asks the account to sign in. */
class LoginViewModel(
    private val authRepository: AuthRepository,
    private val knownAccountStore: KnownAccountStore,
) : ViewModel() {

    // If someone already signed in on this phone, their e-mail comes filled in.
    private val _state = MutableStateFlow(LoginUiState(email = knownAccountStore.load()?.email.orEmpty()))
    val state: StateFlow<LoginUiState> = _state.asStateFlow()

    fun onEmailChange(email: String) = _state.update { it.copy(email = email, emailProblem = null, wrongPassword = false) }

    fun onPasswordChange(password: String) =
        _state.update { it.copy(password = password, passwordProblem = null, wrongPassword = false) }

    /** "Entrar". */
    fun submit() {
        val current = _state.value
        if (current.isLoading) return
        val emailProblem = CredentialRules.checkEmail(current.email)
        val passwordProblem = CredentialRules.checkPassword(current.password)
        if (emailProblem != null || passwordProblem != null) {
            _state.update { it.copy(emailProblem = emailProblem, passwordProblem = passwordProblem) }
            return
        }
        _state.update { it.copy(isLoading = true) }
        viewModelScope.launch {
            val result = authRepository.signIn(current.email.trim(), current.password)
            if (result is AuthResult.Success) result.account?.let(knownAccountStore::save)
            _state.update {
                when (result) {
                    is AuthResult.Success -> it.copy(isLoading = false, signedInAccount = result.account)
                    is AuthResult.Failure -> when (result.reason) {
                        AuthFailure.WRONG_PASSWORD -> it.copy(isLoading = false, wrongPassword = true)
                        AuthFailure.INVALID_PASSWORD -> it.copy(isLoading = false, passwordProblem = PasswordProblem.TOO_SHORT)
                        AuthFailure.UNAVAILABLE -> it.copy(isLoading = false, unavailable = true)
                        else -> it.copy(isLoading = false, emailProblem = EmailProblem.INVALID)
                    }
                }
            }
        }
    }

    fun onUnavailableHandled() = _state.update { it.copy(unavailable = false) }

    fun onSignedInHandled() = _state.update { it.copy(password = "", signedInAccount = null) }

    /** After "Redefinindo sua senha": back on Entrar 2 with that e-mail and an empty password. */
    fun onPasswordRedefined(email: String) = _state.update { LoginUiState(email = email) }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY])
                LoginViewModel(AccountServices.authRepository, AccountServices.knownAccountStore(app))
            }
        }
    }
}
