package app.bardo.ui.personalization

import app.bardo.ui.platform.rememberPracticeCalendar
import org.jetbrains.compose.resources.stringResource
import app.bardo.ui.resources.*

import app.bardo.ui.platform.PlatformBackHandler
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
    val openCalendar = rememberPracticeCalendar()
    val title = stringResource(Res.string.reminder_event_title)
    val description = stringResource(Res.string.reminder_event_description)
    LaunchedEffect(state.finished) {
        if (!state.finished) return@LaunchedEffect
        // "Sim" on the reminder: the calendar opens with the practice filled in; the student saves it there.
        state.reminder?.let { openCalendar(it, title, description) }
        onFinished()
    }
    PlatformBackHandler(enabled = state.step != PersonalizationStep.INTRO) { vm.back() }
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
