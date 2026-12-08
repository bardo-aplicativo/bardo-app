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
import app.bardo.tutoring.lesson.LessonVideo
import app.bardo.ui.components.AdaptivePanes
import app.bardo.ui.components.BackArrowButton
import app.bardo.ui.components.BardoPrimaryButton
import app.bardo.ui.components.YouTubeVideoPlayer

/**
 * Lesson 3 opens with the Mi menor video (Figma "Lição-video", node 824:660). "Ir para a prática"
 * brings up "Agora vamos para a prática?" (node 824:689): "voltar" stays on the video, "continuar"
 * goes on to the tuning check and the practice.
 */
@Composable
fun Lesson3IntroScreen(askingToPractice: Boolean, onGoToPractice: () -> Unit, onStay: () -> Unit, onContinue: () -> Unit, onExit: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(Modifier.fillMaxSize(), color = colors.tertiary, contentColor = colors.onTertiary) {
        Box(Modifier.fillMaxSize()) {
            AdaptivePanes(
                modifier = Modifier.fillMaxSize().safeDrawingPadding().padding(16.dp),
                start = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        BackArrowButton(onClick = onExit)
                        Text(
                            stringResource(Res.string.lesson3_title),
                            style = MaterialTheme.typography.headlineSmall,
                            color = colors.inverseOnSurface,
                            modifier = Modifier.padding(start = 12.dp),
                        )
                    }
                    // The video closes while the question is up, so it stops playing.
                    if (!askingToPractice) {
                        YouTubeVideoPlayer(videoId = LessonVideo.E_MINOR_CHORD.youtubeId, title = stringResource(Res.string.video_title_e_minor_chord))
                    }
                },
                end = {
                    Text(stringResource(Res.string.lesson3_intro_body), style = MaterialTheme.typography.bodyLarge)
                    BardoPrimaryButton(text = stringResource(Res.string.lesson3_go_to_practice), onClick = onGoToPractice)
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
