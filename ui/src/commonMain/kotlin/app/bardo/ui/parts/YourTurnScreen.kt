package app.bardo.ui.parts

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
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
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.bardo.ui.resources.*
import app.bardo.ui.components.BardoPrimaryButton

/** The Figma drawing of the pigeon on its circle: 298 x 369, circle centred at (137, 214), radius 137. */
private const val PIGEON_WIDTH = 298f
private const val PIGEON_HEIGHT = 369f
private const val CIRCLE_X = 137f
private const val CIRCLE_Y = 214f
private const val CIRCLE_R = 137f

/**
 * "Sua vez!" (Figma 841:750 upright, 849:1682 lying down), after a tutorial video.
 * "Estou pronto!" goes on; "Clique aqui" plays the video again.
 */
@Composable
fun YourTurnScreen(onReady: () -> Unit, onReview: () -> Unit, modifier: Modifier = Modifier) {
    BoxWithConstraints(
        modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.tertiary)
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        if (maxWidth > maxHeight) {
            Row(
                Modifier.fillMaxSize().padding(24.dp),
                horizontalArrangement = Arrangement.spacedBy(32.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PigeonWithCircle(Modifier.weight(1f).fillMaxHeight())
                Column(
                    Modifier.weight(1f).verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) { YourTurnTexts(onReady, onReview) }
            }
        } else {
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 14.dp, vertical = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Title()
                Spacer(Modifier.height(24.dp))
                PigeonWithCircle(Modifier.fillMaxWidth(0.75f))
                Spacer(Modifier.height(32.dp))
                Buttons(onReady, onReview)
            }
        }
    }
}

@Composable
private fun ColumnScope.YourTurnTexts(onReady: () -> Unit, onReview: () -> Unit) {
    Title()
    Spacer(Modifier.height(32.dp))
    Buttons(onReady, onReview)
}

@Composable
private fun Title() {
    Text(
        text = stringResource(Res.string.parts_your_turn_title),
        style = MaterialTheme.typography.headlineLarge,
        color = MaterialTheme.colorScheme.onTertiary,
        textAlign = TextAlign.Center,
    )
    Text(
        text = stringResource(Res.string.parts_your_turn_subtitle),
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onTertiary,
        textAlign = TextAlign.Center,
    )
}

@Composable
private fun Buttons(onReady: () -> Unit, onReview: () -> Unit) {
    BardoPrimaryButton(
        text = stringResource(Res.string.parts_ready),
        onClick = onReady,
        modifier = Modifier.widthIn(max = 380.dp),
    )
    Spacer(Modifier.height(16.dp))
    Text(
        text = stringResource(Res.string.parts_review_question).trim(),
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onTertiary,
        textAlign = TextAlign.Center,
    )
    Text(
        text = stringResource(Res.string.parts_review_link),
        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
        color = MaterialTheme.colorScheme.secondary,
        textAlign = TextAlign.Center,
        modifier = Modifier.clickable(role = Role.Button, onClick = onReview).padding(8.dp),
    )
}

/** The pigeon of "Sua vez!" with the dark circle behind it, scaled to fit [modifier]. */
@Composable
private fun PigeonWithCircle(modifier: Modifier) {
    Box(modifier, contentAlignment = Alignment.Center) {
        BoxWithConstraints(Modifier.aspectRatio(PIGEON_WIDTH / PIGEON_HEIGHT)) {
            val scale = maxWidth / PIGEON_WIDTH
            Box(
                Modifier
                    .offset(x = scale * (CIRCLE_X - CIRCLE_R), y = scale * (CIRCLE_Y - CIRCLE_R)),
            ) { DarkCircle(size = scale * (2 * CIRCLE_R)) }
            Image(
                painter = painterResource(Res.drawable.img_pombo_your_turn),
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}
