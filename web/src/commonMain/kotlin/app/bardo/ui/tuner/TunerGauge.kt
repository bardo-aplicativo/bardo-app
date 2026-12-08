package app.bardo.ui.tuner

// COPY of app/src/main/java/app/bardo/ui/tuner/TunerGauge.kt for the web version, until the screens move to a module
// shared by Android and the browser (CLAUDE.md, section 17). Change both files together.

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.bardo.web.resources.*
import app.bardo.domain.tuning.StringTuning
import app.bardo.domain.tuning.TuningStatus
import app.bardo.ui.theme.TunerColors
import kotlin.math.roundToInt

// Figma "image 44" (344 x 84), measured from the drawing.
private const val WIDTH = 344f
private const val HEIGHT = 84f
private const val CENTER = 171.5f
private const val TICK_STEP = 15.5f
private const val FIRST_TICK = 16.5f
private const val TICK_COUNT = 21 // minor ticks from x = 16.5 to 326.5; the one in the middle is the centre line

/**
 * The scale of the tuner: ticks, the light box in the middle and the needle. The needle shows
 * [cents] (null hides it), from -[StringTuning.FULL_SCALE_CENTS] at the left end to + at the right.
 * Off: yellow needle and the next tick outwards in yellow, as in Figma. Tuned: orange needle and box.
 */
@Composable
fun TunerGauge(cents: Double?, status: TuningStatus, modifier: Modifier = Modifier) {
    val tuned = status == TuningStatus.IN_TUNE
    val target = cents?.let { (it / StringTuning.FULL_SCALE_CENTS).coerceIn(-1.0, 1.0).toFloat() } ?: 0f
    val position by animateFloatAsState(target, spring(stiffness = Spring.StiffnessLow), label = "needle")
    val needleAlpha by animateFloatAsState(if (cents == null) 0f else 1f, tween(250), label = "needle alpha")
    val needleColor by animateColorAsState(if (tuned) TunerColors.needleTuned else TunerColors.needleOff, tween(250), label = "needle colour")
    val boxColor by animateColorAsState(
        if (tuned) TunerColors.needleTuned.copy(alpha = 0.25f) else MaterialTheme.colorScheme.inverseOnSurface.copy(alpha = 0.25f),
        tween(250),
        label = "box",
    )
    val tickColor = MaterialTheme.colorScheme.inverseOnSurface
    val boxHalf = remember { CENTER * (StringTuning.IN_TUNE_CENTS / StringTuning.FULL_SCALE_CENTS).toFloat() }
    val description = stringResource(Res.string.tuner_scale_description)

    Canvas(modifier.size(WIDTH.dp, HEIGHT.dp).semantics { contentDescription = description }) {
        val u = size.width / WIDTH // dp of the drawing -> pixels
        fun line(x: Float, top: Float, bottom: Float, width: Float, color: Color, alpha: Float = 1f) =
            drawRoundRect(
                color = color,
                topLeft = Offset((x - width / 2) * u, top * u),
                size = Size(width * u, (bottom - top) * u),
                cornerRadius = CornerRadius(width / 2 * u),
                alpha = alpha,
            )

        drawRoundRect(boxColor, Offset((CENTER - boxHalf) * u, 25 * u), Size(boxHalf * 2 * u, 34 * u), CornerRadius(6 * u))
        line(1f, 13f, 70f, 2f, tickColor)
        line(WIDTH - 1f, 13f, 70f, 2f, tickColor)
        val needleX = CENTER + position * CENTER
        // Off: the tick next to the needle, outwards, is yellow too (Figma "image 46").
        val trail = if (cents == null || tuned) null else {
            val nearest = ((needleX - FIRST_TICK) / TICK_STEP).roundToInt()
            (nearest + if (position > 0) 1 else -1).takeIf { it in 0 until TICK_COUNT && it != TICK_COUNT / 2 }
        }
        for (i in 0 until TICK_COUNT) {
            if (i == TICK_COUNT / 2) continue
            val x = FIRST_TICK + i * TICK_STEP
            line(x, 29f, 54f, 2f, if (i == trail) needleColor else tickColor, if (i == trail) needleAlpha else 1f)
        }
        line(CENTER, 1f, 83f, 3f, tickColor)
        if (needleAlpha > 0f) line(needleX, 13f, 72f, 3f, needleColor, needleAlpha)
    }
}
