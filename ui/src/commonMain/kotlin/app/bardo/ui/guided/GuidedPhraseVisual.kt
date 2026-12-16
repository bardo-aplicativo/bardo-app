package app.bardo.ui.guided

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.bardo.domain.melody.Melody
import app.bardo.domain.melody.MelodyNote
import app.bardo.domain.melody.Technique
import app.bardo.ui.resources.*
import app.bardo.ui.theme.FretboardColors
import org.jetbrains.compose.resources.stringResource

/**
 * The colors of the guided phrase, all from the theme: "Agora" is the yellow of the current string,
 * "A seguir" the teal of a right string, what was played the color of the frets.
 */
private object GuidedColors {
    val now: Color get() = FretboardColors.current
    val next: Color get() = FretboardColors.correct
    val dim: Color get() = FretboardColors.wire
    val board: Color get() = FretboardColors.wood
    val boardLine: Color get() = FretboardColors.fingerBorder
}

/** Grows with the font size the student chose, up to a limit, so the labels drawn inside still fit. */
@Composable
private fun scaled(height: Dp): Dp = height * LocalDensity.current.fontScale.coerceIn(1f, MAX_FONT_GROWTH)

/** Names of the strings from the 1st (top) to the 6th, as in tablature. */
private const val STRING_NAMES = "eBGDAE"

/**
 * The melody as written: a line per note, higher for higher notes. Played notes are teal, the rest
 * the color of the frets; a yellow dot marks [beat]. Read aloud only when focused, by note.
 */
@Composable
fun MelodyContour(melody: Melody, beat: Double, index: Int, description: String, modifier: Modifier = Modifier) {
    val background = MaterialTheme.colorScheme.tertiaryContainer
    Canvas(modifier.height(scaled(56.dp)).semantics { contentDescription = description }) {
        drawRoundRect(background, cornerRadius = CornerRadius(8.dp.toPx()))
        val low = melody.notes.minOf { it.note.midi }
        val high = maxOf(melody.notes.maxOf { it.note.midi }, low + 1)
        val pad = 6.dp.toPx()
        fun x(b: Double) = pad + ((size.width - 2 * pad) * b / melody.endBeat).toFloat()
        fun y(midi: Int) = size.height - pad - (midi - low) * (size.height - 2 * pad) / (high - low)
        for (bar in 0..melody.bars) {
            val bx = x((bar * melody.beatsPerBar).toDouble().coerceAtMost(melody.endBeat))
            drawLine(GuidedColors.dim.copy(alpha = 0.5f), Offset(bx, 2f), Offset(bx, size.height - 2f), 1.dp.toPx())
        }
        melody.notes.forEachIndexed { i, n ->
            val color = if (i <= index) GuidedColors.next else GuidedColors.dim
            val yy = y(n.note.midi)
            drawLine(color, Offset(x(n.beat), yy), Offset(x(n.endBeat), yy), 3.dp.toPx())
            if (i > 0) drawLine(color, Offset(x(n.beat), y(melody.notes[i - 1].note.midi)), Offset(x(n.beat), yy), 1.5.dp.toPx())
        }
        drawCircle(GuidedColors.now, 5.dp.toPx(), Offset(x(beat), y(melody.notes[index].note.midi)))
    }
}

/** "● Agora   ■ A seguir": the two shapes used on the neck and in the tablature. */
@Composable
fun NowNextLegend(modifier: Modifier = Modifier) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            Canvas(Modifier.size(14.dp).clearAndSetSemantics { }) { drawCircle(GuidedColors.now) }
            Text(stringResource(Res.string.phrase_now), style = MaterialTheme.typography.labelLarge)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            Canvas(Modifier.size(14.dp).clearAndSetSemantics { }) {
                drawRect(GuidedColors.next, style = Stroke(3.dp.toPx()))
            }
            Text(stringResource(Res.string.phrase_next), style = MaterialTheme.typography.labelLarge)
        }
    }
}

/**
 * The neck of the guitar, the 1st (thinnest) string on top and the head on the left: the current note
 * is a filled yellow circle, the next one a teal square, each with its fret number.
 */
