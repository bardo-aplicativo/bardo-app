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
import app.bardo.account.UsernameProblem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Holds what was typed on "Criando a sua conta" and asks the account to create it. */
class SignUpViewModel(
    private val authRepository: AuthRepository,
    private val knownAccountStore: KnownAccountStore,
) : ViewModel() {

    private val _state = MutableStateFlow(SignUpUiState())
    val state: StateFlow<SignUpUiState> = _state.asStateFlow()

    fun onUsernameChange(username: String) = _state.update { it.copy(username = username, usernameProblem = null) }

    fun onEmailChange(email: String) = _state.update { it.copy(email = email, emailProblem = null, emailAlreadyUsed = false) }

    fun onPasswordChange(password: String) = _state.update { it.copy(password = password, passwordProblem = null) }

    /** "Criar conta". */
    fun submit() {
        val current = _state.value
        if (current.isLoading) return
        val usernameProblem = CredentialRules.checkUsername(current.username)
        val emailProblem = CredentialRules.checkEmail(current.email)
        val passwordProblem = CredentialRules.checkPassword(current.password)
        if (usernameProblem != null || emailProblem != null || passwordProblem != null) {
            _state.update { it.copy(usernameProblem = usernameProblem, emailProblem = emailProblem, passwordProblem = passwordProblem) }
            return
        }
        _state.update { it.copy(isLoading = true) }
        viewModelScope.launch {
            val result = authRepository.signUp(current.username.trim(), current.email.trim(), current.password)
            if (result is AuthResult.Success) result.account?.let(knownAccountStore::save)
            _state.update {
                when (result) {
                    is AuthResult.Success -> it.copy(isLoading = false, signedUpAccount = result.account, needsEmailConfirmation = result.needsEmailConfirmation)
                    is AuthResult.Failure -> when (result.reason) {
                        AuthFailure.EMAIL_ALREADY_USED -> it.copy(isLoading = false, emailAlreadyUsed = true)
                        AuthFailure.INVALID_USERNAME -> it.copy(isLoading = false, usernameProblem = UsernameProblem.INVALID_CHARACTERS)
                        AuthFailure.USERNAME_TAKEN -> it.copy(isLoading = false, usernameProblem = UsernameProblem.TAKEN)
                        AuthFailure.INVALID_PASSWORD -> it.copy(isLoading = false, passwordProblem = PasswordProblem.TOO_SHORT)
                        AuthFailure.UNAVAILABLE -> it.copy(isLoading = false, unavailable = true)
                        else -> it.copy(isLoading = false, emailProblem = EmailProblem.INVALID)
                    }
                }
            }
        }
    }

    fun onUnavailableHandled() = _state.update { it.copy(unavailable = false) }

    fun onSignedUpHandled() = _state.update { SignUpUiState() }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY])
                SignUpViewModel(AccountServices.authRepository, AccountServices.knownAccountStore(app))
            }
        }
    }
}
