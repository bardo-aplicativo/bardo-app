package app.bardo.ui.chords

import androidx.compose.foundation.Canvas
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import app.bardo.domain.Chord
import app.bardo.domain.StringTarget
import app.bardo.ui.theme.FretboardColors

/**
 * The usual chord chart, upright: the 6th string on the left, the nut on top, the first frets below,
 * a dot with the finger number on each pressed fret, "o" over an open string and "x" over a muted one
 * (the same legend as lesson 2, CLAUDE.md, section 11). Decoration only: the card around it says the
 * chord in words for TalkBack. Theme colours only (section 6).
 */
@Composable
fun ChordBox(chord: Chord, modifier: Modifier = Modifier, frets: Int = FRETS) {
    val ink = MaterialTheme.colorScheme.onSurface
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val measurer = rememberTextMeasurer()
    Canvas(modifier) {
        val top = size.height * 0.20f
        val side = size.width * 0.10f
        val gap = (size.width - 2 * side) / 5f
        val fretGap = (size.height - top - size.height * 0.04f) / frets
        val line = size.minDimension * 0.018f
        // Strings and frets.
        for (s in 0 until 6) {
            val x = side + s * gap
            drawLine(ink, Offset(x, top), Offset(x, top + frets * fretGap), line)
        }
        for (f in 1..frets) {
            val y = top + f * fretGap
            drawLine(ink, Offset(side, y), Offset(side + 5 * gap, y), line)
        }
        // The nut, thicker.
        drawLine(ink, Offset(side - line, top), Offset(side + 5 * gap + line, top), line * 3.5f, StrokeCap.Round)
        val radius = minOf(gap, fretGap) * 0.40f
        val mark = top * 0.26f
        // The finger number grows with the dot, so small charts stay readable and never overflow it.
        val fingerStyle = TextStyle(color = FretboardColors.onFinger, fontSize = (radius * 1.45f).toSp(), fontWeight = FontWeight.Bold)
        chord.strings.forEachIndexed { s, target ->
            val x = side + s * gap
            val markY = top * 0.42f
            when (target) {
                is StringTarget.Muted -> {
                    drawLine(muted, Offset(x - mark, markY - mark), Offset(x + mark, markY + mark), line * 1.4f, StrokeCap.Round)
                    drawLine(muted, Offset(x - mark, markY + mark), Offset(x + mark, markY - mark), line * 1.4f, StrokeCap.Round)
                }
                is StringTarget.Play -> if (target.fret == 0) {
                    drawCircle(ink, mark, Offset(x, markY), style = Stroke(line * 1.4f))
                } else if (target.fret <= frets) {
                    val center = Offset(x, top + (target.fret - 0.5f) * fretGap)
                    drawCircle(FretboardColors.fingerBorder, radius + line, center)
                    drawCircle(FretboardColors.finger, radius, center)
                    target.finger?.let { finger ->
                        val text = measurer.measure(finger.toString(), fingerStyle)
                        drawText(text, topLeft = center - Offset(text.size.width / 2f, text.size.height / 2f))
                    }
                }
            }
        }
    }
}

/** Open chords fit in the first 3 frets (the drawn neck shows the same, section 11). */
private const val FRETS = 3
