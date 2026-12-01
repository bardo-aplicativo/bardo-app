package app.bardo.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.bardo.account.AccountServices
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * The Home: the name in "Olá, <nome>!", the hamburger menu and "Sair".
 *
 * @param signOut ends the session ([app.bardo.account.AuthRepository.signOut]).
 */
class HomeViewModel(userName: String?, private val signOut: suspend () -> Unit) : ViewModel() {

    private val _state = MutableStateFlow(HomeUiState(userName = userName))
    val state: StateFlow<HomeUiState> = _state.asStateFlow()

    fun toggleMenu() = _state.update { it.toggleMenu() }

    fun closeMenu() = _state.update { it.closeMenu() }

    fun signOut() {
        if (_state.value.signingOut) return
        _state.update { it.startSignOut() }
        viewModelScope.launch {
            try {
                signOut.invoke()
            } finally {
                // signOut never fails: without internet the session is still forgotten on the phone.
                _state.update { it.finishSignOut() }
            }
        }
    }

    fun onSignedOutHandled() = _state.update { it.copy(signedOut = false) }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY])
                // The account that signed in: the login saved its name on this phone.
                val name = AccountServices.knownAccountStore(app).load()?.username?.takeIf { it.isNotBlank() }
                val repository = AccountServices.authRepository
                HomeViewModel(name) { repository.signOut() }
            }
        }
    }
}
