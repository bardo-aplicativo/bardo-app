package app.bardo.ui.tuner

// COPY of app/src/main/java/app/bardo/ui/tuner/TunerScreen.kt for the web version, until the screens move to a module
// shared by Android and the browser (CLAUDE.md, section 17). Change both files together.
// Differences from Android: no back arrow when [onBack] is null (the site opens on the tuner), and the
// microphone problem comes from the browser ([micProblem]) instead of the phone's permission.

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.ColorFilter
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.bardo.web.resources.*
import app.bardo.domain.GuitarString
import app.bardo.domain.tuning.TunerState
import app.bardo.domain.tuning.TuningStatus
import app.bardo.ui.components.BackArrowButton

// Gaps between the parts of the Figma screen (frame "Corda Ré selecionada", 407 x 917).
private val GAP_TOP = 3.dp
private val GAP_TITLE = 17.dp
private val GAP_MESSAGE = 39.dp
private val GAP_SCALE = 34.dp
private val GAP_HEAD = 34.dp
private val GAPS = GAP_TOP + GAP_TITLE + GAP_MESSAGE + GAP_SCALE + GAP_HEAD

/** The Figma frame without the status bar, and the part of the guitar head that must stay visible. */
private val DESIGN_HEIGHT = 893.dp
private val MIN_HEAD_VISIBLE = 420.dp

/**
 * The tuner (Figma "Afinador"): the message, the scale and the guitar head. Shows [state]; decides
 * nothing. On short phones the gaps shrink first, then the bottom of the guitar head (only strings)
 * is cut.
 */
@Composable
fun TunerScreen(
    state: TunerState,
    hasMic: Boolean,
    micProblem: StringResource?,
    onBack: (() -> Unit)?,
    onSelect: (GuitarString) -> Unit,
    onAllowMic: () -> Unit,
    onHowTo: () -> Unit,
    onPractice: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier.fillMaxSize().background(MaterialTheme.colorScheme.tertiary)) {
        val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
        val missing = (DESIGN_HEIGHT + top - maxHeight).coerceAtLeast(0.dp)
        val squeeze = (1f - missing / GAPS).coerceIn(0.25f, 1f)
        fun gap(d: Dp) = d * squeeze

        Column(Modifier.fillMaxSize().padding(top = top)) {
            Spacer(Modifier.height(gap(GAP_TOP)))
            if (onBack != null) {
                BackArrowButton(onClick = onBack, modifier = Modifier.padding(start = 16.dp))
            } else {
                Spacer(Modifier.height(53.dp))
            }
            Spacer(Modifier.height(gap(GAP_TITLE)))
            Text(
                text = stringResource(Res.string.tuner_title),
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onTertiary,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(gap(GAP_MESSAGE)))
            Message(state, hasMic, micProblem)
            Spacer(Modifier.height(gap(GAP_SCALE)))
            TunerGauge(
                cents = state.cents,
                status = state.status,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
            Spacer(Modifier.height(gap(GAP_HEAD)))
            Box(Modifier.fillMaxWidth().weight(1f).heightIn(min = MIN_HEAD_VISIBLE).clipToBounds()) {
                TunerHeadstock(
                    selected = state.string,
                    onSelect = onSelect,
                    modifier = Modifier.fillMaxWidth().wrapContentSize(Alignment.TopCenter, unbounded = true),
                )
            }
        }

        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(start = 26.dp, end = 24.dp, bottom = 30.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            if (hasMic) {
                PillButton(stringResource(Res.string.tuner_how_to), primary = true, onClick = onHowTo, withPlay = true)
            } else {
                PillButton(stringResource(Res.string.practice_mic_allow), primary = true, onClick = onAllowMic, withPlay = false)
            }
            AnimatedVisibility(
                visible = state.status == TuningStatus.IN_TUNE,
                enter = fadeIn(tween(250)) + scaleIn(tween(250), initialScale = 0.9f),
                exit = fadeOut(tween(200)) + scaleOut(tween(200), targetScale = 0.9f),
            ) {
                PillButton(stringResource(Res.string.tuner_practice), primary = false, onClick = onPractice, withPlay = false)
            }
        }
    }
}

/** "Toque a corda ‘Ré’", "Descer a afinação", "Subir a afinação" or "Isso mesmo!", with a soft change. */
@Composable
private fun Message(state: TunerState, hasMic: Boolean, micProblem: StringResource?) {
    val stringName = stringResource(tunerStringName(state.string))
    val text = when {
        micProblem != null -> stringResource(micProblem)
        !hasMic -> stringResource(Res.string.tuner_mic_needed)
        else -> when (state.status) {
            TuningStatus.NO_SOUND -> stringResource(Res.string.tuner_play_string, stringName)
            TuningStatus.ABOVE -> stringResource(Res.string.tuner_go_down)
            TuningStatus.BELOW -> stringResource(Res.string.tuner_go_up)
            TuningStatus.IN_TUNE -> stringResource(Res.string.tuner_in_tune)
        }
    }
    AnimatedContent(
        targetState = text,
        transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(200)) },
        label = "message",
        modifier = Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
    ) { message ->
        Text(
            text = message,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onTertiary,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 39.dp),
        )
    }
}

/** Figma "Frame 20": "Como afinar?" (yellow, with the play triangle) and "Praticar" (dark teal). */
@Composable
private fun PillButton(label: String, primary: Boolean, onClick: () -> Unit, withPlay: Boolean) {
    val background = if (primary) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.tertiaryContainer
    val content = if (primary) MaterialTheme.colorScheme.onSecondary else MaterialTheme.colorScheme.inverseOnSurface
    Row(
        modifier = Modifier
            .height(42.dp)
            .widthIn(min = 169.dp) // Figma width; longer labels ("Permitir o microfone") grow
            .clip(RoundedCornerShape(15.5.dp))
            .background(background)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
    ) {
        if (withPlay) {
            Image(
                painter = painterResource(Res.drawable.ic_play),
                contentDescription = null,
                colorFilter = ColorFilter.tint(content),
                modifier = Modifier.size(width = 14.2.dp, height = 16.8.dp),
            )
        }
        Text(text = label, style = MaterialTheme.typography.labelLarge, color = content)
    }
}
