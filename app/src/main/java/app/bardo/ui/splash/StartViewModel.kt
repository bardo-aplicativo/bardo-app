package app.bardo.ui.splash

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.bardo.account.AccountServices
import app.bardo.account.KnownAccountStore
import app.bardo.account.UserAccount

/**
 * Tells the splash where to go next: whoever already signed in on this phone goes to
 * "Bem vindo de volta" (Entrar 1); everyone else sees the onboarding.
 */
class StartViewModel(knownAccountStore: KnownAccountStore) : ViewModel() {

    val knownAccount: UserAccount? = knownAccountStore.load()

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY])
                StartViewModel(AccountServices.knownAccountStore(app))
            }
        }
    }
}
