package app.bardo.ui.lesson

import app.bardo.ui.platform.PlatformBackHandler
import app.bardo.ui.components.rememberButtonFocus
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import app.bardo.ui.resources.*
import app.bardo.tutoring.lesson.LessonId
import app.bardo.tutoring.lesson.LessonVideo
import app.bardo.ui.components.AdaptivePanes
import app.bardo.ui.components.LockToLandscape
import app.bardo.ui.components.YouTubeVideoPlayer

/**
 * Lessons 1 and 2 (CLAUDE.md, section 11): screens with a picture and a short text, "Voltar" and
 * "Próximo", and "Concluir aula" on the last one. PROVISIONAL look with theme tokens only, until the
 * lesson screens arrive from Figma. The phone's Back goes to the previous screen, then leaves.
 * The lesson opens in landscape: picture on the left, text and buttons on the right.
 * A step with a YouTube video (LessonVideo) has "Ver o vídeo": the video plays in the picture's place.
 *
 * @param onFinished after "Concluir aula" was saved.
 * @param lockLandscape false only in screen tests, where turning the phone would rebuild the test screen.
 */
@Composable
fun LessonRoute(
    lesson: LessonId,
    onFinished: (LessonId) -> Unit,
    lockLandscape: Boolean = true,
    vm: LessonViewModel = viewModel(key = "lesson-${lesson.number}", factory = LessonViewModel.factory(lesson)),
) {
    if (lockLandscape) LockToLandscape() // the lesson screens open lying down (decided on 2026-12-03)
    val state by vm.state.collectAsState()
    LaunchedEffect(state.completed) { if (state.completed) onFinished(state.lesson) }
    PlatformBackHandler(enabled = !state.isFirst) { vm.back() }
    LessonScreen(state = state, onBack = { vm.back() }, onNext = vm::next, onComplete = vm::completeLesson)
}

/** Shows one step of the lesson. Decides nothing. */
@Composable
fun LessonScreen(state: LessonUiState, onBack: () -> Unit, onNext: () -> Unit, onComplete: () -> Unit) {
    val content = state.step.content
    Surface(Modifier.fillMaxSize()) {
        AdaptivePanes(
            modifier = Modifier.fillMaxSize().safeDrawingPadding().padding(20.dp),
            start = {
                Row(Modifier.fillMaxWidth()) {
                    Text(
                        stringResource(Res.string.lesson_label, state.lesson.number),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        stringResource(Res.string.lesson_step_count, state.index + 1, state.steps.size),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(stringResource(content.title), style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.tertiary)
                // The video of this step, if it has one (LessonVideo): it takes the picture's place while open.
                val video = LessonVideo.forStep(state.step)
                var videoVisible by rememberSaveable(state.step) { mutableStateOf(false) }
                if (video != null && videoVisible) {
                    YouTubeVideoPlayer(videoId = video.youtubeId, title = stringResource(video.title))
                } else {
                    Image(
                        painter = painterResource(content.picture),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxWidth().height(220.dp).align(Alignment.CenterHorizontally),
                    )
                }
                if (video != null) {
                    val ringFocus1 = rememberButtonFocus(MaterialTheme.colorScheme.secondary)
                    OutlinedButton(onClick = { videoVisible = !videoVisible }, interactionSource = ringFocus1.source, modifier = ringFocus1.modifier.then(Modifier.widthIn(max = MAX_BUTTON_WIDTH).fillMaxWidth())) {
                        Text(stringResource(if (videoVisible) Res.string.lesson_video_hide else Res.string.lesson_video_show))
                    }
                }
            },
            end = {
                Text(stringResource(content.body), style = MaterialTheme.typography.bodyLarge)
                Spacer(Modifier.height(8.dp))
                if (state.isLast) {
                    val ringFocus2 = rememberButtonFocus(MaterialTheme.colorScheme.secondary)
                    Button(onClick = onComplete, enabled = !state.completing, interactionSource = ringFocus2.source, modifier = ringFocus2.modifier.then(Modifier.widthIn(max = MAX_BUTTON_WIDTH).fillMaxWidth())) {
                        Text(stringResource(Res.string.lesson_complete))
                    }
                } else {
                    val ringFocus3 = rememberButtonFocus(MaterialTheme.colorScheme.secondary)
                    Button(onClick = onNext, interactionSource = ringFocus3.source, modifier = ringFocus3.modifier.then(Modifier.widthIn(max = MAX_BUTTON_WIDTH).fillMaxWidth())) { Text(stringResource(Res.string.lesson_next)) }
                }
                if (!state.isFirst) {
                    val ringFocus4 = rememberButtonFocus(MaterialTheme.colorScheme.secondary)
                    OutlinedButton(onClick = onBack, interactionSource = ringFocus4.source, modifier = ringFocus4.modifier.then(Modifier.widthIn(max = MAX_BUTTON_WIDTH).fillMaxWidth())) { Text(stringResource(Res.string.lesson_back)) }
                }
            },
        )
    }
}

/** The buttons stop growing at 420 dp, like the guided lesson's, on a tablet or computer (2026-12-22). */
private val MAX_BUTTON_WIDTH = 420.dp
