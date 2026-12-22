package app.bardo.ui.practice

import app.bardo.ui.platform.reduceMotion
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.bardo.tutoring.rhythm.BeatResult
import app.bardo.ui.theme.FretboardColors
import app.bardo.ui.resources.*
import org.jetbrains.compose.resources.stringResource
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min

/**
 * One thing that comes along the neck to the yellow line: a chord (on the whole neck, [stringNumber]
 * null) or a note on its string (1 to 6), with its [label] ("Em", "Mi") and, for a note, its fret.
 */
data class LaneItem(
    val atSeconds: Double,
    val lengthSeconds: Double,
    val stringNumber: Int?,
    val label: String,
    val fret: Int? = null,
    val result: BeatResult = BeatResult.PENDING,
)

/**
 * The neck lying down that scrolls sideways, as in rhythm games ("Tocar junto"): the wood with its
 * fret wires passing by (one per beat, a thicker one per bar), the six strings, the yellow line
 * glowing with the volume, and the [items] coming to it. When an item is judged it bursts in its
 * colour and fades. Presentation only: every result comes from the Tutoring.
 */
@Composable
fun RhythmLane(
    items: List<LaneItem>,
    countIn: List<Double>,
    beatSeconds: Double,
    beatsPerBar: Int,
    now: Double,
    volume: Float,
    showItems: Boolean,
    description: String,
    modifier: Modifier = Modifier,
    bigCount: String? = null,
) {
    val measurer = rememberTextMeasurer()
    val still = reduceMotion()
    // The word that pops over the line when a beat is judged, as in rhythm games. Read here, once:
    // the Canvas cannot read resources (and on the web a label read late can come back empty).
    val words = mapOf(
        BeatResult.RIGHT to stringResource(Res.string.lane_judge_right),
        BeatResult.EARLY to stringResource(Res.string.lane_judge_early),
        BeatResult.LATE to stringResource(Res.string.lane_judge_late),
        BeatResult.WRONG_CHORD to stringResource(Res.string.lane_judge_wrong),
        BeatResult.MISSED to stringResource(Res.string.lane_judge_missed),
    )
    // When each item was judged (by the clock of the track): it bursts and fades from then, since
    // a result arrives a little after its beat.
    val judgedAt = remember { mutableMapOf<Int, Double>() }
    if (items.none { it.result != BeatResult.PENDING }) judgedAt.clear()
    items.forEachIndexed { i, item -> if (item.result != BeatResult.PENDING && i !in judgedAt) judgedAt[i] = now }
    // Clipped to the neck (2026-12-18): a chord coming in from the right was drawn past the neck's edge on narrow phones.
    Canvas(modifier.clip(RoundedCornerShape(16.dp)).semantics { contentDescription = description }) {
        val corner = CornerRadius(16.dp.toPx())
        val edge = 6.dp.toPx()
        // The neck: lit on top, in shade below, with a dark binding.
        drawRoundRect(FretboardColors.binding, cornerRadius = corner)
        drawRoundRect(
            Brush.verticalGradient(listOf(FretboardColors.woodLight, FretboardColors.wood, FretboardColors.woodDark)),
            topLeft = Offset(0f, edge),
            size = Size(size.width, size.height - 2 * edge),
            cornerRadius = corner,
        )
        val top = size.height * 0.13f
        val gap = size.height * 0.74f / 5
        fun rowY(stringNumber: Int) = top + (6 - stringNumber) * gap

        val lineX = size.width * HIT_LINE
        val perSecond = (size.width - lineX) / SECONDS_ON_SCREEN
        fun x(t: Double) = lineX + ((t - now) * perSecond).toFloat()

        // Fret wires passing by, one per beat; the bar lines thicker.
        val firstBeat = floor((now - lineX / perSecond) / beatSeconds).toInt()
        val lastBeat = (now + SECONDS_ON_SCREEN) / beatSeconds + 1
        var beat = firstBeat
        while (beat <= lastBeat) {
            val bx = x(beat * beatSeconds)
            if (bx in 0f..size.width) {
                val bar = beat % beatsPerBar == 0
                val w = (if (bar) 4f else 2f).dp.toPx()
                drawLine(FretboardColors.shadow, Offset(bx + w, edge), Offset(bx + w, size.height - edge), strokeWidth = w)
                drawLine(FretboardColors.wire.copy(alpha = if (bar) 0.9f else 0.45f), Offset(bx, edge), Offset(bx, size.height - edge), strokeWidth = w)
            }
            beat++
        }

        // The strings, thicker towards the 6th (on top, as in the lessons), each with its shade.
        for (n in 6 downTo 1) {
            val y = rowY(n)
            val w = (1.2f + (n - 1) * 0.45f).dp.toPx()
            drawLine(FretboardColors.shadow, Offset(0f, y + w), Offset(size.width, y + w), strokeWidth = w)
            drawLine(FretboardColors.string, Offset(0f, y), Offset(size.width, y), strokeWidth = w)
        }

        // What already passed is in shade; the line glows more the louder the guitar.
        drawRect(FretboardColors.passed, size = Size(lineX, size.height))
        // A visual metronome: the line flashes on every beat and fades until the next one, so the
        // student can feel the pulse without a click sound the microphone would hear.
        val pulse = if (now >= 0) {
            val phase = ((now / beatSeconds) % 1.0).toFloat()
            (1f - phase).let { it * it * it }
        } else 0f
        val glow = (14f + 26f * volume + 16f * pulse).dp.toPx()
        drawRect(
            Brush.horizontalGradient(listOf(Color.Transparent, FretboardColors.glow, Color.Transparent), startX = lineX - glow, endX = lineX + glow),
            topLeft = Offset(lineX - glow, 0f),
            size = Size(2 * glow, size.height),
        )
        drawLine(FretboardColors.current, Offset(lineX, 0f), Offset(lineX, size.height), strokeWidth = (4f + 4f * volume + 3f * pulse).dp.toPx())
        for (n in 1..6) drawCircle(FretboardColors.current, 5.dp.toPx(), Offset(lineX, rowY(n)), style = Stroke(2.dp.toPx()))
        if (!showItems) return@Canvas

        // The beats to get ready: big numbers in the middle of the neck.
        val countStyle = TextStyle(color = FretboardColors.onFinger, fontSize = 16.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        countIn.forEachIndexed { i, t ->
            val cx = x(t)
            if (cx < lineX - 30f || cx > size.width + 40f) return@forEachIndexed
            val r = 17.dp.toPx()
            drawCircle(FretboardColors.shadow, r, Offset(cx + 2.dp.toPx(), size.height / 2 + 3.dp.toPx()))
            drawCircle(FretboardColors.fingerBorder, r, Offset(cx, size.height / 2))
            drawCircle(FretboardColors.onFinger, r, Offset(cx, size.height / 2), style = Stroke(2.dp.toPx()))
            val label = measurer.measure((i + 1).toString(), countStyle)
            drawText(label, topLeft = Offset(cx - label.size.width / 2f, size.height / 2 - label.size.height / 2f))
        }

        val next = items.indexOfFirst { it.atSeconds > now - 0.05 }
        items.forEachIndexed { i, item ->
            val cx = x(item.atSeconds)
            val tail = (item.lengthSeconds * perSecond).toFloat()
            if (cx + tail < -60f || cx > size.width + 60f) return@forEachIndexed
            val color = resultColor(item.result)
            val judged = judgedAt[i]?.let { now - it }
            // A judged item bursts at the line and fades away; one still waiting for its result stays.
            if (judged != null && now > item.atSeconds) {
                val cy = item.stringNumber?.let(::rowY) ?: (size.height / 2)
                burst(Offset(lineX, cy), color, judged)
            }
            val alpha = if (judged != null && judged > FADE_AFTER) max(0f, 1f - ((judged - FADE_AFTER) / FADE_SECONDS).toFloat()) else 1f
            if (alpha <= 0f) return@forEachIndexed
            val isNext = i == next && item.atSeconds - now < beatSeconds * 1.5
            if (item.stringNumber == null) chordCard(cx, item.label, color, alpha, isNext, measurer, item.result)
            else noteDot(cx, rowY(item.stringNumber), gap, tail, item, color, alpha, isNext, measurer)
        }
        // The last judged item says how it came out, in a word that rises from the line and fades
        // (it only fades, without rising, when the system asks for less motion).
        judgedAt.maxByOrNull { it.value }?.let { (i, at) ->
            val item = items.getOrNull(i) ?: return@let
            val past = now - at
            if (past < 0 || past > JUDGE_SECONDS) return@let
            val word = words[item.result] ?: return@let
            judgeWord(lineX, item.stringNumber?.let(::rowY), word, item.result, (past / JUDGE_SECONDS).toFloat(), still, measurer)
        }
        // While the student gets ready (the bar to start, or after "Continuar"): the count, big, in the
        // middle of the neck, popping on each beat (still when the system asks for less motion).
        if (bigCount != null) {
            val phase = if (now >= 0) ((now / beatSeconds) % 1.0).toFloat() else 0f
            val pop = if (still) 1f else 1f + 0.35f * (1f - phase).let { it * it * it }
            val style = TextStyle(color = FretboardColors.onFinger, fontSize = (64f * pop).sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            val text = measurer.measure(bigCount, style)
            val center = Offset((lineX + size.width) / 2, size.height / 2)
            drawCircle(FretboardColors.binding, size.height * 0.36f * pop, center)
            drawCircle(FretboardColors.current, size.height * 0.36f * pop, center, style = Stroke(3.dp.toPx()))
            drawText(text, topLeft = Offset(center.x - text.size.width / 2f, center.y - text.size.height / 2f))
        }
    }
}

private fun DrawScope.judgeWord(
    lineX: Float,
    rowY: Float?,
    word: String,
    result: BeatResult,
    progress: Float,
    still: Boolean,
    measurer: androidx.compose.ui.text.TextMeasurer,
) {
    val alpha = if (progress < 0.6f) 1f else 1f - (progress - 0.6f) / 0.4f
    val pop = if (still) 1f else 1f + 0.25f * (1f - min(1f, progress * 5f))
    val rise = if (still) 0f else 18.dp.toPx() * progress
    val style = TextStyle(color = inkOn(result).copy(alpha = alpha), fontSize = (18f * pop).sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
    val text = measurer.measure(word, style)
    val padX = 10.dp.toPx()
    val padY = 3.dp.toPx()
    val w = text.size.width + 2 * padX
    val h = text.size.height + 2 * padY
    // Above the note's string, or near the top of the neck for a chord; never past the left edge.
    val centerY = ((rowY?.let { it - 26.dp.toPx() } ?: (size.height * 0.2f)) - rise).coerceAtLeast(h / 2 + 2.dp.toPx())
    val left = (lineX - w / 2).coerceIn(2.dp.toPx(), size.width - w - 2.dp.toPx())
    val top = centerY - h / 2
    drawRoundRect(FretboardColors.shadow.copy(alpha = FretboardColors.shadow.alpha * alpha), Offset(left + 2.dp.toPx(), top + 3.dp.toPx()), Size(w, h), CornerRadius(h / 2))
    drawRoundRect(resultColor(result).copy(alpha = alpha), Offset(left, top), Size(w, h), CornerRadius(h / 2))
    drawRoundRect(FretboardColors.onFinger.copy(alpha = alpha), Offset(left, top), Size(w, h), CornerRadius(h / 2), style = Stroke(2.dp.toPx()))
    drawText(text, topLeft = Offset(left + padX, top + padY))
}

private fun DrawScope.burst(center: Offset, color: Color, past: Double) {
    if (past > BURST_SECONDS) return
    val p = (past / BURST_SECONDS).toFloat()
    drawCircle(color.copy(alpha = 0.55f * (1 - p)), (14f + 42f * p).dp.toPx(), center, style = Stroke((6f * (1 - p) + 1f).dp.toPx()))
}

private fun DrawScope.chordCard(
    cx: Float,
    label: String,
    color: Color,
    alpha: Float,
    isNext: Boolean,
    measurer: androidx.compose.ui.text.TextMeasurer,
    result: BeatResult,
) {
    val card = Size(54.dp.toPx(), size.height * 0.7f)
    val topLeft = Offset(cx - card.width / 2, (size.height - card.height) / 2)
    val radius = CornerRadius(14.dp.toPx())
    if (isNext) {
        val g = 6.dp.toPx()
        drawRoundRect(FretboardColors.glow.copy(alpha = 0.6f * alpha), Offset(topLeft.x - g, topLeft.y - g), Size(card.width + 2 * g, card.height + 2 * g), CornerRadius(radius.x + g))
    }
    drawRoundRect(FretboardColors.shadow.copy(alpha = FretboardColors.shadow.alpha * alpha), topLeft + Offset(3.dp.toPx(), 4.dp.toPx()), card, radius)
    drawRoundRect(color.copy(alpha = alpha), topLeft, card, radius)
    drawRoundRect(FretboardColors.onFinger.copy(alpha = alpha), topLeft, card, radius, style = Stroke(2.5f.dp.toPx()))
    val style = TextStyle(color = inkOn(result).copy(alpha = alpha), fontSize = 20.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
    val text = measurer.measure(label, style)
    drawText(text, topLeft = Offset(cx - text.size.width / 2f, size.height / 2 - text.size.height / 2f))
    resultMark(Offset(cx + card.width / 2, topLeft.y), 11.dp.toPx(), result, alpha)
}

private fun DrawScope.noteDot(
    cx: Float,
    cy: Float,
    gap: Float,
    tail: Float,
    item: LaneItem,
    color: Color,
    alpha: Float,
    isNext: Boolean,
    measurer: androidx.compose.ui.text.TextMeasurer,
) {
    val r = min(gap * 0.75f, 20.dp.toPx())
    val faded = color.copy(alpha = alpha)
    // A long note keeps a bar along its string for as long as it lasts.
    if (tail > 2 * r) drawRoundRect(color.copy(alpha = 0.5f * alpha), Offset(cx, cy - r * 0.32f), Size(tail - r, r * 0.64f), CornerRadius(r * 0.32f))
    if (isNext) drawCircle(FretboardColors.glow.copy(alpha = 0.7f * alpha), r * 1.5f, Offset(cx, cy))
    drawCircle(FretboardColors.shadow.copy(alpha = FretboardColors.shadow.alpha * alpha), r, Offset(cx + 2.dp.toPx(), cy + 3.dp.toPx()))
    drawCircle(faded, r, Offset(cx, cy))
    drawCircle(FretboardColors.onFinger.copy(alpha = alpha), r, Offset(cx, cy), style = Stroke(2.dp.toPx()))
    val nameStyle = TextStyle(color = inkOn(item.result).copy(alpha = alpha), fontSize = 13.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
    val name = measurer.measure(item.label, nameStyle)
    drawText(name, topLeft = Offset(cx - name.size.width / 2f, cy - name.size.height / 2f))
    // The fret in a small badge on the right, as on a tab ("0" is the open string).
    item.fret?.let { fret ->
        val badge = 9.dp.toPx()
        val at = Offset(cx + r * 0.85f, cy - r * 0.85f)
        drawCircle(FretboardColors.fingerBorder.copy(alpha = alpha), badge, at)
        val fretStyle = TextStyle(color = FretboardColors.onFinger.copy(alpha = alpha), fontSize = 10.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        val f = measurer.measure(fret.toString(), fretStyle)
        drawText(f, topLeft = Offset(at.x - f.size.width / 2f, at.y - f.size.height / 2f))
    }
    resultMark(Offset(cx - r * 0.85f, cy + r * 0.85f), 9.dp.toPx(), item.result, alpha)
}

/**
 * The result as a shape as well as a colour (WCAG 1.4.1, use of colour): a tick for right, a clock
 * hand for early or late, a cross for wrong or missed; nothing while it is still to come.
 */
internal fun DrawScope.resultMark(center: Offset, radius: Float, result: BeatResult, alpha: Float = 1f) {
    if (result == BeatResult.PENDING) return
    val ink = inkOn(result).copy(alpha = alpha)
    drawCircle(FretboardColors.fingerBorder.copy(alpha = alpha), radius, center)
    drawCircle(resultColor(result).copy(alpha = alpha), radius * 0.82f, center)
    val stroke = Stroke(radius * 0.26f, cap = StrokeCap.Round)
    val r = radius * 0.45f
    when (result) {
        BeatResult.RIGHT -> drawPath(
            Path().apply {
                moveTo(center.x - r, center.y)
                lineTo(center.x - r * 0.25f, center.y + r * 0.75f)
                lineTo(center.x + r, center.y - r * 0.7f)
            },
            ink, style = stroke,
        )
        BeatResult.EARLY, BeatResult.LATE -> {
            drawLine(ink, center, Offset(center.x, center.y - r), stroke.width, StrokeCap.Round)
            drawLine(ink, center, Offset(center.x + r * 0.8f, center.y), stroke.width, StrokeCap.Round)
        }
        else -> {
            drawLine(ink, Offset(center.x - r, center.y - r), Offset(center.x + r, center.y + r), stroke.width, StrokeCap.Round)
            drawLine(ink, Offset(center.x + r, center.y - r), Offset(center.x - r, center.y + r), stroke.width, StrokeCap.Round)
        }
    }
}

/** Text on a result colour: dark on orange, teal and yellow, white on red (WCAG 1.4.3, 4.5:1). */
fun inkOn(result: BeatResult): Color =
    if (result == BeatResult.WRONG_CHORD || result == BeatResult.MISSED) FretboardColors.onFinger else FretboardColors.onLight

/** The colour of a result: teal right, yellow early or late, red wrong or missed, orange still to come. */
fun resultColor(result: BeatResult): Color = when (result) {
    BeatResult.PENDING -> FretboardColors.toPlay
    BeatResult.RIGHT -> FretboardColors.correct
    BeatResult.EARLY, BeatResult.LATE -> FretboardColors.almost
    BeatResult.WRONG_CHORD, BeatResult.MISSED -> FretboardColors.wrong
}

/** Where the line is, as a part of the width from the left. */
private const val HIT_LINE = 0.2f

/** How long an item takes from the right edge to the line. */
private const val SECONDS_ON_SCREEN = 3.5

/** A judged item stays this long after its result, then fades in [FADE_SECONDS]. */
private const val FADE_AFTER = 0.35
private const val FADE_SECONDS = 0.35
private const val BURST_SECONDS = 0.45
private const val JUDGE_SECONDS = 0.8
