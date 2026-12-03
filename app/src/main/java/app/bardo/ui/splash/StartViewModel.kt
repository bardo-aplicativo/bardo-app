package app.bardo.ui.splash

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.bardo.account.AccountServices
import app.bardo.account.AuthRepository
import app.bardo.account.KnownAccountStore
import app.bardo.account.UserAccount
import app.bardo.tutoring.personalization.GetPersonalizationUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Tells the splash where to go next ([StartDestination.decide]): whoever is still signed in goes
 * straight to the home screen; whoever signed out goes to "Bem vindo de volta" (Entrar 1); everyone
 * else sees the onboarding.
 */
class StartViewModel(
    knownAccountStore: KnownAccountStore,
    private val authRepository: AuthRepository,
    private val answeredQuestionnaire: suspend (email: String) -> Boolean,
) : ViewModel() {

    val knownAccount: UserAccount? = knownAccountStore.load()

    private val _destination = MutableStateFlow<StartDestination?>(null)

    /** Null while the saved session is still loading. */
    val destination: StateFlow<StartDestination?> = _destination.asStateFlow()

    init {
        viewModelScope.launch {
            val known = knownAccount
            val sessionEmail = if (known == null) null else authRepository.savedSessionEmail()
            val answered = known != null && sessionEmail != null && answeredQuestionnaire(known.email)
            _destination.value = StartDestination.decide(known, sessionEmail) { answered }
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY])
                StartViewModel(AccountServices.knownAccountStore(app), AccountServices.authRepository) { email ->
                    GetPersonalizationUseCase.forAccount(app, email)() != null
                }
            }
        }
    }
}
