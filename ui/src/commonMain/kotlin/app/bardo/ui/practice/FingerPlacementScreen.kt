package app.bardo.ui.practice

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.coerceIn
import app.bardo.ui.resources.*
import app.bardo.tutoring.lesson.ChordDemo
import app.bardo.tutoring.lesson.StepPlayback
import app.bardo.tutoring.practice.PracticeStringState
import app.bardo.ui.components.AdaptivePanes
import app.bardo.ui.components.isShortWindow
import app.bardo.ui.components.isTallWindow
import app.bardo.ui.components.windowHeight
import app.bardo.ui.components.windowWidth
import app.bardo.ui.components.isBigTextPhone
import app.bardo.ui.components.isNarrowWindow
import app.bardo.ui.components.isWideWindow
import app.bardo.ui.components.BardoPrimaryButton
import app.bardo.domain.GuitarString
import app.bardo.ui.audio.GuitarSamples
import app.bardo.ui.audio.ReferenceTrack
import app.bardo.ui.audio.rememberSoundPlayer
import app.bardo.ui.playalong.ListenChordChip
import androidx.compose.runtime.LaunchedEffect

/**
 * Stage 3 of the guided lesson: the app shows, slowly, where each finger goes and then each string
 * that sounds, from the 6th to the 1st ([ChordDemo]). "Iniciar", "Pausar" and "Repetir" control it.
 * The microphone stays off: this is only to look at.
 *
 * @param strings the chord, as the practice shows it.
 * @param onDone "Já montei o acorde": on to the guided practice.
 */
@Composable
fun FingerPlacementScreen(strings: List<PracticeStringState>, onDone: () -> Unit, onExit: () -> Unit) {
    val steps = remember(strings) { ChordDemo.steps(strings) }
    val playback = rememberStepPlayback(steps.size, ChordDemo.STEP_MILLIS)
    // Since 2026-12-18 the demo sounds: each string is plucked as it shakes (no microphone in this step).
    val player = rememberSoundPlayer()
    LaunchedEffect(Unit) { GuitarSamples.load() }
    val shown = playback.value
    LaunchedEffect(shown.index, shown.playing) {
        val pluck = steps.getOrNull(shown.index) as? ChordDemo.Step.PlayString ?: return@LaunchedEffect
        if (!shown.playing) return@LaunchedEffect
        val string = strings.getOrNull(pluck.index) ?: return@LaunchedEffect
        val guitarString = GuitarString.entries.firstOrNull { it.number == string.stringNumber } ?: return@LaunchedEffect
        player.play(ReferenceTrack.note(guitarString, string.fret))
    }
    val chord = LocalChordLesson.current.chord
    FingerPlacementContent(
        strings = strings,
        playback = playback.value,
        onPlay = { playback.value = playback.value.play() },
        onPause = { playback.value = playback.value.pause() },
        onRestart = { playback.value = playback.value.restart() },
        onDone = onDone,
        onExit = onExit,
        listen = {
            val colors = MaterialTheme.colorScheme
            ListenChordChip(chord, player, label = stringResource(Res.string.guided_fingers_listen), container = colors.tertiaryContainer, ink = colors.onTertiaryContainer)
        },
    )
}

