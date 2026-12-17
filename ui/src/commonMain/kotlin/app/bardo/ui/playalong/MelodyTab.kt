package app.bardo.ui.playalong

import androidx.compose.foundation.Canvas
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import app.bardo.tutoring.rhythm.MelodyTrack
import app.bardo.ui.theme.FretboardColors

/**
 * The first notes of a melody drawn like the "Tocar junto" lane: six strings lying down, the 6th on
 * top, and each note a circle on its string with the fret number. Decoration only: the card says the
 * song's name for TalkBack. Theme colours only (CLAUDE.md, section 6).
 */
@Composable
fun MelodyTab(melody: MelodyTrack, modifier: Modifier = Modifier, notes: Int = 7) {
    val ink = MaterialTheme.colorScheme.onSurface
    val measurer = rememberTextMeasurer()
    val shown = melody.notes.take(notes)
    Canvas(modifier) {
        val gap = size.height / 6f
        val line = size.minDimension * 0.012f
        for (s in 0 until 6) {
            val y = gap * (s + 0.5f)
            drawLine(ink.copy(alpha = 0.55f), Offset(0f, y), Offset(size.width, y), line * (1.6f - s * 0.12f))
        }
        val step = size.width / (shown.size + 0.5f)
        val radius = gap * 0.46f
        val style = TextStyle(color = FretboardColors.onLight, fontSize = (radius * 1.45f).toSp(), fontWeight = FontWeight.Bold)
        shown.forEachIndexed { i, note ->
            val center = Offset(step * (i + 0.75f), gap * (note.target.string.ordinal + 0.5f))
            drawCircle(FretboardColors.fingerBorder, radius + line, center)
            drawCircle(FretboardColors.toPlay, radius, center)
            val text = measurer.measure(note.target.fret.toString(), style)
            drawText(text, topLeft = center - Offset(text.size.width / 2f, text.size.height / 2f))
        }
    }
}
