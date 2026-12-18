package app.bardo.ui.practice

import app.bardo.tutoring.rhythm.ChordTrack
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.layout.widthIn
import app.bardo.ui.platform.PlatformBackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import app.bardo.tutoring.lesson.ChordLesson
import app.bardo.tutoring.lesson.ChordLessonCatalog
import app.bardo.tutoring.lesson.GuidedLessonStage
import androidx.compose.runtime.CompositionLocalProvider
import app.bardo.tutoring.practice.ChordPracticeState
import app.bardo.ui.components.LockToLandscape

/**
 * A guided chord lesson (CLAUDE.md, section 11, "Aula 3 guiada"; lesson 3 is the Mi menor one, and
 * since 2026-12-15 every chord of [ChordLessonCatalog] has one): seven short stages, in the order of
 * [GuidedLessonStage], with the progress and "Etapa anterior" / "Próxima etapa" on top
 * ([GuidedLessonBar]):
 *
 * 1. what the lesson teaches; 2. the chord's video (or the chord on the neck) and "Agora vamos para a prática?";
 * 3. the slow demonstration of the fingers; 4. the tuning check (once per entry into the lesson) and
 * the chord string by string with the microphone, the only evaluated stage; 5. the result;
 * 6. the chord in time, scrolling sideways ([TimedStrumRoute]), evaluated too; 7. what was learned.
 *
 * The order is decided by the Tutoring ([GuidedLessonStage.next], [GuidedLessonStage.previous]);
 * this only shows the stage. The microphone is open only in stages 4 and 6. Shown in landscape.
 *
 * @param onExit the back arrows, "Voltar à trilha" and "Continuar na trilha": back to the home screen.
 */
@Composable
fun GuidedChordLessonRoute(
    lesson: ChordLesson = ChordLessonCatalog.E_MINOR,
    onExit: () -> Unit = {},
    onNextLesson: ((ChordLesson) -> Unit)? = null,
    practiceVm: ChordPracticeViewModel = viewModel(key = "practice-${lesson.chord.id}", factory = ChordPracticeViewModel.factory(lesson.chord)),
    timedVm: TimedStrumViewModel = viewModel(key = "timed-${lesson.chord.id}", factory = TimedStrumViewModel.factory(lesson.chord)),
) {
    CompositionLocalProvider(LocalChordLesson provides lesson) {
        GuidedChordLesson(onExit, practiceVm, timedVm, onNextLesson)
    }
}

