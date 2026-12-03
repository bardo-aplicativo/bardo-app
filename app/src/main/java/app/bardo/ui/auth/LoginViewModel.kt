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
import app.bardo.tutoring.personalization.GetPersonalizationUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Holds what was typed on Entrar 2 and asks the account to sign in. */
class LoginViewModel(
    private val authRepository: AuthRepository,
    private val knownAccountStore: KnownAccountStore,
    /** True when the account with this e-mail has not answered "Personalizando o Bardo" yet. */
    private val isFirstTime: suspend (email: String) -> Boolean = { false },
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
            val firstTime = result is AuthResult.Success && isFirstTime(current.email.trim())
            _state.update {
                when (result) {
                    is AuthResult.Success -> it.copy(isLoading = false, signedInAccount = result.account, firstTime = firstTime)
                    is AuthResult.Failure -> when (result.reason) {
                        AuthFailure.WRONG_PASSWORD -> it.copy(isLoading = false, wrongPassword = true)
                        AuthFailure.INVALID_PASSWORD -> it.copy(isLoading = false, passwordProblem = PasswordProblem.TOO_SHORT)
                        AuthFailure.UNAVAILABLE -> it.copy(isLoading = false, unavailable = true)
                        AuthFailure.EMAIL_NOT_CONFIRMED -> it.copy(isLoading = false, emailNotConfirmed = current.email.trim())
                        else -> it.copy(isLoading = false, emailProblem = EmailProblem.INVALID)
                    }
                }
            }
        }
    }

    fun onUnavailableHandled() = _state.update { it.copy(unavailable = false) }

    fun onEmailNotConfirmedHandled() = _state.update { it.copy(emailNotConfirmed = null, password = "") }

    fun onSignedInHandled() = _state.update { it.copy(password = "", signedInAccount = null, firstTime = false) }

    /** Right after "Criar conta": Entrar 2 with the new account's e-mail, to sign in with it. */
    fun onSignedUp(email: String) = _state.update { LoginUiState(email = email) }

    /** After "Redefinindo sua senha": back on Entrar 2 with that e-mail and an empty password. */
    fun onPasswordRedefined(email: String) = _state.update { LoginUiState(email = email) }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY])
                LoginViewModel(AccountServices.authRepository, AccountServices.knownAccountStore(app)) { email ->
                    GetPersonalizationUseCase.forAccount(app, email)() == null
                }
            }
        }
    }
}
