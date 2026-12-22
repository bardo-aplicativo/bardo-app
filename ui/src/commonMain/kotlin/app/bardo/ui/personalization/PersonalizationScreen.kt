package app.bardo.ui.personalization

import org.jetbrains.compose.resources.StringResource

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.bardo.ui.resources.*
import app.bardo.tutoring.personalization.DailyPracticeTime
import app.bardo.tutoring.personalization.GuitarExperience
import app.bardo.tutoring.personalization.LearningGoal
import app.bardo.tutoring.personalization.SelfReportedLevel
import app.bardo.tutoring.personalization.WeeklyPracticeDays
import app.bardo.ui.auth.MascotHead
import app.bardo.ui.components.BackArrowButton
import app.bardo.ui.components.BardoOptionButton
import app.bardo.ui.components.BardoPrimaryButton
import app.bardo.ui.components.BardoSecondaryButton

/**
 * "Personalizando o Bardo" (Figma page "Tela personalizando o Bardo - Vertical"): the intro, five
 * questions and the reminder. Tapping an answer goes to the next screen; the arrow goes back one.
 */
@Composable
fun PersonalizationScreen(
    state: PersonalizationUiState,
    onStart: () -> Unit,
    onExperience: (GuitarExperience) -> Unit,
    onLevel: (SelfReportedLevel) -> Unit,
    onGoal: (LearningGoal) -> Unit,
    onDailyTime: (DailyPracticeTime) -> Unit,
    onWeeklyDays: (WeeklyPracticeDays) -> Unit,
    onReminder: (Boolean) -> Unit,
    onBack: () -> Unit,
) {
    AnimatedContent(
        targetState = state.step,
        transitionSpec = { fadeIn() togetherWith fadeOut() },
        label = "personalization step",
    ) { step ->
        when (step) {
            PersonalizationStep.INTRO -> PersonalizationIntro(onStart)
            PersonalizationStep.EXPERIENCE -> QuestionPage(
                title = Res.string.personalization_experience_title,
                options = GuitarExperience.entries,
                label = { it.label },
                onSelect = onExperience,
                onBack = onBack,
            )
            PersonalizationStep.LEVEL -> QuestionPage(
                title = Res.string.personalization_level_title,
                options = SelfReportedLevel.entries,
                label = { it.label },
                onSelect = onLevel,
                onBack = onBack,
            )
            PersonalizationStep.GOAL -> QuestionPage(
                title = Res.string.personalization_goal_title,
                options = LearningGoal.entries,
                label = { it.label },
                onSelect = onGoal,
                onBack = onBack,
            )
            PersonalizationStep.DAILY_TIME -> QuestionPage(
                title = Res.string.personalization_daily_title,
                options = DailyPracticeTime.entries,
                label = { it.label },
                onSelect = onDailyTime,
                onBack = onBack,
            )
            PersonalizationStep.WEEKLY_DAYS -> QuestionPage(
                title = Res.string.personalization_weekly_title,
                options = WeeklyPracticeDays.entries,
                label = { it.label },
                onSelect = onWeeklyDays,
                onBack = onBack,
            )
            PersonalizationStep.REMINDER -> ReminderPage(onReminder = onReminder, onBack = onBack)
        }
    }
}

/**
 * Figma "Questionário 1". Weights follow the frame (917 dp tall): pigeon from 113 to 433, title from
 * 541, button 99 dp below the title, 144 dp left at the bottom.
 */
@Composable
private fun PersonalizationIntro(onStart: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.weight(113f))
        BlinkingMascotHead(Modifier.weight(320f))
        Spacer(Modifier.weight(108f))
        Text(
            text = stringResource(Res.string.personalization_intro_title),
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.tertiary,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = 315.dp),
        )
        Spacer(Modifier.weight(99f))
        BardoPrimaryButton(
            text = stringResource(Res.string.personalization_intro_start),
            onClick = onStart,
            modifier = Modifier.widthIn(max = 315.dp),
        )
        Spacer(Modifier.weight(144f))
    }
}

// Figma "Group 9": the open eyes stay on, fade out for a moment and come back, every 2 seconds.
private val BlinkEasing = CubicBezierEasing(0.5f, 0f, 0.5f, 1f)

/** The pigeon blinking: open eyes (Figma 507:2084) drawn over the closed ones ([MascotHead]). */
@Composable
private fun BlinkingMascotHead(modifier: Modifier = Modifier) {
    val openEyes = rememberInfiniteTransition(label = "blink").animateFloat(
        initialValue = 1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            keyframes {
                durationMillis = 2000
                1f at 644 using BlinkEasing
                0f at 816 using BlinkEasing
                1f at 954
            },
        ),
        label = "open eyes",
    )
    Box(modifier.aspectRatio(298f / 369f, matchHeightConstraintsFirst = true)) {
        MascotHead(onDarkBackground = true, modifier = Modifier.fillMaxSize())
        Image(
            painter = painterResource(Res.drawable.img_head_eyes_open),
            contentDescription = null,
            modifier = Modifier.fillMaxSize().graphicsLayer { alpha = openEyes.value },
        )
    }
}