@Composable
private fun GuidedChordLesson(onExit: () -> Unit, practiceVm: ChordPracticeViewModel, timedVm: TimedStrumViewModel, onNextLesson: ((ChordLesson) -> Unit)?) {
    LockToLandscape() // the lesson screens open lying down (decided on 2026-12-03)
    var stage by rememberSaveable { mutableStateOf(GuidedLessonStage.OBJECTIVE) }
    var askingToPractice by rememberSaveable { mutableStateOf(false) }
    var tuned by rememberSaveable { mutableStateOf(false) }
    val practice by practiceVm.state.collectAsState()
    val timed by timedVm.state.collectAsState()
    val stringReward by practiceVm.reward.collectAsState()
    val hasResult = practice.summary != null
    // The result stays on screen while it leaves, even after "Tentar de novo" cleared it.
    val lastSummary = remember { mutableStateOf<ChordPracticeState.Summary?>(null) }
    // The demonstration shows the chord clean, without the marks of an attempt.
    val cleanStrings = remember(practice.strings) { practice.strings.map { it.copy(feedback = null, repeated = false, skipped = false) } }

    fun goTo(target: GuidedLessonStage) {
        // Coming back to the guided practice after an attempt starts a new attempt.
        if (target == GuidedLessonStage.GUIDED_PRACTICE && practice.summary != null) practiceVm.restart()
        askingToPractice = false
        stage = target
    }

    LaunchedEffect(practice.summary) {
        val summary = practice.summary ?: return@LaunchedEffect
        lastSummary.value = summary
        if (stage == GuidedLessonStage.GUIDED_PRACTICE) stage = GuidedLessonStage.RESULT
    }
    val previous = GuidedLessonStage.previous(stage, hasResult)
    val next = GuidedLessonStage.next(stage, hasResult)
    PlatformBackHandler(enabled = askingToPractice || previous != null) {
        if (askingToPractice) askingToPractice = false else previous?.let(::goTo)
    }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.tertiary).safeDrawingPadding()) {
        GuidedLessonBar(
            stage = stage,
            onPrevious = previous?.let { { goTo(it) } },
            onNext = next?.let { { goTo(it) } },
            // The same width as the Tocar junto lane, so the bar and the lesson line up on a computer (2026-12-18).
            modifier = Modifier.fillMaxWidth().wrapContentWidth(Alignment.CenterHorizontally).widthIn(max = MAX_CONTENT_WIDTH).padding(top = 4.dp),
        )
        // On a computer or tablet the lesson keeps a readable width, centred, as wide as the bar on top (2026-12-18).
        Box(Modifier.weight(1f).fillMaxWidth().wrapContentWidth(Alignment.CenterHorizontally).widthIn(max = MAX_CONTENT_WIDTH)) {
            AnimatedContent(
                targetState = stage,
                transitionSpec = {
                    val forward = targetState > initialState
                    (fadeIn() + slideInHorizontally { if (forward) it / 3 else -it / 3 }) togetherWith fadeOut()
                },
                label = "guided chord lesson",
            ) { current ->
                when (current) {
                    GuidedLessonStage.OBJECTIVE -> LessonObjectiveScreen(onStart = { goTo(GuidedLessonStage.DEMONSTRATION) }, onExit = onExit)
                    GuidedLessonStage.DEMONSTRATION -> Lesson3IntroScreen(
                        askingToPractice = askingToPractice,
                        onGoToPractice = { askingToPractice = true },
                        onStay = { askingToPractice = false },
                        onContinue = { goTo(GuidedLessonStage.FINGER_PLACEMENT) },
                        onExit = onExit,
                    )
                    GuidedLessonStage.FINGER_PLACEMENT ->
                        FingerPlacementScreen(cleanStrings, onDone = { goTo(GuidedLessonStage.GUIDED_PRACTICE) }, onExit = onExit)
                    GuidedLessonStage.GUIDED_PRACTICE ->
                        if (!tuned) {
                            TuningCheckRoute(onPassed = { tuned = true })
                        } else {
                            ChordPracticeRoute(
                                onExit = onExit,
                                onWatchVideo = { goTo(GuidedLessonStage.DEMONSTRATION) },
                                onNeedHelp = { goTo(GuidedLessonStage.FINGER_PLACEMENT) },
                                showSummary = false,
                                vm = practiceVm,
                            )
                        }
                    GuidedLessonStage.RESULT -> lastSummary.value?.let { summary ->
                        LessonCompleteScreen(
                            summary = summary,
                            chordSymbol = practice.chordSymbol,
                            onPlayAgain = { goTo(GuidedLessonStage.GUIDED_PRACTICE) },
                            onBackToTrail = onExit,
                            onContinue = { goTo(GuidedLessonStage.PLAY_ALONG) },
                            reward = stringReward,
                        )
                    }
                    GuidedLessonStage.PLAY_ALONG -> TimedStrumRoute(onDone = { goTo(GuidedLessonStage.SUMMARY) }, onExit = onExit, vm = timedVm, track = ChordTrack.single(LocalChordLesson.current.chord))
                    GuidedLessonStage.SUMMARY -> LessonSummaryScreen(
                        chordSymbol = practice.chordSymbol,
                        // The band after the latest attempt: the pass in time comes after the string by string one.
                        level = timed.summary?.level ?: lastSummary.value?.level,
                        onRepeatLesson = {
                            if (practice.summary != null) practiceVm.restart()
                            lastSummary.value = null
                            timedVm.reset()
                            goTo(GuidedLessonStage.OBJECTIVE)
                        },
                        onContinue = onExit,
                        onExit = onExit,
                        nextLesson = onNextLesson?.let { ChordLessonCatalog.lessonAfter(LocalChordLesson.current.chord.id) },
                        onNextLesson = { onNextLesson?.invoke(it) },
                    )
                }
            }
        }
    }
}
