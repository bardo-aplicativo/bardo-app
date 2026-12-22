package app.bardo.ui.practice

import app.bardo.ui.platform.reduceMotion
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import app.bardo.tutoring.practice.PracticeStringState
import app.bardo.tutoring.practice.StringFeedback
import app.bardo.ui.theme.FretboardColors
import kotlin.math.PI
import kotlin.math.sin

/** Frets drawn on the neck, counted from the nut. The chords of the lessons go up to the 3rd. */
private const val FRETS_SHOWN = 3

/** The six strings of the guitar, one row each. */
private const val ROWS = 6

/**
 * The neck of the guitar with the chord, drawn by the app so each string can move on its own
 * (Figma "Lição-video", node 824:548). The head is on the right, as the student sees the guitar on
 * the leg: the nut is the thick line on the right and the 6th string is the top one.
 *
 * - The finger dots ("2", "3") pop in one after the other when the screen opens.
 * - The string to play now glows and its circle on the right pulses; the louder the sound, the
 *   bigger the ring around it.
 * - When a string gets a result it vibrates, and its circle turns teal (right), yellow ("quase") or
 *   red (wrong).
 *
 * Shows [strings] as they are: decides nothing.
 *
 * @param strings the strings that sound, from the 6th to the 1st (ChordPracticeState.strings); a
 *   string missing from the list must not sound and is drawn grey, with an "X".
 * @param description what the screen reader says for the whole neck.
 * @param fingersShown the strings (indices) whose finger dot shows; null: all, popping in one after
 *   the other. Used by the slow demonstration of the guided lesson.
 * @param pluckKey each new value makes the strings in [plucked] vibrate (demonstration and play-along).
 */
@Composable
fun Fretboard(
    strings: List<PracticeStringState>,
    currentIndex: Int?,
    listening: Boolean,
    volume: Float,
    description: String,
    modifier: Modifier = Modifier,
    fingersShown: Set<Int>? = null,
    pluckKey: Int = 0,
    plucked: Set<Int> = emptySet(),
) {
    // One vibration per string, started each time that string gets a (new) result.
    val vibration = remember(strings.size) { List(strings.size) { Animatable(0f) } }
    strings.forEachIndexed { i, string ->
        LaunchedEffect(i, string.feedback, string.repeated) {
            if (string.feedback != null) {
                vibration[i].snapTo(1f)
                vibration[i].animateTo(0f, tween(durationMillis = 1100, easing = LinearEasing))
            }
        }
    }
    LaunchedEffect(pluckKey) {
        if (pluckKey == 0) return@LaunchedEffect
        plucked.forEach { i ->
            launch {
                vibration[i].snapTo(1f)
                vibration[i].animateTo(0f, tween(durationMillis = 1100, easing = LinearEasing))
            }
        }
    }
    // The finger dots appear one after the other, or as [fingersShown] says.
    val fingered = strings.withIndex().filter { !it.value.isOpen }
    val dotScale = remember(strings.size) { List(strings.size) { Animatable(0f) } }
    val pop = spring<Float>(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow)
    LaunchedEffect(fingersShown) {
        if (fingersShown == null) {
            fingered.forEach { (i, _) -> dotScale[i].animateTo(1f, pop) }
        } else {
            fingered.forEach { (i, _) -> launch { dotScale[i].animateTo(if (i in fingersShown) 1f else 0f, pop) } }
        }
    }
    val still = reduceMotion()
    val pulsing by rememberInfiniteTransition(label = "current string").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(900, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "pulse",
    )
    val pulse = if (still) 0.5f else pulsing
    val loudness by androidx.compose.animation.core.animateFloatAsState(volume, tween(120), label = "volume")
    val measurer = rememberTextMeasurer()
    val fingerText = TextStyle(color = FretboardColors.onFinger, fontSize = 15.sp, fontWeight = FontWeight.Bold)

    Canvas(modifier.semantics { contentDescription = description }) {
        val markerRadius = 9.dp.toPx()
        val nutX = size.width - markerRadius * 3.2f
        val boardTop = 6.dp.toPx()
        val boardBottom = size.height - 6.dp.toPx()
        val fretWidth = nutX / (FRETS_SHOWN + 0.25f)
        // Always six rows, the 6th string on top: a string that must not sound ("X") keeps its row.
        val gap = (boardBottom - boardTop) / (ROWS + 0.2f)
        fun rowY(row: Int) = boardTop + gap * (row + 0.6f)
        fun stringY(i: Int) = rowY(ROWS - strings[i].stringNumber)

        // Wood, fret wires and the nut.
        drawRoundRect(FretboardColors.wood, Offset(0f, boardTop), Size(nutX + 3.dp.toPx(), boardBottom - boardTop), CornerRadius(3.dp.toPx()))
        for (fret in 1..FRETS_SHOWN) {
            val x = nutX - fret * fretWidth
            drawLine(FretboardColors.wire, Offset(x, boardTop), Offset(x, boardBottom), 2.dp.toPx())
        }
        drawLine(FretboardColors.wire, Offset(nutX, boardTop), Offset(nutX, boardBottom), 4.dp.toPx())

        // The strings that must not sound: grey, with an "X" in their circle.
        val markerX = nutX + markerRadius * 1.8f
        (1..ROWS).filter { n -> strings.none { it.stringNumber == n } }.forEach { n ->
            val y = rowY(ROWS - n)
            drawLine(FretboardColors.wire.copy(alpha = 0.4f), Offset(0f, y), Offset(nutX, y), (1.2f + (n - 1) * 0.35f).dp.toPx())
            val d = markerRadius.coerceAtMost(gap * 0.42f) * 0.5f
            val muted = FretboardColors.wire.copy(alpha = 0.7f)
            drawLine(muted, Offset(markerX - d, y - d), Offset(markerX + d, y + d), 2.dp.toPx(), StrokeCap.Round)
            drawLine(muted, Offset(markerX - d, y + d), Offset(markerX + d, y - d), 2.dp.toPx(), StrokeCap.Round)
        }

        strings.forEachIndexed { i, string ->
            val y = stringY(i)
            val isCurrent = i == currentIndex
            // Thicker strings at the top: the 6th string is the thickest.
            val thickness = (1.2f + (string.stringNumber - 1) * 0.35f).dp.toPx()
            if (isCurrent) {
                drawLine(FretboardColors.current.copy(alpha = 0.25f + 0.25f * pulse), Offset(0f, y), Offset(nutX, y), thickness + 8.dp.toPx(), StrokeCap.Round)
            }
            val color = if (isCurrent) FretboardColors.current else FretboardColors.wire
            drawString(y, nutX, thickness, color, vibration[i].value, gap * 0.28f)

            // The circle on the right: which string to play, and how it came out.
            val center = Offset(nutX + markerRadius * 1.8f, y)
            val radius = markerRadius.coerceAtMost(gap * 0.42f)
            val feedback = string.feedback // a local copy: the state comes from the shared module
            when {
                feedback != null -> drawResult(center, radius, feedback)
                isCurrent -> {
                    if (listening) {
                        drawCircle(FretboardColors.toPlay.copy(alpha = 0.35f * (1f - pulse)), radius * (1.3f + 0.6f * pulse), center)
                        drawCircle(FretboardColors.toPlay.copy(alpha = 0.5f), radius * (1.1f + 0.9f * loudness), center, style = Stroke(1.5.dp.toPx()))
                    }
                    drawCircle(FretboardColors.toPlay, radius, center)
                }
                else -> drawCircle(FretboardColors.toPlay, radius * 0.8f, center, style = Stroke(2.dp.toPx()))
            }
        }

        // Finger dots, in the middle of their fret.
        fingered.forEach { (i, string) ->
            val scale = dotScale[i].value
            if (scale <= 0f) return@forEach
            val center = Offset(nutX - (string.fret - 0.5f) * fretWidth, stringY(i))
            val radius = gap * 0.46f * scale
            drawCircle(FretboardColors.fingerBorder, radius + 1.5.dp.toPx(), center)
            drawCircle(FretboardColors.finger, radius, center)
            val finger = string.finger ?: return@forEach
            if (scale > 0.6f) {
                val layout = measurer.measure(finger.toString(), fingerText)
                drawText(layout, topLeft = center - Offset(layout.size.width / 2f, layout.size.height / 2f))
            }
        }
    }
}