@Composable
fun GuidedFretboard(melody: Melody, index: Int, description: String, modifier: Modifier = Modifier) {
    val measurer = rememberTextMeasurer()
    val onNow = MaterialTheme.colorScheme.onSecondary
    val labelColor = MaterialTheme.colorScheme.onTertiary
    val nextFill = MaterialTheme.colorScheme.tertiary
    val frets = maxOf(MIN_FRETS_SHOWN, melody.notes.maxOf { it.fret } + 1)
    val current = melody.notes[index]
    val next = melody.notes.getOrNull(index + 1)
    Canvas(modifier.fillMaxWidth().height(scaled(150.dp)).semantics { contentDescription = description }) {
        val labelStyle = TextStyle(color = labelColor, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        val left = 22.dp.toPx()
        val bottom = 20.dp.toPx()
        val top = 10.dp.toPx()
        val boardHeight = size.height - bottom
        drawRoundRect(GuidedColors.board, Offset(left, 0f), Size(size.width - left, boardHeight), CornerRadius(6.dp.toPx()))
        val dx = (size.width - left) / frets
        val gap = (boardHeight - 2 * top) / 5
        fun y(string: Int) = top + (string - 1) * gap
        fun x(fret: Int) = if (fret == 0) left + 6.dp.toPx() else left + (fret - 0.5f) * dx
        for (f in 1..frets) {
            val fx = left + f * dx
            drawLine(GuidedColors.dim, Offset(fx, 0f), Offset(fx, boardHeight), 2.dp.toPx())
            centered(measurer, f.toString(), labelStyle, Offset(x(f), size.height - bottom / 2))
            if (f in INLAY_FRETS) drawCircle(GuidedColors.boardLine, 4.dp.toPx(), Offset(x(f), (y(3) + y(4)) / 2))
        }
        drawLine(GuidedColors.dim, Offset(left, 0f), Offset(left, boardHeight), 5.dp.toPx())
        for (s in 1..6) {
            drawLine(GuidedColors.dim, Offset(left, y(s)), Offset(size.width, y(s)), (0.8f + s * 0.3f).dp.toPx())
            centered(measurer, STRING_NAMES[s - 1].toString(), labelStyle, Offset(left / 2, y(s)))
        }
        val r = minOf(gap * 0.48f, 12.dp.toPx())
        next?.let { n ->
            val c = Offset(x(n.fret), y(n.string.number))
            val half = r + 3.dp.toPx()
            drawRect(nextFill, Offset(c.x - half, c.y - half), Size(2 * half, 2 * half))
            drawRect(GuidedColors.next, Offset(c.x - half, c.y - half), Size(2 * half, 2 * half), style = Stroke(3.dp.toPx()))
            if (n.string != current.string || n.fret != current.fret) {
                centered(measurer, n.fret.toString(), labelStyle.copy(color = labelColor), c)
            }
        }
        val c = Offset(x(current.fret), y(current.string.number))
        drawCircle(GuidedColors.now, r, c)
        centered(measurer, current.fret.toString(), labelStyle.copy(color = onNow), c)
    }
}

/**
 * Six-line tablature, the 1st string on top, scrolling under a fixed yellow line at [beat]. Each note is
 * a box with its fret: filled yellow now, teal outline next, plain afterwards, faded once played. Slurs
 * (hammer-on "h", pull-off "p") are arcs; long notes have a line; chord symbols sit on top.
 */
@Composable
fun GuidedTab(melody: Melody, beat: Double, index: Int, description: String, modifier: Modifier = Modifier) {
    val measurer = rememberTextMeasurer()
    val onNow = MaterialTheme.colorScheme.onSecondary
    val nextFill = MaterialTheme.colorScheme.tertiary
    val onNext = MaterialTheme.colorScheme.onTertiary
    val text = MaterialTheme.colorScheme.onTertiaryContainer
    val background = MaterialTheme.colorScheme.tertiaryContainer
    Canvas(modifier.fillMaxWidth().height(scaled(176.dp)).semantics { contentDescription = description }) {
        val labelStyle = TextStyle(color = text, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        drawRoundRect(background, cornerRadius = CornerRadius(8.dp.toPx()))
        val left = 22.dp.toPx()
        val chordRow = 22.dp.toPx()
        val top = chordRow + 12.dp.toPx()
        val gap = (size.height - top - 12.dp.toPx()) / 5
        fun y(string: Int) = top + (string - 1) * gap
        val perBeat = minOf((size.width - left) / BEATS_ON_SCREEN, 120.dp.toPx())
        val cursor = left + (size.width - left) * CURSOR_AT
        fun x(b: Double) = cursor + ((b - beat) * perBeat).toFloat()
        for (s in 1..6) {
            drawLine(GuidedColors.dim, Offset(left, y(s)), Offset(size.width, y(s)), 1.dp.toPx())
            centered(measurer, STRING_NAMES[s - 1].toString(), labelStyle, Offset(left / 2, y(s)))
        }
        clipRect(left = left) {
            var b = 0
            while (b <= melody.endBeat) {
                val bx = x(b.toDouble())
                val bar = b % melody.beatsPerBar == 0
                drawLine(text.copy(alpha = if (bar) 0.6f else 0.15f), Offset(bx, chordRow), Offset(bx, size.height - 6.dp.toPx()), (if (bar) 2 else 1).dp.toPx())
                b++
            }
            drawLine(GuidedColors.now, Offset(cursor, chordRow - 2.dp.toPx()), Offset(cursor, size.height - 2.dp.toPx()), 2.dp.toPx())
            melody.notes.forEachIndexed { i, n ->
                val nx = x(n.beat)
                if (nx < -perBeat * 2 || nx > size.width + perBeat) return@forEachIndexed
                val ny = y(n.string.number)
                val color = when {
                    i == index -> GuidedColors.now
                    i == index + 1 -> GuidedColors.next
                    i < index -> GuidedColors.dim
                    else -> text
                }
                if (i == 0 || melody.notes[i - 1].chordSymbol != n.chordSymbol) {
                    centered(measurer, chordText(n.chordSymbol), labelStyle.copy(color = if (i <= index) GuidedColors.now else text), Offset(nx + 8.dp.toPx(), chordRow / 2))
                }
                if (n.beats >= 1.0) {
                    drawLine(color, Offset(nx, ny), Offset(x(n.endBeat) - 6.dp.toPx(), ny), 3.dp.toPx())
                }
                if (n.technique == Technique.HAMMER_ON || n.technique == Technique.PULL_OFF) {
                    slur(measurer, x(melody.notes[i - 1].beat), nx, ny - 10.dp.toPx(), color, if (n.technique == Technique.HAMMER_ON) "h" else "p", labelStyle)
                }
                noteBox(measurer, n, Offset(nx, ny), i == index, i == index + 1, color, onNow, nextFill, onNext, labelStyle)
            }
        }
    }
}

private fun DrawScope.noteBox(
    measurer: TextMeasurer,
    note: MelodyNote,
    center: Offset,
    isNow: Boolean,
    isNext: Boolean,
    color: Color,
    onNow: Color,
    nextFill: Color,
    onNext: Color,
    style: TextStyle,
) {
    val w = 22.dp.toPx()
    val h = 18.dp.toPx()
    val topLeft = Offset(center.x - w / 2, center.y - h / 2)
    val corner = CornerRadius(5.dp.toPx())
    when {
        isNow -> drawRoundRect(color, topLeft, Size(w, h), corner)
        isNext -> {
            drawRect(nextFill, topLeft, Size(w, h))
            drawRect(color, topLeft, Size(w, h), style = Stroke(2.5.dp.toPx()))
        }
        else -> drawRoundRect(GuidedColors.board, topLeft, Size(w, h), corner)
    }
    val textColor = when {
        isNow -> onNow
        isNext -> onNext
        else -> FretboardColors.onFinger.copy(alpha = if (color == GuidedColors.dim) 0.55f else 1f)
    }
    centered(measurer, note.fret.toString(), style.copy(color = textColor), center)
}

private fun DrawScope.slur(measurer: TextMeasurer, fromX: Float, toX: Float, y: Float, color: Color, label: String, style: TextStyle) {
    val path = Path().apply {
        moveTo(fromX + 4.dp.toPx(), y)
        quadraticTo((fromX + toX) / 2, y - 12.dp.toPx(), toX - 4.dp.toPx(), y)
    }
    drawPath(path, color, style = Stroke(1.5.dp.toPx()))
    centered(measurer, label, style.copy(color = color, fontSize = 11.sp), Offset((fromX + toX) / 2, y - 14.dp.toPx()))
}

private fun DrawScope.centered(measurer: TextMeasurer, text: String, style: TextStyle, center: Offset) {
    val layout = measurer.measure(text, style)
    drawText(layout, topLeft = Offset(center.x - layout.size.width / 2f, center.y - layout.size.height / 2f))
}

/** The neck always shows at least the first frets, with room for the highest one of the phrase. */
private const val MIN_FRETS_SHOWN = 6
private val INLAY_FRETS = setOf(3, 5, 7, 9)

/** How many beats fit in the tablature, and where the yellow line is (part of the width). */
private const val BEATS_ON_SCREEN = 4.6f
private const val CURSOR_AT = 0.24f

/** The drawings grow with the font up to this much (the labels inside are text too). */
private const val MAX_FONT_GROWTH = 1.6f

/** Shows the guided phrase's three drawings in a column. */
@Composable
fun GuidedPhraseVisual(
    melody: Melody,
    beat: Double,
    index: Int,
    fretboardDescription: String,
    tabDescription: String,
    modifier: Modifier = Modifier,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(Res.string.phrase_fretboard), style = MaterialTheme.typography.titleSmall)
        NowNextLegend()
        GuidedFretboard(melody, index, fretboardDescription)
        Text(stringResource(Res.string.phrase_tab), style = MaterialTheme.typography.titleSmall)
        GuidedTab(melody, beat, index, tabDescription)
    }
}