/** [FingerPlacementScreen] showing the step [playback] is on, without the clock (also for the tests). */
@Composable
fun FingerPlacementContent(
    strings: List<PracticeStringState>,
    playback: StepPlayback,
    onPlay: () -> Unit,
    onPause: () -> Unit,
    onRestart: () -> Unit,
    onDone: () -> Unit,
    onExit: () -> Unit,
    listen: (@Composable () -> Unit)? = null,
) {
    val colors = MaterialTheme.colorScheme
    val steps = remember(strings) { ChordDemo.steps(strings) }
    val index = playback.index
    val step = steps.getOrNull(index)
    val finished = playback.finished
    // A small phone standing up (under 400 dp wide and 700 dp high, 2026-12-22): a lower neck and
    // "Já montei o acorde" beside Tom, so it shows without scrolling on a 320 × 568 screen.
    // Also with big system text on any phone standing up (WCAG 1.4.4, 2026-12-22).
    val small = (isNarrowWindow() && windowHeight() < SMALL_PHONE_HEIGHT) || isBigTextPhone()
    // Also on a phone lying down (2026-12-22): beside Tom, the button shows without scrolling on a 640 × 360 screen.
    val readyBesideTom = small || isShortWindow()

    Surface(Modifier.fillMaxSize(), color = colors.tertiary, contentColor = colors.onTertiary) {
        AdaptivePanes(
            modifier = Modifier.fillMaxSize().safeDrawingPadding().padding(16.dp),
            // On a computer or tablet lying down (2026-12-22), in the middle of the window, not at the top.
            centred = isWideWindow() && !isShortWindow(),
            start = {
                LessonTitleRow(onExit)
                Text(fingerInstruction(strings), style = MaterialTheme.typography.bodyLarge)
                mutedStringsInstruction(strings)?.let { Text(it, style = MaterialTheme.typography.bodyLarge) }
                Fretboard(
                    strings = strings,
                    currentIndex = (step as? ChordDemo.Step.PlayString)?.index,
                    listening = false,
                    volume = 0f,
                    description = stringResource(Res.string.guided_fingers_neck_description, chordName(LocalChordLesson.current.chord), fingerInstruction(strings)),
                    // Lower on a phone lying down, taller on a tablet standing up, taller still when it is also wide (2026-12-18).
                    // A big phone lying down (400 dp high or more) has room for a less squashed neck (2026-12-22).
                    modifier = Modifier.fillMaxWidth().height(
                        if (isShortWindow()) (if (windowHeight() >= BIG_PHONE_LANDSCAPE) 124.dp else 84.dp)
                        // A computer or tablet lying down, even a tall one (1280 × 800, Full HD): grows with the window
                        // (2026-12-22), instead of the fixed 320 dp of a tablet standing up.
                        else if (isWideWindow() && windowWidth() > windowHeight()) (windowHeight() - COMPUTER_NECK_MARGIN).coerceIn(200.dp, 400.dp)
                        // A tablet standing up grows with the window too (2026-12-22): at 800 × 1280 the neck stopped at
                        // 320 dp with a third of the screen empty under the buttons.
                        else if (isTallWindow() && isWideWindow()) (windowHeight() - TABLET_NECK_MARGIN).coerceIn(320.dp, 480.dp)
                        else if (isTallWindow()) 220.dp
                        // A computer screen: wide but not tall, with room under the neck (2026-12-19). It grows with the
                        // window's height, so the neck is not a thin strip above an empty half (2026-12-22).
                        else if (isWideWindow()) (windowHeight() - COMPUTER_NECK_MARGIN).coerceIn(200.dp, 400.dp)
                        else if (small) 110.dp
                        else 150.dp,
                    ),
                    fingersShown = if (index < 0) emptySet() else ChordDemo.fingersDown(steps, index),
                    pluckKey = if (step is ChordDemo.Step.PlayString) index + 1 else 0,
                    plucked = (step as? ChordDemo.Step.PlayString)?.let { setOf(it.index) } ?: emptySet(),
                )
            },
            end = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    // A smaller Tom on a phone lying down, so "Já montei o acorde" shows without scrolling (2026-12-22).
                    TomHead(if (finished) TomMood.HAPPY else TomMood.CALM, Modifier.size(if (isShortWindow() || small) 48.dp else if (isWideWindow()) 96.dp else 72.dp))
                    if (readyBesideTom) {
                        BardoPrimaryButton(text = stringResource(Res.string.guided_fingers_ready), onClick = onDone, modifier = Modifier.padding(start = 12.dp).weight(1f, fill = false).widthIn(max = MAX_BUTTON_WIDTH))
                    } else if (index >= 0) {
                        Text(
                            stringResource(Res.string.guided_fingers_step, index + 1, steps.size),
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.inverseOnSurface,
                            modifier = Modifier.padding(start = 12.dp),
                        )
                    }
                }
                if (readyBesideTom && index >= 0) {
                    Text(
                        stringResource(Res.string.guided_fingers_step, index + 1, steps.size),
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.inverseOnSurface,
                    )
                }
                AnimatedContent(
                    targetState = if (finished) null else step,
                    transitionSpec = { (fadeIn() + slideInVertically { it / 3 }) togetherWith fadeOut() },
                    label = "demo step",
                ) { shown ->
                    Text(
                        when {
                            finished -> stringResource(Res.string.guided_fingers_done, chordName(LocalChordLesson.current.chord))
                            shown is ChordDemo.Step.PlaceFinger -> stringResource(Res.string.guided_fingers_place, shown.finger, shown.fret, shown.stringNumber)
                            shown is ChordDemo.Step.PlayString -> stringResource(Res.string.guided_fingers_play, shown.stringNumber, spokenNoteName(shown.noteName))
                            else -> stringResource(Res.string.guided_fingers_intro)
                        },
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
                DemoControls(
                    playing = playback.playing,
                    started = playback.started,
                    onPlay = onPlay,
                    onPause = onPause,
                    onRestart = onRestart,
                )
                // The whole chord, strummed, to hear what the student is about to play.
                listen?.invoke()
                if (!readyBesideTom) BardoPrimaryButton(text = stringResource(Res.string.guided_fingers_ready), onClick = onDone, modifier = Modifier.widthIn(max = MAX_BUTTON_WIDTH))
            },
        )
    }
}

/** On a computer or tablet the main button stops growing here, instead of stretching across the column (2026-12-18). */
private val MAX_BUTTON_WIDTH = 420.dp

/** What a tablet standing up keeps for the bar, the title, Tom and the buttons around the neck. */
private val TABLET_NECK_MARGIN = 760.dp

/** Height of a big phone lying down (412 dp and so on): the neck can grow a little there. */
private val BIG_PHONE_LANDSCAPE = 400.dp

/** Height under which a narrow phone standing up counts as small. */
private val SMALL_PHONE_HEIGHT = 700.dp

/** What a computer window keeps above and below the neck: the lesson bar, the title, the instruction and a margin. */
private val COMPUTER_NECK_MARGIN = 440.dp
