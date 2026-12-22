package app.bardo.ui.parts

import org.jetbrains.compose.resources.StringResource

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import app.bardo.ui.resources.*
import app.bardo.tutoring.lesson.ExerciseState
import androidx.compose.ui.text.font.FontWeight
import app.bardo.tutoring.lesson.PartsExerciseAnswer
import androidx.compose.ui.input.key.Key
import app.bardo.ui.components.keyShortcuts
import app.bardo.ui.components.optionIndex
import app.bardo.ui.platform.hasKeyboard
import app.bardo.tutoring.lesson.PartsTutorial
import app.bardo.ui.components.BardoPrimaryButton
import app.bardo.ui.theme.ExerciseColors

/** The Figma drawing of the lute (843:933): 321 x 292. The marks below are in the same units. */
private const val LUTE_WIDTH = 321f
private const val LUTE_HEIGHT = 292f
private const val QUESTION_X = 247f
private const val QUESTION_Y = 44f
private const val QUESTION_SIZE = 40f
private const val BOX_X = 195f
private const val BOX_Y = 153f
private const val BOX_SIZE = 84f
private const val LINE_X = 269f
private const val LINE_TOP = 74f
private const val LINE_LENGTH = 95f

/**
 * The exercise of "O corpo do violão" (Figma 843:868 to 843:1444 upright, 851:281 to 857:512 lying
 * down): the lute with the piece marked, the question and four answers. The tapped answer turns
 * green or orange, then a card comes up from the bottom: "Isso mesmo!" or "Boa tentativa!".
 */
@Composable
fun PartsExerciseScreen(
    tutorial: PartsTutorial,
    state: ExerciseState,
    onBack: () -> Unit,
    onChoose: (PartsExerciseAnswer) -> Unit,
    onContinue: () -> Unit,
    onRetry: () -> Unit,
    onReview: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // Keys (2026-12-18, WCAG 2.1.1): 1 to 4 answer, Enter goes on from the feedback card.
    val keys = Modifier.keyShortcuts(focusKey = state.phase) { key ->
        val answer = key.optionIndex()?.let { PartsExerciseAnswer.entries.getOrNull(it) }
        when {
            answer != null && state.phase == ExerciseState.Phase.ASKING -> { onChoose(answer); true }
            (key == Key.Enter || key == Key.NumPadEnter) && state.phase == ExerciseState.Phase.FEEDBACK -> {
                if (state.chosen?.correct == true) onContinue() else onRetry()
                true
            }
            else -> false
        }
    }
    Box(modifier.fillMaxSize().then(keys).background(MaterialTheme.colorScheme.tertiary)) {
        BoxWithConstraints(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
            val subtitle = stringResource(tutorial.titleRes())
            val answered = state.phase != ExerciseState.Phase.ASKING
            if (maxWidth > maxHeight) {
                Column(Modifier.fillMaxSize().padding(vertical = 12.dp)) {
                    PartsHeader(subtitle = subtitle, onBack = onBack, modifier = Modifier.padding(horizontal = 8.dp))
                    Row(
                        Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(24.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) { LutePicture(answered) }
                        Column(
                            Modifier.weight(1.2f).verticalScroll(rememberScrollState()),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            Question()
                            AnswerGrid(state, onChoose)
                        }
                    }
                }
            } else {
                Column(
                    Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(vertical = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    PartsHeader(subtitle = subtitle, onBack = onBack, modifier = Modifier.padding(horizontal = 8.dp))
                    Box(Modifier.padding(horizontal = 40.dp).widthIn(max = 360.dp)) { LutePicture(answered) }
                    Question()
                    Column(
                        Modifier.padding(horizontal = 14.dp).widthIn(max = 380.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        PartsExerciseAnswer.entries.forEach { AnswerButton(it, state, onChoose, Modifier.fillMaxWidth()) }
                    }
                }
            }
        }
        FeedbackSheet(state, onContinue, onRetry, onReview)
    }
}

private fun PartsExerciseAnswer.label(): StringResource = when (this) {
    PartsExerciseAnswer.ROSETTE -> Res.string.parts_answer_rosette
    PartsExerciseAnswer.BRIDGE -> Res.string.parts_answer_bridge
    PartsExerciseAnswer.BACK -> Res.string.parts_answer_back
    PartsExerciseAnswer.SOUND_HOLE -> Res.string.parts_answer_sound_hole
}

/** The lute with the yellow "?" and the box around the piece; the line joins them after an answer. */
@Composable
private fun LutePicture(answered: Boolean) {
    val yellow = MaterialTheme.colorScheme.secondary
    val description = stringResource(Res.string.parts_exercise_picture)
    BoxWithConstraints(
        Modifier
            .fillMaxWidth()
            .aspectRatio(LUTE_WIDTH / LUTE_HEIGHT)
            .semantics { contentDescription = description },
    ) {
        val scale = maxWidth / LUTE_WIDTH
        Image(painterResource(Res.drawable.img_exercise_lute), contentDescription = null, modifier = Modifier.fillMaxSize())
        if (answered) {
            Canvas(Modifier.fillMaxSize()) {
                val s = size.width / LUTE_WIDTH
                drawLine(
                    color = yellow,
                    start = Offset(LINE_X * s, LINE_TOP * s),
                    end = Offset(LINE_X * s, (LINE_TOP + LINE_LENGTH) * s),
                    strokeWidth = 3.dp.toPx(),
                )
            }
        }
        Box(
            Modifier
                .offset(x = scale * BOX_X, y = scale * BOX_Y)
                .size(scale * BOX_SIZE)
                .border(3.dp, yellow, RoundedCornerShape(5.dp)),
        )
        Box(
            Modifier
                .offset(x = scale * QUESTION_X, y = scale * QUESTION_Y)
                .size(scale * QUESTION_SIZE)
                .background(yellow, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Text("?", style = MaterialTheme.typography.headlineLarge, color = MaterialTheme.colorScheme.onSecondary)
        }
    }
}

@Composable
private fun Question() {
    val yellow = MaterialTheme.colorScheme.secondary
    val start = stringResource(Res.string.parts_exercise_question_start)
    val highlight = stringResource(Res.string.parts_exercise_question_highlight)
    val text = remember(start, highlight, yellow) {
        buildAnnotatedString {
            append(start)
            withStyle(SpanStyle(color = yellow)) { append(highlight) }
        }
    }
    Text(
        text = text,
        style = MaterialTheme.typography.headlineSmall,
        color = MaterialTheme.colorScheme.onTertiary,
        textAlign = TextAlign.Center,
        modifier = Modifier.padding(horizontal = 12.dp),
    )
}

/** Lying down: the four answers two by two. */
@Composable
private fun AnswerGrid(state: ExerciseState, onChoose: (PartsExerciseAnswer) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        PartsExerciseAnswer.entries.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                row.forEach { AnswerButton(it, state, onChoose, Modifier.weight(1f)) }
            }
        }
    }
}

