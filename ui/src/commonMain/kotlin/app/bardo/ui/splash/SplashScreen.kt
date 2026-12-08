package app.bardo.ui.splash

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.unit.dp
import app.bardo.ui.resources.*
import kotlinx.coroutines.delay

/** How long the splash stays on screen: one full turn of the star animation (Figma: 2 s). */
private const val SPLASH_DURATION_MILLIS = 2000

// Figma motion: cubic-bezier(0.5, 0, 0.5, 1) on each quarter turn.
private val FigmaEaseInOut = CubicBezierEasing(0.5f, 0f, 0.5f, 1f)

/** Figma "Splash": white star turning behind the logo on the teal background. */
@Composable
fun SplashScreen(onFinished: () -> Unit) {
    val currentOnFinished by rememberUpdatedState(onFinished)
    LaunchedEffect(Unit) {
        delay(SPLASH_DURATION_MILLIS.toLong())
        currentOnFinished()
    }

    // The star has four points, so half a turn looks exactly like the start: the loop is seamless.
    val rotation by rememberInfiniteTransition(label = "splash").animateFloat(
        initialValue = 0f,
        targetValue = -180f,
        animationSpec = infiniteRepeatable(
            keyframes {
                durationMillis = SPLASH_DURATION_MILLIS
                0f at 0 using FigmaEaseInOut
                -90f at 1002 using FigmaEaseInOut
                -180f at SPLASH_DURATION_MILLIS
            },
        ),
        label = "starRotation",
    )

    Box(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.primary).clipToBounds(),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(Res.drawable.img_splash_star),
            contentDescription = null,
            modifier = Modifier.requiredSize(413.dp).graphicsLayer { rotationZ = rotation },
        )
        Image(
            painter = painterResource(Res.drawable.img_logo_color),
            contentDescription = stringResource(Res.string.logo_description),
            modifier = Modifier.width(222.dp),
        )
    }
}
