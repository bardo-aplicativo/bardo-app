package app.bardo.ui.guided

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import app.bardo.tutoring.guided.GuidedPhraseState.Mode
import app.bardo.ui.components.FollowOrientation
import app.bardo.ui.components.ScreenOrientation
import app.bardo.ui.platform.rememberMicrophoneAccess

/**
 * "Guitarra guiada" as one destination (CLAUDE.md, section 18). The microphone permission is asked only
 * when the student taps "Começar a praticar"; refused, "Ouvir" still works. When the screen goes to the
 * background or is left, the recording pauses and the microphone closes.
 */
@Composable
fun GuidedPhraseRoute(
    onBack: () -> Unit,
    vm: GuidedPhraseViewModel = viewModel(factory = GuidedPhraseViewModel.Factory),
) {
    FollowOrientation(ScreenOrientation.FOLLOW_PHONE)
    val mic = rememberMicrophoneAccess(askAtOnce = false)
    var startWhenAllowed by remember { mutableStateOf(false) }
    LaunchedEffect(mic.granted, startWhenAllowed) {
        if (mic.granted && startWhenAllowed) {
            startWhenAllowed = false
            vm.startPractice()
        }
    }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event -> if (event == Lifecycle.Event.ON_PAUSE) vm.onHidden() }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            vm.onHidden()
        }
    }
    val state by vm.state.collectAsState()
    GuidedPhraseScreen(
        phrase = vm.phrase,
        state = state,
        hasMic = mic.granted,
        micDenied = mic.denied,
        onBack = onBack,
        onMode = { mode ->
            if (mode == Mode.LISTEN) startWhenAllowed = false
            vm.setMode(mode)
        },
        onTogglePlay = vm::togglePlay,
        onRestart = vm::restart,
        onPrevious = vm::previous,
        onNext = vm::next,
        onToggleRepeat = vm::toggleRepeat,
        onSpeed = vm::setSpeed,
        onStartPractice = {
            if (mic.granted) {
                vm.startPractice()
            } else {
                startWhenAllowed = true
                mic.ask()
            }
        },
        onStopPractice = vm::stopPractice,
    )
}
