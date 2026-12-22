package app.bardo.ui.home

import app.bardo.ui.components.FollowOrientation
import app.bardo.ui.components.ScreenOrientation
import app.bardo.ui.platform.PlatformBackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.viewmodel.compose.viewModel
import app.bardo.tutoring.lesson.LessonId
import app.bardo.tutoring.lesson.ChordFamily

/**
 * The Home as one destination of the app. With the menu open, the phone's Back button closes it;
 * with it closed, Back works as usual (closes the app).
 *
 * @param onMenuItem the menu items that have no screen yet ("chega em breve").
 * @param onSignedOut after "Sair": the app goes to "Bem vindo de volta".
 * @param onLesson a card with a lesson was tapped.
 * @param onChords a card of chord lessons ("Acordes menores"…) was tapped.
 * @param onPlayAlong the "Músicas infantis" card (play-along lessons) was tapped.
 * @param onSong "Tocar" on the daily challenge: opens that song of the path (its track id).
 * @param onTuner the "Afinando o violão" card was tapped.
 * @param onAccountDeleted after the TEMPORARY "Excluir conta": back to the start of sign-up.
 * @param onDeleteFailed the account could not be deleted (no internet?).
 * @param onLockedModule a card of a module still closed was tapped.
 */
@Composable
fun HomeRoute(
    onMenuItem: (HomeMenuItem) -> Unit,
    onSignedOut: () -> Unit,
    onLesson: (LessonId) -> Unit,
    onChords: (ChordFamily) -> Unit,
    onPlayAlong: () -> Unit,
    onSong: (String) -> Unit = { onPlayAlong() },
    onTuner: () -> Unit,
    onAccountDeleted: () -> Unit = {},
    onDeleteFailed: () -> Unit = {},
    onLockedModule: () -> Unit = {},
    vm: HomeViewModel = viewModel(factory = HomeViewModel.Factory),
) {
    val state by vm.state.collectAsState()
    // The Home turns with the phone (decided on 2026-12-05): upright or lying down (Figma 824:2591).
    FollowOrientation(ScreenOrientation.FOLLOW_PHONE)
    // Coming back from "Partes do violão" brings the Home back on screen: read the stars again.
    LaunchedEffect(Unit) { vm.refreshParts() }
    LaunchedEffect(state.signedOut) {
        if (state.signedOut) {
            vm.onSignedOutHandled()
            onSignedOut()
        }
    }
    LaunchedEffect(state.accountDeleted) {
        if (state.accountDeleted) {
            vm.onAccountDeletedHandled()
            onAccountDeleted()
        }
    }
    LaunchedEffect(state.deleteFailed) {
        if (state.deleteFailed) {
            vm.onDeleteFailedHandled()
            onDeleteFailed()
        }
    }
    PlatformBackHandler(enabled = state.menuOpen) { vm.closeMenu() }
    if (state.confirmingDelete) {
        DeleteAccountDialog(onConfirm = vm::confirmDelete, onDismiss = vm::cancelDelete)
    }
    HomeScreen(
        state = state,
        onMenuClick = vm::toggleMenu,
        onMenuDismiss = vm::closeMenu,
        onMenuItem = { item ->
            vm.closeMenu()
            onMenuItem(item)
        },
        onSignOut = vm::signOut,
        onDeleteAccount = vm::askDelete,
        onLesson = { vm.closeMenu(); onLesson(it) },
        onChords = { vm.closeMenu(); onChords(it) },
        onPlayAlong = { vm.closeMenu(); onPlayAlong() },
        onSong = { vm.closeMenu(); onSong(it) },
        onTuner = { vm.closeMenu(); onTuner() },
        onLockedModule = { vm.closeMenu(); onLockedModule() },
    )
}