/** Figma "Botão Formulário": dark teal; green or orange once tapped. */
@Composable
private fun AnswerButton(answer: PartsExerciseAnswer, state: ExerciseState, onChoose: (PartsExerciseAnswer) -> Unit, modifier: Modifier) {
    val chosen = state.chosen == answer && state.phase != ExerciseState.Phase.ASKING
    val colors = MaterialTheme.colorScheme
    val container = when {
        !chosen -> colors.tertiaryContainer
        answer.correct -> ExerciseColors.right
        else -> ExerciseColors.wrong
    }
    val content = when {
        !chosen -> colors.onTertiaryContainer
        answer.correct -> ExerciseColors.onRight
        else -> ExerciseColors.onWrong
    }
    Button(
        onClick = { onChoose(answer) },
        modifier = modifier.height(56.dp).semantics { selected = chosen },
        shape = RoundedCornerShape(32.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = container,
            contentColor = content,
            disabledContainerColor = container,
            disabledContentColor = content,
        ),
    ) {
        // With a keyboard, the key that gives this answer, before it.
        if (hasKeyboard()) {
            Text("${answer.ordinal + 1}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, modifier = Modifier.padding(end = 8.dp))
        }
        Text(stringResource(answer.label()), style = MaterialTheme.typography.labelMedium)
    }
}

/** The white card from the bottom: "Isso mesmo!" (843:1047) or "Boa tentativa!" (843:1345). */
@Composable
private fun FeedbackSheet(state: ExerciseState, onContinue: () -> Unit, onRetry: () -> Unit, onReview: () -> Unit) {
    val visible = state.phase == ExerciseState.Phase.FEEDBACK
    AnimatedVisibility(visible = visible, enter = fadeIn(tween(200)), exit = fadeOut(tween(150))) {
        Box(
            Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.32f))
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = {}),
        )
    }
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
        AnimatedVisibility(
            visible = visible,
            enter = slideInVertically(tween(300)) { it },
            exit = slideOutVertically(tween(200)) { it },
        ) {
            val right = state.isRight
            val teal = MaterialTheme.colorScheme.tertiary
            Column(
                Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth()
                    .background(Color.White, RoundedCornerShape(topStart = 48.dp, topEnd = 48.dp))
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(start = 32.dp, end = 32.dp, top = 28.dp, bottom = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (right) {
                    Image(
                        painterResource(Res.drawable.img_pombo_correct),
                        contentDescription = null,
                        modifier = Modifier.size(width = 94.dp, height = 117.25.dp),
                    )
                } else {
                    Box(Modifier.size(94.dp).background(MaterialTheme.colorScheme.tertiaryContainer, CircleShape), contentAlignment = Alignment.Center) {
                        Image(
                            painterResource(Res.drawable.img_head_eyes_open),
                            contentDescription = null,
                            modifier = Modifier.size(width = 62.dp, height = 77.dp),
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    text = stringResource(if (right) Res.string.parts_right_title else Res.string.parts_wrong_title),
                    style = MaterialTheme.typography.headlineLarge,
                    color = teal,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = stringResource(if (right) Res.string.parts_right_body else Res.string.parts_wrong_body),
                    style = MaterialTheme.typography.bodyLarge,
                    color = teal,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(20.dp))
                BardoPrimaryButton(
                    text = stringResource(if (right) Res.string.parts_continue else Res.string.parts_try_again),
                    onClick = if (right) onContinue else onRetry,
                    modifier = Modifier.widthIn(max = 340.dp),
                )
                if (!right) {
                    Text(
                        text = buildAnnotatedString {
                            withStyle(SpanStyle(textDecoration = TextDecoration.Underline)) {
                                append(stringResource(Res.string.parts_review_content))
                            }
                        },
                        style = MaterialTheme.typography.bodyLarge,
                        color = teal,
                        modifier = Modifier.padding(top = 8.dp).clickable(role = Role.Button, onClick = onReview).padding(8.dp),
                    )
                }
            }
        }
    }
}
