package app.bardo.ui.practice

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.ColorFilter
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.bardo.ui.resources.*
import app.bardo.tutoring.practice.PracticeStrings
import app.bardo.ui.lesson.title
import androidx.compose.runtime.remember
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import app.bardo.ui.components.AdaptivePanes
import app.bardo.ui.components.BackArrowButton
import app.bardo.ui.components.BardoPrimaryButton
import app.bardo.ui.components.YouTubeVideoPlayer
import app.bardo.ui.components.YouTubeEmbed
import app.bardo.ui.components.BardoSecondaryButton
import app.bardo.ui.components.isShortWindow
import app.bardo.ui.components.isTallWindow
import app.bardo.ui.components.isWideWindow
import app.bardo.ui.components.windowHeight
import app.bardo.ui.components.windowWidth
import androidx.compose.ui.platform.LocalUriHandler

/**
 * A guided chord lesson opens with the chord's video (lesson 3: Mi menor; without a video, the chord on the neck) (Figma "Lição-video", node 824:660). "Ir para a prática"
 * brings up "Agora vamos para a prática?" (node 824:689): "voltar" stays on the video, "continuar"
 * goes on to the tuning check and the practice.
 */
@Composable
fun Lesson3IntroScreen(askingToPractice: Boolean, onGoToPractice: () -> Unit, onStay: () -> Unit, onContinue: () -> Unit, onExit: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val lesson = LocalChordLesson.current
    Surface(Modifier.fillMaxSize(), color = colors.tertiary, contentColor = colors.onTertiary) {
        Box(Modifier.fillMaxSize()) {
            AdaptivePanes(
                modifier = Modifier.fillMaxSize().safeDrawingPadding().padding(16.dp),
                // On a computer or tablet lying down (2026-12-22), in the middle of the window, not at the top.
                centred = isWideWindow() && !isShortWindow(),
                start = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        BackArrowButton(onClick = onExit)
                        Text(
                            chordName(lesson.chord),
                            style = MaterialTheme.typography.headlineSmall,
                            color = colors.inverseOnSurface,
                            modifier = Modifier.padding(start = 12.dp),
                        )
                    }
                    // The video closes while the question is up, so it stops playing.
                    val video = lesson.video
                    if (video == null) {
                        // No video chosen for this chord yet: the chord on the neck, still.
                        val strings = remember(lesson) { PracticeStrings.of(lesson.chord) }
                        Fretboard(
                            strings = strings,
                            currentIndex = null,
                            listening = false,
                            volume = 0f,
                            description = stringResource(Res.string.guided_fingers_neck_description, chordName(lesson.chord), fingerInstruction(strings)),
                            // Taller on a tablet standing up, like the neck of step 3 (2026-12-22): a long, low neck squeezes the strings.
                            modifier = Modifier.fillMaxWidth().height(
                                when {
                                    // A computer or tablet lying down, even a tall one (1280 × 800, Full HD), grows with the window (2026-12-22).
                                    isWideWindow() && !isShortWindow() && windowWidth() > windowHeight() ->
                                        (windowHeight() - DEMO_NECK_MARGIN).coerceIn(200.dp, 400.dp)
                                    isTallWindow() && isWideWindow() -> 320.dp
                                    isTallWindow() -> 220.dp
                                    // A computer or tablet lying down (2026-12-22): grows with the window, like step 3, instead
                                    // of a 150 dp neck over half an empty screen (1024 × 600, 1280 × 720).
                                    isWideWindow() && !isShortWindow() -> (windowHeight() - DEMO_NECK_MARGIN).coerceIn(200.dp, 400.dp)
                                    else -> 150.dp
                                },
                            ),
                        )
                    } else if (!askingToPractice) {
                        YouTubeVideoPlayer(videoId = video.youtubeId, title = stringResource(video.title))
                    }
                },
                end = {
                    Text(stringResource(if (lesson.video == null) Res.string.lesson_intro_body_no_video else Res.string.lesson3_intro_body, chordName(lesson.chord)), style = MaterialTheme.typography.bodyLarge)
                    // The buttons stop growing at 420 dp, like the main buttons of the other steps (2026-12-22).
                    BardoPrimaryButton(text = stringResource(Res.string.lesson3_go_to_practice), onClick = onGoToPractice, modifier = Modifier.widthIn(max = MAX_BUTTON_WIDTH))
                    if (lesson.video == null) {
                        // No video chosen for this chord yet: YouTube's search for it, outside the app.
                        val uriHandler = LocalUriHandler.current
                        val query = stringResource(Res.string.lesson_intro_youtube_query, chordName(lesson.chord))
                        BardoSecondaryButton(
                            text = stringResource(Res.string.lesson_intro_youtube_search),
                            onClick = { runCatching { uriHandler.openUri(YouTubeEmbed.searchUrl(query)) } },
                            modifier = Modifier.widthIn(max = MAX_BUTTON_WIDTH),
                        )
                    }
                },
            )
            AnimatedVisibility(
                visible = askingToPractice,
                enter = fadeIn() + scaleIn(initialScale = 0.85f),
                exit = fadeOut(),
                modifier = Modifier.fillMaxSize(),
            ) {
                ReadyToPractice(onStay = onStay, onContinue = onContinue)
            }
        }
    }
}

/** "Agora vamos para a prática?" with "voltar" and "continuar" (Figma node 824:689). */
@Composable
private fun ReadyToPractice(onStay: () -> Unit, onContinue: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Column(
        Modifier.fillMaxSize().background(colors.tertiary.copy(alpha = 0.94f)).safeDrawingPadding().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterVertically),
    ) {
        Text(
            stringResource(Res.string.lesson3_ready_title),
            style = MaterialTheme.typography.headlineLarge,
            textAlign = TextAlign.Center,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(48.dp)) {
            RoundChoice(label = stringResource(Res.string.lesson3_ready_stay), mirrored = false, onClick = onStay)
            RoundChoice(label = stringResource(Res.string.lesson3_ready_continue), mirrored = true, onClick = onContinue)
        }
    }
}

@Composable
private fun RoundChoice(label: String, mirrored: Boolean, onClick: () -> Unit) {
    Column(
        Modifier.clickable(role = Role.Button, onClickLabel = label, onClick = onClick).padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Image(
            painterResource(Res.drawable.ic_arrow_back),
            contentDescription = null,
            colorFilter = ColorFilter.tint(MaterialTheme.colorScheme.inverseOnSurface),
            modifier = Modifier.size(64.dp).scale(scaleX = if (mirrored) -1f else 1f, scaleY = 1f),
        )
        Text(label, style = MaterialTheme.typography.labelMedium)
    }
}

private val MAX_BUTTON_WIDTH = 420.dp

/** Room under the neck of the demonstration on a computer: stage bar, title and margins (the same as step 3). */
private val DEMO_NECK_MARGIN = 440.dp