/** A string, straight or vibrating ([shake] from 1 right after the pluck down to 0). */
private fun DrawScope.drawString(y: Float, length: Float, thickness: Float, color: Color, shake: Float, maxAmplitude: Float) {
    if (shake <= 0.001f) {
        drawLine(color, Offset(0f, y), Offset(length, y), thickness)
        return
    }
    val path = Path()
    val steps = 60
    // A standing wave fixed at the nut, swinging faster than the envelope fades.
    val swing = sin((1f - shake) * 18f * PI.toFloat())
    for (s in 0..steps) {
        val x = length * s / steps
        val envelope = sin(PI.toFloat() * s / steps)
        val dy = maxAmplitude * shake * envelope * swing
        if (s == 0) path.moveTo(x, y + dy) else path.lineTo(x, y + dy)
    }
    drawPath(path, color, style = Stroke(thickness))
}

/** The circle of a string that was already played: a tick, a tilde-like dot, or a cross. */
private fun DrawScope.drawResult(center: Offset, radius: Float, feedback: StringFeedback) {
    val stroke = Stroke(2.2.dp.toPx(), cap = StrokeCap.Round)
    val mark = FretboardColors.onFinger
    when (feedback) {
        StringFeedback.CORRECT -> {
            drawCircle(FretboardColors.correct, radius * 1.15f, center)
            val tick = Path().apply {
                moveTo(center.x - radius * 0.5f, center.y)
                lineTo(center.x - radius * 0.1f, center.y + radius * 0.4f)
                lineTo(center.x + radius * 0.55f, center.y - radius * 0.4f)
            }
            drawPath(tick, FretboardColors.onLight, style = stroke) // dark on teal: 6.6:1 (WCAG 1.4.11)
        }
        StringFeedback.ALMOST -> {
            drawCircle(FretboardColors.almost, radius * 1.15f, center)
            drawCircle(FretboardColors.onLight, radius * 0.22f, center) // dark on yellow; white was 1.6:1
        }
        else -> {
            drawCircle(FretboardColors.wrong, radius * 1.15f, center)
            val d = radius * 0.42f
            drawLine(mark, center + Offset(-d, -d), center + Offset(d, d), stroke.width, StrokeCap.Round)
            drawLine(mark, center + Offset(-d, d), center + Offset(d, -d), stroke.width, StrokeCap.Round)
        }
    }
}
