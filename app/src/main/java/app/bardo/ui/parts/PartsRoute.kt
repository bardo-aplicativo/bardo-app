package app.bardo.ui.parts

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalResources
import androidx.lifecycle.viewmodel.compose.viewModel
import app.bardo.R
import app.bardo.ui.components.FollowOrientation
import app.bardo.ui.components.ScreenOrientation

/**
 * "Partes do violão" as one destination of the app (decided on 2026-12-04): the cards, the videos,
 * "Sua vez!", the exercise and "Lição Concluída!". The videos lie down; the other screens turn with
 * the phone. The phone's Back button goes to the screen before, and from the cards back to the Home.
 *
 * @param onLeave back to the Home.
 * @param onMessage a short message at the bottom of the screen.
 */
@Composable
fun PartsRoute(
    onLeave: () -> Unit,
    onMessage: (String) -> Unit,
    vm: PartsViewModel = viewModel(factory = PartsViewModel.Factory),
) {
    val state by vm.state.collectAsState()
    val resources = LocalResources.current
    val page = state.page

    FollowOrientation(if (page is PartsPage.Video) ScreenOrientation.LANDSCAPE else ScreenOrientation.FOLLOW_PHONE)
    BackHandler { if (!vm.back()) onLeave() }
    LaunchedEffect(state.message) {
        val message = state.message ?: return@LaunchedEffect
        vm.onMessageHandled()
        onMessage(
            resources.getString(
                when (message) {
                    PartsMessage.LOCKED -> R.string.parts_tutorial_locked
                    PartsMessage.NO_EXERCISES -> R.string.parts_no_exercises
                },
            ),
        )
    }

    when (page) {
        PartsPage.Module -> PartsModuleScreen(
            progress = state.progress,
            onBack = onLeave,
            onWatch = vm::watch,
            onExercises = vm::exercises,
        )
        is PartsPage.Video -> PartsVideoScreen(
            tutorial = page.tutorial,
            onEnded = { vm.videoEnded(page.tutorial) },
            onWatchedOutside = { vm.videoEnded(page.tutorial) },
        )
        is PartsPage.YourTurn -> YourTurnScreen(
            onReady = { vm.ready(page.tutorial) },
            onReview = { vm.watchAgain(page.tutorial) },
        )
        is PartsPage.Exercise -> PartsExerciseScreen(
            tutorial = page.tutorial,
            state = page.state,
            onBack = { if (!vm.back()) onLeave() },
            onChoose = vm::choose,
            onContinue = { vm.continueAfterRight(page.tutorial) },
            onRetry = vm::retry,
            onReview = { vm.watchAgain(page.tutorial) },
        )
        is PartsPage.Done -> LessonDoneScreen(
            percent = state.progress.percent,
            onBackToStart = vm::toModule,
            onNext = page.tutorial.next?.let { { vm.nextLesson(page.tutorial) } },
        )
    }
}
