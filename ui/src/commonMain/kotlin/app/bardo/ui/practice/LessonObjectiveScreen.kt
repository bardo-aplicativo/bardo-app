package app.bardo.ui.practice

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import app.bardo.ui.playalong.ListenChordChip
import app.bardo.ui.chords.ChordBox
import app.bardo.ui.chords.titleRes
import app.bardo.tutoring.lesson.ChordLessonCatalog
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.background
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.unit.dp
import app.bardo.ui.resources.*
import app.bardo.ui.components.AdaptivePanes
import app.bardo.ui.components.BackArrowButton
import app.bardo.ui.components.BardoPrimaryButton
import app.bardo.ui.components.isBigTextPhone
import app.bardo.ui.components.isNarrowWindow
import app.bardo.ui.components.isShortWindow
import app.bardo.ui.components.windowWidth
import app.bardo.ui.components.isWideWindow

/** Stage 1 of the guided lesson: what the student will do in this lesson. */
@Composable
fun LessonObjectiveScreen(onStart: () -> Unit, onExit: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    // Since 2026-12-18: on a phone lying down (short window), smaller figures and "Começar a aula" under
    // "Ouvir o acorde", so the next step shows without scrolling.
    val short = isShortWindow()
    // A computer or tablet (wide window, 700 dp or more, 2026-12-18): bigger Tom and chart, to fill the column.
    val big = !short && isWideWindow()
    // A small phone standing up (under 400 dp wide, 2026-12-22): "Começar a aula" right under "Ouvir o acorde",
    // before the list, so it shows without scrolling on a 320 × 568 screen.
    // Also with big system text on any phone standing up (WCAG 1.4.4, 2026-12-22).
    val narrow = !short && (isNarrowWindow() || isBigTextPhone())
    // A small phone lying down (under 720 dp wide, 2026-12-22): the left pane is too narrow for "Ouvir o acorde"
    // and "Começar a aula" side by side ("Começar" broke letter by letter at 568 × 320 and 640 × 360), so "Começar a aula"
    // opens the right pane instead.
    val startOnRight = short && windowWidth() < SHORT_SIDE_BY_SIDE_MIN_WIDTH
    Surface(Modifier.fillMaxSize(), color = colors.tertiary, contentColor = colors.onTertiary) {
        AdaptivePanes(
            modifier = Modifier.fillMaxSize().safeDrawingPadding().padding(16.dp),
            // On a computer (2026-12-22), in the middle of the window, not at the top with two thirds empty.
            centred = big,
            start = {
                LessonTitleRow(onExit)
                // Since 2026-12-18: the chord's chart beside the Tom and "Ouvir o acorde", so the student
                // sees and hears what the lesson is about before starting.
                val chord = LocalChordLesson.current.chord
                Row(
                    Modifier.align(Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                ) {
                    TomHead(TomMood.HAPPY, Modifier.size(if (short) 88.dp else if (big) 180.dp else 140.dp))
                    Box(
                        Modifier.background(colors.surface, RoundedCornerShape(20.dp)).padding(horizontal = 16.dp, vertical = 12.dp),
                        contentAlignment = Alignment.Center,
                    ) { ChordBox(chord, if (short) Modifier.size(width = 72.dp, height = 78.dp) else if (big) Modifier.size(width = 136.dp, height = 148.dp) else Modifier.size(width = 100.dp, height = 109.dp)) }
                }
                val listen = @Composable { modifier: Modifier ->
                    ListenChordChip(
                        chord,
                        label = stringResource(Res.string.guided_fingers_listen),
                        container = colors.tertiaryContainer,
                        ink = colors.onTertiaryContainer,
                        modifier = modifier,
                    )
                }
                if (short && !startOnRight) {
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        listen(Modifier)
                        BardoPrimaryButton(text = stringResource(Res.string.guided_objective_start), onClick = onStart, modifier = Modifier.weight(1f))
                    }
                } else if (startOnRight) {
                    listen(Modifier)
                } else {
                    listen(Modifier.align(Alignment.CenterHorizontally))
                    if (narrow) BardoPrimaryButton(text = stringResource(Res.string.guided_objective_start), onClick = onStart, modifier = Modifier.fillMaxWidth())
                }
            },
            end = {
                if (startOnRight) BardoPrimaryButton(text = stringResource(Res.string.guided_objective_start), onClick = onStart, modifier = Modifier.fillMaxWidth())
                // Since 2026-12-18 (ISO 9241-110, self-descriptiveness): where this lesson sits on its card.
                val lesson = LocalChordLesson.current
                ChordLessonCatalog.placeOnCard(lesson)?.let { (number, total) ->
                    Text(
                        stringResource(Res.string.guided_objective_place, number, total, stringResource(lesson.family.titleRes)),
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.onTertiaryContainer,
                        modifier = Modifier.background(colors.tertiaryContainer, RoundedCornerShape(50)).padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
                Text(stringResource(Res.string.guided_objective_title), style = MaterialTheme.typography.titleLarge, color = colors.inverseOnSurface)
                val chord = lesson.chord
                val fingers = chord.playOrder.mapNotNull { it.finger }.sorted()
                listOf(
                    stringResource(Res.string.guided_objective_item_see, chordName(chord), chord.symbol),
                    if (fingers.size == 1) stringResource(Res.string.guided_objective_item_finger, fingers[0].toString())
                    else stringResource(Res.string.guided_objective_item_fingers, fingers.dropLast(1).joinToString(", ") + stringResource(Res.string.practice_and) + fingers.last()),
                    stringResource(Res.string.guided_objective_item_strings),
                    stringResource(Res.string.guided_objective_item_play_along),
                ).forEach { BulletText(it) }
                if (!short && !narrow) BardoPrimaryButton(text = stringResource(Res.string.guided_objective_start), onClick = onStart, modifier = Modifier.widthIn(max = MAX_BUTTON_WIDTH))
            },
        )
    }
}

/** The back arrow and the chord's name ("Mi menor"), on top of the stages that do not have their own header. */
private val SHORT_SIDE_BY_SIDE_MIN_WIDTH = 720.dp

@Composable
internal fun LessonTitleRow(onExit: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        BackArrowButton(onClick = onExit)
        Text(
            chordName(LocalChordLesson.current.chord),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.inverseOnSurface,
            modifier = Modifier.padding(start = 12.dp),
        )
    }
}

@Composable
internal fun BulletText(text: String) {
    Row {
        Text("•", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.secondary, modifier = Modifier.padding(end = 8.dp))
        Text(text, style = MaterialTheme.typography.bodyLarge)
    }
}

/** On a computer or tablet the main button stops growing here, instead of stretching across the column (2026-12-18). */
private val MAX_BUTTON_WIDTH = 420.dp
