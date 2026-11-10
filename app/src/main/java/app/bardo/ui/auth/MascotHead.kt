package app.bardo.ui.auth

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import app.bardo.R

// Figma motion for the blink (Entrar 1): 2 s loop, cubic-bezier(0.5, 0, 0.5, 1).
private const val BLINK_LOOP_MILLIS = 2000
private val FigmaEaseInOut = CubicBezierEasing(0.5f, 0f, 0.5f, 1f)

/**
 * The pigeon's head (Figma "Cabeça do Bardo", 298 x 369). Two layers: the closed-eyes head below and
 * the open-eyes head on top. Fading the top layer out for a moment makes the pigeon blink.
 */
@Composable
fun MascotHead(eyes: MascotEyes, modifier: Modifier = Modifier) {
    Box(modifier.aspectRatio(298f / 369f)) {
        Image(
            painter = painterResource(R.drawable.img_head_eyes_closed),
            contentDescription = stringResource(R.string.mascot_description),
            modifier = Modifier.fillMaxSize(),
        )
        when (eyes) {
            MascotEyes.CLOSED -> Unit
            MascotEyes.OPEN -> EyesOpenLayer(alpha = { 1f })
            MascotEyes.BLINKING -> {
                val alpha by rememberInfiniteTransition(label = "blink").animateFloat(
                    initialValue = 1f,
                    targetValue = 1f,
                    animationSpec = infiniteRepeatable(
                        keyframes {
                            durationMillis = BLINK_LOOP_MILLIS
                            1f at 0
                            1f at 644 using FigmaEaseInOut
                            0f at 816 using FigmaEaseInOut
                            1f at 954
                        },
                    ),
                    label = "eyesOpenAlpha",
                )
                EyesOpenLayer(alpha = { alpha })
            }
        }
    }
}

@Composable
private fun EyesOpenLayer(alpha: () -> Float) {
    Image(
        painter = painterResource(R.drawable.img_head_eyes_open_overlay),
        contentDescription = null,
        modifier = Modifier.fillMaxSize().graphicsLayer { this.alpha = alpha() },
    )
}
