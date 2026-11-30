package app.bardo.ui.personalization

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.viewmodel.compose.viewModel

/**
 * "Personalizando o Bardo" as one destination of the app. The phone's Back button goes back one
 * question, like the arrow; on the first screen it works as usual.
 */
@Composable
fun PersonalizationRoute(
    onFinished: () -> Unit,
    vm: PersonalizationViewModel = viewModel(factory = PersonalizationViewModel.Factory),
) {
    val state by vm.state.collectAsState()
    LaunchedEffect(state.finished) {
        if (state.finished) onFinished()
    }
    BackHandler(enabled = state.step != PersonalizationStep.INTRO) { vm.back() }
    PersonalizationScreen(
        state = state,
        onStart = vm::start,
        onExperience = vm::chooseExperience,
        onLevel = vm::chooseLevel,
        onGoal = vm::chooseGoal,
        onDailyTime = vm::chooseDailyTime,
        onWeeklyDays = vm::chooseWeeklyDays,
        onReminder = vm::chooseReminder,
        onBack = { vm.back() },
    )
}
