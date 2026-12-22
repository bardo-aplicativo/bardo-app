package app.bardo.ui.practice

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.widthIn
import app.bardo.ui.components.rememberButtonFocus
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import app.bardo.ui.chords.BandSteps
import app.bardo.ui.chords.ChordBox
import app.bardo.ui.chords.titleRes
import app.bardo.tutoring.lesson.ChordLessonCatalog
import app.bardo.ui.playalong.ListenChordChip
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.unit.dp
import app.bardo.ui.resources.*
import app.bardo.tutoring.MasteryLevel
import app.bardo.tutoring.lesson.ChordLesson
import app.bardo.tutoring.practice.PracticeStrings
import androidx.compose.runtime.remember
import app.bardo.ui.components.AdaptivePanes
import androidx.compose.foundation.layout.ColumnScope
import app.bardo.ui.components.isBigTextPhone
import app.bardo.ui.components.isNarrowWindow
import app.bardo.ui.components.isShortWindow
import app.bardo.ui.components.isWideWindow
import app.bardo.ui.components.BardoPrimaryButton
import app.bardo.ui.components.labelRes

/**
 * Stage 7 of the guided lesson: what the student learned, the band of the chord (never the number,
 * CLAUDE.md, section 5), "Repetir a aula" and "Continuar na trilha".
 *
 * @param level the band after the last attempt; null when there was no attempt or nobody is signed in.
 */
@Composable
fun LessonSummaryScreen(
    chordSymbol: String,
    level: MasteryLevel?,
    onRepeatLesson: () -> Unit,
    onContinue: () -> Unit,
    onExit: () -> Unit,
    nextLesson: ChordLesson? = null,
    onNextLesson: (ChordLesson) -> Unit = {},
) {
    val colors = MaterialTheme.colorScheme
    // A phone lying down (2026-12-18): smaller Tom and chart, and the buttons before the list, so the next
    // step shows without scrolling (ISO 9241-110, the task stays in view).
    val short = isShortWindow()
    // A computer or tablet (wide window, 700 dp or more, 2026-12-18): bigger Tom and chart, as on the objective stage.
    val big = !short && isWideWindow()
    // A small phone held upright (under 400 dp wide, 2026-12-22): the list pushed "Próxima aula" below the fold,
    // so the buttons come first there too.
    // Also with big system text on any phone standing up (WCAG 1.4.4, 2026-12-22).
    val buttonsFirst = short || isNarrowWindow() || isBigTextPhone()
    Surface(Modifier.fillMaxSize(), color = colors.tertiary, contentColor = colors.onTertiary) {
        AdaptivePanes(
            modifier = Modifier.fillMaxSize().safeDrawingPadding().padding(16.dp),
            // On a computer (2026-12-22), in the middle of the window, not at the top with two thirds empty.
            centred = big,
            start = {
                LessonTitleRow(onExit)
                // Since 2026-12-18: the chord's chart beside the Tom, with the band in three steps under it (the same
                // steps of the chord list, never the number, CLAUDE.md, section 5) and "Ouvir o acorde".
                val chord = LocalChordLesson.current.chord
                Row(
                    Modifier.align(Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                ) {
                    TomHead(TomMood.HAPPY, Modifier.size(if (short) 88.dp else if (big) 180.dp else 140.dp))
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            Modifier.background(colors.surface, RoundedCornerShape(20.dp)).padding(horizontal = 16.dp, vertical = 12.dp),
                            contentAlignment = Alignment.Center,
                        ) { ChordBox(chord, if (short) Modifier.size(width = 72.dp, height = 78.dp) else if (big) Modifier.size(width = 136.dp, height = 148.dp) else Modifier.size(width = 100.dp, height = 109.dp)) }
                        Box(Modifier.width(132.dp)) { BandSteps(level) }
                    }
                }
                ListenChordChip(
                    chord,
                    label = stringResource(Res.string.guided_fingers_listen),
                    container = colors.tertiaryContainer,
                    ink = colors.onTertiaryContainer,
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                )
            },
            end = {
                // Since 2026-12-18: the last lesson of a card says so, closing the card like the end of a unit.
                val lesson = LocalChordLesson.current
                ChordLessonCatalog.placeOnCard(lesson)?.takeIf { (number, total) -> number == total }?.let {
                    Text(
                        stringResource(Res.string.guided_summary_card_done, stringResource(lesson.family.titleRes)),
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.onSecondary,
                        modifier = Modifier.background(colors.secondary, RoundedCornerShape(50)).padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
                val name = chordName(LocalChordLesson.current.chord)
                val learned: @Composable ColumnScope.() -> Unit = {
                    Text(stringResource(Res.string.guided_summary_title), style = MaterialTheme.typography.titleLarge, color = colors.inverseOnSurface)
                    val chord = LocalChordLesson.current.chord
                    val strings = remember(chord) { PracticeStrings.of(chord) }
                    val fingers = strings.filter { !it.isOpen && it.finger != null }.sortedBy { it.finger }
                        .map { stringResource(Res.string.practice_place_finger_item, it.finger!!, it.stringNumber, it.fret) }
                    listOf(
                        stringResource(Res.string.guided_summary_item_fingers, name, fingers.joinToString(stringResource(Res.string.practice_and))),
                        stringResource(Res.string.guided_summary_item_strings, strings.size, strings.first().stringNumber),
                        stringResource(Res.string.guided_summary_item_feedback),
                        stringResource(Res.string.guided_summary_item_play_along),
                    ).forEach { BulletText(it) }
                }
                val actions: @Composable ColumnScope.() -> Unit = {
                    Text(
                        if (level != null) stringResource(Res.string.guided_summary_band, chordSymbol, stringResource(level.labelRes))
                        else stringResource(Res.string.guided_summary_no_attempt, name),
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.secondary,
                    )
                    // Since 2026-12-18: "Próxima aula: <acorde>" opens the next lesson of the same card right away
                    // (ChordLessonCatalog.lessonAfter); "Continuar na trilha" then becomes the outlined choice.
                    if (nextLesson != null) {
                        BardoPrimaryButton(
                            text = stringResource(Res.string.guided_summary_next_lesson, chordName(nextLesson.chord)),
                            onClick = { onNextLesson(nextLesson) },
                            modifier = Modifier.widthIn(max = MAX_BUTTON_WIDTH).align(Alignment.CenterHorizontally),
                        )
                        val ringFocus1 = rememberButtonFocus(MaterialTheme.colorScheme.secondary)
                        OutlinedButton(onClick = onContinue, interactionSource = ringFocus1.source, modifier = ringFocus1.modifier.then(Modifier.align(Alignment.CenterHorizontally))) {
                            Text(stringResource(Res.string.guided_summary_continue), color = colors.onTertiary)
                        }
                    } else {
                        BardoPrimaryButton(text = stringResource(Res.string.guided_summary_continue), onClick = onContinue, modifier = Modifier.widthIn(max = MAX_BUTTON_WIDTH).align(Alignment.CenterHorizontally))
                    }
                    val ringFocus2 = rememberButtonFocus(MaterialTheme.colorScheme.secondary)
                    OutlinedButton(onClick = onRepeatLesson, interactionSource = ringFocus2.source, modifier = ringFocus2.modifier.then(Modifier.align(Alignment.CenterHorizontally))) {
                        Text(stringResource(Res.string.guided_summary_repeat), color = colors.onTertiary)
                    }
                }
                if (buttonsFirst) { actions(); learned() } else { learned(); actions() }
            },
        )
    }
}

/** On a computer or tablet the main buttons stop growing here, instead of stretching across the column (2026-12-18). */
private val MAX_BUTTON_WIDTH = 420.dp
