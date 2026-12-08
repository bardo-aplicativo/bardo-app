package app.bardo.ui.tuner

import app.bardo.ui.platform.rememberMicrophoneAccess

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel

/**
 * The tuner as one destination. Asks for the microphone as soon as it opens; the microphone is on
 * only while the screen is visible.
 */
@Composable
fun TunerRoute(
    onBack: () -> Unit,
    onHowTo: () -> Unit,
    onPractice: () -> Unit,
    vm: TunerViewModel = viewModel(factory = TunerViewModel.Factory),
) {
    val mic = rememberMicrophoneAccess(askAtOnce = true)
    val hasMic = mic.granted
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, hasMic) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> if (hasMic) vm.start()
                Lifecycle.Event.ON_PAUSE -> vm.pause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        if (hasMic && lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) vm.start()
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            vm.pause()
        }
    }

    val state by vm.state.collectAsState()
    TunerScreen(
        state = state,
        hasMic = hasMic,
        micDenied = mic.denied,
        onBack = onBack,
        onSelect = vm::select,
        onAllowMic = { mic.ask() },
        onHowTo = onHowTo,
        onPractice = onPractice,
    )
}
