package app.bardo.ui.lesson

import androidx.activity.compose.BackHandler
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import app.bardo.R
import app.bardo.tutoring.lesson.LessonId

/**
 * Lessons 1 and 2 (CLAUDE.md, section 11): screens with a picture and a short text, "Voltar" and
 * "Próximo", and "Concluir aula" on the last one. PROVISIONAL look with theme tokens only, until the
 * lesson screens arrive from Figma. The phone's Back goes to the previous screen, then leaves.
 *
 * @param onFinished after "Concluir aula" was saved.
 */
@Composable
fun LessonRoute(
    lesson: LessonId,
    onFinished: (LessonId) -> Unit,
    vm: LessonViewModel = viewModel(key = "lesson-${lesson.number}", factory = LessonViewModel.factory(lesson)),
) {
    val state by vm.state.collectAsState()
    LaunchedEffect(state.completed) { if (state.completed) onFinished(state.lesson) }
    BackHandler(enabled = !state.isFirst) { vm.back() }
    LessonScreen(state = state, onBack = { vm.back() }, onNext = vm::next, onComplete = vm::completeLesson)
}

/** Shows one step of the lesson. Decides nothing. */
@Composable
fun LessonScreen(state: LessonUiState, onBack: () -> Unit, onNext: () -> Unit, onComplete: () -> Unit) {
    val content = state.step.content
    Surface(Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(Modifier.fillMaxWidth()) {
                Text(
                    stringResource(R.string.lesson_label, state.lesson.number),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    stringResource(R.string.lesson_step_count, state.index + 1, state.steps.size),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(stringResource(content.title), style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.tertiary)
            Image(
                painter = painterResource(content.picture),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxWidth().height(220.dp).align(Alignment.CenterHorizontally),
            )
            Text(stringResource(content.body), style = MaterialTheme.typography.bodyLarge)
            Spacer(Modifier.height(8.dp))
            if (state.isLast) {
                Button(onClick = onComplete, enabled = !state.completing, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.lesson_complete))
                }
            } else {
                Button(onClick = onNext, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.lesson_next)) }
            }
            if (!state.isFirst) {
                OutlinedButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.lesson_back)) }
            }
        }
    }
}
