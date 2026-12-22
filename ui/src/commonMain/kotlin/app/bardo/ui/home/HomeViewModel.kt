package app.bardo.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.bardo.account.AccountServices
import app.bardo.account.AuthResult
import app.bardo.tutoring.ForgetStudentUseCase
import app.bardo.tutoring.gamification.RewardUseCase
import app.bardo.tutoring.lesson.PartsProgress
import app.bardo.tutoring.GetChordMasteryUseCase
import app.bardo.tutoring.MasteryLevel
import app.bardo.tutoring.lesson.ChordFamily
import app.bardo.tutoring.lesson.ChordLessonCatalog
import app.bardo.tutoring.lesson.PlayAlongCatalog
import app.bardo.tutoring.lesson.SongPath
import app.bardo.tutoring.lesson.PartsProgressUseCase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * The Home: the name in "Olá, <nome>!", the hamburger menu and "Sair".
 *
 * @param signOut ends the session ([app.bardo.account.AuthRepository.signOut]).
 * @param deleteAccount TEMPORARY "Excluir conta": deletes the account on the server and makes the
 *   phone forget it; true when it worked.
 */
class HomeViewModel(
    userName: String?,
    private val signOut: suspend () -> Unit,
    private val deleteAccount: suspend () -> Boolean = { false },
    private val loadParts: suspend () -> PartsProgress = { PartsProgress() },
    private val loadPractice: suspend () -> RewardUseCase.Summary? = { null },
    private val loadChordsMastered: suspend () -> Map<ChordFamily, Int> = { emptyMap() },
    private val loadSongsWithAStar: suspend () -> Int? = { null },
    private val loadNextPathSong: suspend () -> String? = { null },
) : ViewModel() {

    private val _state = MutableStateFlow(HomeUiState(userName = userName))
    val state: StateFlow<HomeUiState> = _state.asStateFlow()

    /** Reads the stars of "Partes do violão" again (each time the Home comes back on screen). */
    fun refreshParts() {
        viewModelScope.launch {
            val parts = loadParts()
            val practice = runCatching { loadPractice() }.getOrNull()
            val chords = runCatching { loadChordsMastered() }.getOrDefault(emptyMap())
            val songs = runCatching { loadSongsWithAStar() }.getOrNull()
            val next = runCatching { loadNextPathSong() }.getOrNull()
            _state.update { it.copy(parts = parts, practice = practice, chordsMastered = chords, songsWithAStar = songs, nextPathSong = next) }
        }
    }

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

    fun askDelete() = _state.update { it.askDelete() }

    fun cancelDelete() = _state.update { it.cancelDelete() }

    fun confirmDelete() {
        if (_state.value.deleting) return
        _state.update { it.startDelete() }
        viewModelScope.launch {
            val deleted = try {
                deleteAccount.invoke()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                false
            }
            _state.update { it.finishDelete(deleted) }
        }
    }

    fun onAccountDeletedHandled() = _state.update { it.copy(accountDeleted = false) }

    fun onDeleteFailedHandled() = _state.update { it.copy(deleteFailed = false) }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                // The account that signed in: the login saved its name on this phone.
                val name = AccountServices.knownAccountStore().load()?.username?.takeIf { it.isNotBlank() }
                val repository = AccountServices.authRepository
                val known = AccountServices.knownAccountStore()
                HomeViewModel(
                    userName = name,
                    signOut = { repository.signOut() },
                    deleteAccount = {
                        val email = known.load()?.email
                        val deleted = repository.deleteAccount() is AuthResult.Success
                        if (deleted) {
                            // The phone forgets the account too: the app opens as on a new phone.
                            email?.let { ForgetStudentUseCase.forAccount(it)() }
                            known.clear()
                        }
                        deleted
                    },
                    loadParts = {
                        val email = known.load()?.email
                        email?.let { PartsProgressUseCase.forAccount(it).load() } ?: PartsProgress()
                    },
                    loadPractice = { RewardUseCase.forAccount(known.load()?.email).summary(RewardUseCase.today()) },
                    loadChordsMastered = {
                        val mastery = GetChordMasteryUseCase.forSignedInUser()
                        ChordFamily.entries.associateWith { family ->
                            ChordLessonCatalog.of(family).count { runCatching { mastery(it.chord.id) }.getOrNull() == MasteryLevel.MASTERED }
                        }
                    },
                    loadSongsWithAStar = { PlayAlongCatalog.songsWithAStar(RewardUseCase.forAccount(known.load()?.email).bests()) },
                    loadNextPathSong = { SongPath.nextToEarn(RewardUseCase.forAccount(known.load()?.email).bests())?.id },
                )
            }
        }
    }
}