/** Figma "Questionário 2" to "6": dark teal, the question and its answers in the middle (330 dp wide). */
@Composable
private fun <T> QuestionPage(
    title: StringResource,
    options: List<T>,
    label: (T) -> StringResource,
    onSelect: (T) -> Unit,
    onBack: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.tertiary)
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 16.dp)
                .widthIn(max = 330.dp)
                .verticalScroll(rememberScrollState())
                .padding(vertical = 80.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = stringResource(title),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onTertiary,
                textAlign = TextAlign.Center,
            )
            options.forEach { option ->
                BardoOptionButton(text = stringResource(label(option)), onClick = { onSelect(option) })
            }
        }
        BackArrowButton(onClick = onBack, modifier = Modifier.padding(start = 16.dp, top = 27.dp))
    }
}

/**
 * Figma "Lembrete": dark teal top (432 of 917 dp) with the logo and the question, white bottom with
 * "Sim" and "Não". The text block sits 76 dp from the left and 35 dp from the right, as in Figma.
 */
@Composable
private fun ReminderPage(onReminder: (Boolean) -> Unit, onBack: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Column(Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .weight(432f)
                .fillMaxWidth()
                .background(colors.tertiary)
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)),
        ) {
            Column(Modifier.fillMaxSize()) {
                Spacer(Modifier.weight(202f))
                // The Figma frame is 412 dp wide: on a tablet or computer the logo and the question keep that
                // width, in the middle, instead of a line of text stretched across the window.
                Row(Modifier.align(Alignment.CenterHorizontally).widthIn(max = 412.dp).fillMaxWidth()) {
                    Spacer(Modifier.weight(76f))
                    Column(Modifier.weight(301f)) {
                        Image(
                            painter = painterResource(Res.drawable.img_logo_white),
                            contentDescription = stringResource(Res.string.logo_description),
                            modifier = Modifier.widthIn(max = 222.dp).fillMaxWidth(),
                        )
                        Spacer(Modifier.height(30.dp))
                        Text(
                            text = stringResource(Res.string.personalization_reminder_question),
                            style = MaterialTheme.typography.bodyLarge,
                            color = colors.onTertiary,
                        )
                    }
                    Spacer(Modifier.weight(35f))
                }
                Spacer(Modifier.weight(106f))
            }
            BackArrowButton(onClick = onBack, modifier = Modifier.padding(start = 23.dp, top = 21.dp))
        }
        Box(
            modifier = Modifier
                .weight(485f)
                .fillMaxWidth()
                .background(colors.background)
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal)),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp).widthIn(max = 380.dp),
                verticalArrangement = Arrangement.spacedBy(24.dp),
            ) {
                BardoPrimaryButton(text = stringResource(Res.string.personalization_reminder_yes), onClick = { onReminder(true) })
                BardoSecondaryButton(text = stringResource(Res.string.personalization_reminder_no), onClick = { onReminder(false) })
            }
        }
    }
}

private val GuitarExperience.label: StringResource
    get() = when (this) {
        GuitarExperience.OFTEN -> Res.string.personalization_experience_often
        GuitarExperience.SOMETIMES -> Res.string.personalization_experience_sometimes
        GuitarExperience.ONCE_OR_TWICE -> Res.string.personalization_experience_once_or_twice
        GuitarExperience.NEVER -> Res.string.personalization_experience_never
    }

private val SelfReportedLevel.label: StringResource
    get() = when (this) {
        SelfReportedLevel.BEGINNER -> Res.string.personalization_level_beginner
        SelfReportedLevel.BASIC -> Res.string.personalization_level_basic
        SelfReportedLevel.INTERMEDIATE -> Res.string.personalization_level_intermediate
    }

private val LearningGoal.label: StringResource
    get() = when (this) {
        LearningGoal.LEARN_FROM_SCRATCH -> Res.string.personalization_goal_from_scratch
        LearningGoal.PLAY_SONGS -> Res.string.personalization_goal_songs
        LearningGoal.PLAY_CHORDS -> Res.string.personalization_goal_chords
    }

private val DailyPracticeTime.label: StringResource
    get() = when (this) {
        DailyPracticeTime.FROM_15_TO_30_MINUTES -> Res.string.personalization_daily_15_to_30_minutes
        DailyPracticeTime.FROM_1_TO_2_HOURS -> Res.string.personalization_daily_1_to_2_hours
        DailyPracticeTime.NOT_SURE_YET -> Res.string.personalization_daily_not_sure
    }

private val WeeklyPracticeDays.label: StringResource
    get() = when (this) {
        WeeklyPracticeDays.ONE_DAY -> Res.string.personalization_weekly_one_day
        WeeklyPracticeDays.TWO_OR_THREE_DAYS -> Res.string.personalization_weekly_two_or_three_days
        WeeklyPracticeDays.FOUR_OR_FIVE_DAYS -> Res.string.personalization_weekly_four_or_five_days
        WeeklyPracticeDays.EVERY_DAY -> Res.string.personalization_weekly_every_day
    }
