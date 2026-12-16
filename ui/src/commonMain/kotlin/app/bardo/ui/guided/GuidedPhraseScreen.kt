package app.bardo.ui.guided

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import app.bardo.domain.melody.MelodyNote
import app.bardo.domain.melody.Technique
import app.bardo.tutoring.guided.GuidedPhrase
import app.bardo.tutoring.guided.GuidedPhraseState
import app.bardo.tutoring.guided.GuidedPhraseState.Mode
import app.bardo.tutoring.guided.GuidedPhraseState.Status
import app.bardo.tutoring.guided.PhraseSpeed
import app.bardo.ui.components.BackArrowButton
import app.bardo.ui.platform.micDeniedMessage
import app.bardo.ui.resources.*
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * "Guitarra guiada": the free study of a phrase (CLAUDE.md, section 18). On top, the target note, its
 * frequency and the written melody; then the neck and the tablature, the 1st string on top; then the
 * controls of the mode. Decides nothing: everything comes from [state] ([GuidedPhraseViewModel]).
 *
 * Text that changes only on events (the line under the drawings) is announced by screen readers; the
 * pitch heard while practicing changes many times a second, so it is shown, never announced.
 */
@Composable
fun GuidedPhraseScreen(
    phrase: GuidedPhrase,
    state: GuidedPhraseState,
    hasMic: Boolean,
    micDenied: Boolean,
    onBack: () -> Unit,
    onMode: (Mode) -> Unit,
    onTogglePlay: () -> Unit,
    onRestart: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onToggleRepeat: () -> Unit,
    onSpeed: (PhraseSpeed) -> Unit,
    onStartPractice: () -> Unit,
    onStopPractice: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val melody = phrase.melody
    val note = melody.notes[state.index]
    val next = melody.notes.getOrNull(state.index + 1)
    val spokenNow = spoken(note)
    val spokenNext = next?.let { spoken(it) }
    val bar = stringResource(Res.string.phrase_bar, melody.barOf(state.index), melody.bars, chordText(note.chordSymbol))

    Surface(Modifier.fillMaxSize(), color = colors.tertiary, contentColor = colors.onTertiary) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BackArrowButton(onBack)
                Column {
                    Text(stringResource(Res.string.phrase_title), style = MaterialTheme.typography.labelLarge, color = colors.inverseOnSurface)
                    Text(
                        stringResource(Res.string.phrase_a_major),
                        style = MaterialTheme.typography.headlineSmall,
                        modifier = Modifier.semantics { heading() },
                    )
                    Text(
                        stringResource(Res.string.phrase_info, melody.bars, melody.beatsPerBar, melody.beatsPerMinute),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
            ModeChooser(state.mode, onMode)

            TargetPanel(phrase, state, note, spokenNow)

            GuidedPhraseVisual(
                melody = melody,
                beat = state.beat,
                index = state.index,
                fretboardDescription = if (spokenNext != null) stringResource(Res.string.phrase_fretboard_description_next, spokenNow, spokenNext)
                else stringResource(Res.string.phrase_fretboard_description, spokenNow),
                tabDescription = stringResource(Res.string.phrase_tab_description, bar, spokenNow),
            )
            Text(stringResource(tip(note.technique)), style = MaterialTheme.typography.bodyLarge)

            Text(
                statusText(state, melody.notes),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )

            when (state.mode) {
                Mode.LISTEN -> ListenControls(state, onTogglePlay, onRestart, onPrevious, onNext, onToggleRepeat, onSpeed)
                Mode.PRACTICE -> PracticeControls(state, hasMic, micDenied, onStartPractice, onStopPractice, onRestart, onPrevious, onNext)
            }
            Text(stringResource(Res.string.phrase_disclaimer), style = MaterialTheme.typography.bodySmall, color = colors.inverseOnSurface)
        }
    }
}

/** "Ouvir" and "Praticar", one of them chosen. */
@Composable
private fun ModeChooser(mode: Mode, onMode: (Mode) -> Unit) {
    val group = stringResource(Res.string.phrase_mode_group)
    Row(
        Modifier.semantics { contentDescription = group },
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        for ((m, label) in listOf(Mode.LISTEN to Res.string.phrase_mode_listen, Mode.PRACTICE to Res.string.phrase_mode_practice)) {
            val selectedModifier = Modifier.semantics {
                selected = m == mode
                role = Role.Tab
            }
            if (m == mode) {
                Button(onClick = { onMode(m) }, colors = yellow(), modifier = selectedModifier) { Text(stringResource(label)) }
            } else {
                OutlinedButton(onClick = { onMode(m) }, modifier = selectedModifier) {
                    Text(stringResource(label), color = MaterialTheme.colorScheme.onTertiary)
                }
            }
        }
    }
}

/**
 * The target note, its frequency, where it is played and the written melody; side by side when there is
 * room. The texts are read before [BoxWithConstraints]: in the browser, a text whose string is first
 * loaded inside it never appeared (seen on 2026-12-14 with Compose Multiplatform 1.11.1).
 */
@Composable
private fun TargetPanel(phrase: GuidedPhrase, state: GuidedPhraseState, note: MelodyNote, spokenNow: String) {
    val melody = phrase.melody
    val target = TargetTexts(
        title = stringResource(Res.string.phrase_target),
        name = stringResource(Res.string.phrase_note_name, label(note), solfege(note)),
        frequency = stringResource(Res.string.phrase_frequency, decimal(note.frequencyHz)),
        technique = stringResource(technique(note.technique)),
        position = stringResource(Res.string.phrase_position, note.string.number, note.fret),
        bar = stringResource(Res.string.phrase_bar, melody.barOf(state.index), melody.bars, chordText(note.chordSymbol)),
    )
    val contour = stringResource(Res.string.phrase_contour_description, state.index + 1, melody.notes.size, spokenNow)
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        if (maxWidth >= 560.dp) {
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                TargetNote(target)
                MelodyContour(melody, state.beat, state.index, contour, Modifier.weight(1f))
                NotePlace(target)
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                    TargetNote(target)
                    NotePlace(target)
                }
                MelodyContour(melody, state.beat, state.index, contour, Modifier.fillMaxWidth())
            }
        }
    }
}

private class TargetTexts(
    val title: String,
    val name: String,
    val frequency: String,
    val technique: String,
    val position: String,
    val bar: String,
)

/** "Alvo", the note ("A3 · Lá") and its frequency. */
@Composable
private fun TargetNote(texts: TargetTexts) {
    Column {
        Text(texts.title, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.inverseOnSurface)
        Text(texts.name, style = MaterialTheme.typography.headlineMedium)
        Text(texts.frequency, style = MaterialTheme.typography.titleMedium)
    }
}

/** The technique, the string and fret, and the bar with its chord. */
@Composable
private fun NotePlace(texts: TargetTexts) {
    Column {
        Text(texts.technique, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.secondary)
        Text(texts.position, style = MaterialTheme.typography.bodyLarge)
        Text(texts.bar, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun ListenControls(
    state: GuidedPhraseState,
    onTogglePlay: () -> Unit,
    onRestart: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onToggleRepeat: () -> Unit,
    onSpeed: (PhraseSpeed) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(onClick = onTogglePlay, enabled = state.mediaReady, colors = yellow()) {
            Text(stringResource(if (state.playing) Res.string.phrase_pause else Res.string.phrase_play))
        }
        NoteButtons(onRestart, onPrevious, onNext)
        val repeatState = stringResource(if (state.repeat) Res.string.phrase_repeat_on else Res.string.phrase_repeat_off)
        val repeatModifier = Modifier.semantics {
            stateDescription = repeatState
            selected = state.repeat
        }
        if (state.repeat) {
            Button(onClick = onToggleRepeat, colors = yellow(), modifier = repeatModifier) { Text(stringResource(Res.string.phrase_repeat)) }
        } else {
            OutlinedButton(onClick = onToggleRepeat, modifier = repeatModifier) { Text(stringResource(Res.string.phrase_repeat), color = colors.onTertiary) }
        }
    }
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        Text(stringResource(Res.string.phrase_speed), style = MaterialTheme.typography.labelLarge)
        PhraseSpeed.entries.forEach { speed ->
            val label = stringResource(Res.string.phrase_speed_option, speedLabel(speed))
            val description = stringResource(Res.string.phrase_speed_description, speedLabel(speed))
            val modifier = Modifier.semantics {
                contentDescription = description
                selected = speed == state.speed
            }
            if (speed == state.speed) {
                Button(onClick = { onSpeed(speed) }, colors = yellow(), modifier = modifier) { Text(label) }
            } else {
                OutlinedButton(onClick = { onSpeed(speed) }, modifier = modifier) { Text(label, color = colors.onTertiary) }
            }
        }
    }
}

@Composable
private fun PracticeControls(
    state: GuidedPhraseState,
    hasMic: Boolean,
    micDenied: Boolean,
    onStartPractice: () -> Unit,
    onStopPractice: () -> Unit,
    onRestart: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
) {
    if (state.practicing) {
        // Shown, not announced: it changes with every reading. The line is kept while practicing so
        // the buttons below never move under the finger.
        Text(state.heard?.let { heardText(it) } ?: stringResource(Res.string.phrase_heard_none), style = MaterialTheme.typography.bodyLarge)
    }
    if (!hasMic) {
        Text(
            stringResource(if (micDenied) micDeniedMessage else Res.string.phrase_mic_needed),
            style = MaterialTheme.typography.bodyLarge,
        )
    }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (state.practicing) {
            Button(onClick = onStopPractice, colors = yellow()) { Text(stringResource(Res.string.phrase_practice_stop)) }
        } else {
            Button(onClick = onStartPractice, colors = yellow()) { Text(stringResource(Res.string.phrase_practice_start)) }
        }
        NoteButtons(onRestart, onPrevious, onNext)
    }
}

@Composable
private fun NoteButtons(onRestart: () -> Unit, onPrevious: () -> Unit, onNext: () -> Unit) {
    val color = MaterialTheme.colorScheme.onTertiary
    OutlinedButton(onClick = onRestart) { Text(stringResource(Res.string.phrase_restart), color = color) }
    OutlinedButton(onClick = onPrevious) { Text(stringResource(Res.string.phrase_previous), color = color) }
    OutlinedButton(onClick = onNext) { Text(stringResource(Res.string.phrase_next_note), color = color) }
}

@Composable
private fun statusText(state: GuidedPhraseState, notes: List<MelodyNote>): String {
    val now = notes[state.index]
    return when (state.status) {
        Status.LOADING -> stringResource(Res.string.phrase_status_loading)
        Status.LISTEN_READY -> stringResource(Res.string.phrase_status_listen_ready)
        Status.MEDIA_UNAVAILABLE -> stringResource(Res.string.phrase_status_media_unavailable)
        Status.PLAYING -> stringResource(Res.string.phrase_status_playing)
        Status.PAUSED -> stringResource(Res.string.phrase_status_paused)
        Status.NOTE_SELECTED -> stringResource(Res.string.phrase_status_note_selected, spoken(now))
        Status.LISTEN_FINISHED -> stringResource(Res.string.phrase_status_listen_finished)
        Status.MEDIA_ENDED_EARLY -> stringResource(Res.string.phrase_status_media_ended_early)
        Status.PRACTICE_READY -> stringResource(Res.string.phrase_status_practice_ready)
        Status.PRACTICE_WAITING -> stringResource(Res.string.phrase_status_practice_waiting, spoken(now))
        Status.PRACTICE_NOTE_RIGHT -> stringResource(Res.string.phrase_status_practice_note_right, spoken(now))
        Status.PRACTICE_PAUSED -> stringResource(Res.string.phrase_status_practice_paused)
        Status.PRACTICE_FINISHED -> stringResource(Res.string.phrase_status_practice_finished)
        Status.MIC_STOPPED -> stringResource(Res.string.phrase_status_mic_stopped)
    }
}

@Composable
private fun heardText(heard: GuidedPhraseState.Heard): String {
    val cents = heard.cents ?: return stringResource(Res.string.phrase_heard_unclear, decimal(heard.frequencyHz))
    val c = cents.roundToInt()
    val offset = when {
        abs(c) <= 5 -> stringResource(Res.string.phrase_heard_in_tune)
        c > 0 -> stringResource(Res.string.phrase_heard_cents_above, c)
        else -> stringResource(Res.string.phrase_heard_cents_below, -c)
    }
    return stringResource(Res.string.phrase_heard, offset, decimal(heard.frequencyHz))
}

/** "Dó sustenido (C#4), 2ª corda, casa 2, palhetada": a note as a sentence, also for screen readers. */
@Composable
internal fun spoken(note: MelodyNote): String = stringResource(
    Res.string.phrase_note_spoken,
    "${solfege(note).replace("#", " " + stringResource(Res.string.phrase_sharp))} (${label(note)})",
    note.string.number,
    note.fret,
    stringResource(technique(note.technique)).lowercase(),
)

// Sharps are written "#": the app's fonts have no "♯", and the browser has no font to fall back on.
internal fun label(note: MelodyNote): String = note.note.label
internal fun solfege(note: MelodyNote): String = note.note.solfege
internal fun chordText(symbol: String): String = symbol.replace("♯", "#")

/** 220.0 → "220,0" (one decimal, with a comma). */
internal fun decimal(value: Double): String {
    val tenths = (value * 10).roundToInt()
    return "${tenths / 10},${abs(tenths % 10)}"
}

/** 0.5 → "0,5"; 0.75 → "0,75"; 1 → "1". */
internal fun speedLabel(speed: PhraseSpeed): String = when (speed) {
    PhraseSpeed.HALF -> "0,5"
    PhraseSpeed.THREE_QUARTERS -> "0,75"
    PhraseSpeed.NORMAL -> "1"
}

internal fun technique(t: Technique): StringResource = when (t) {
    Technique.PICK -> Res.string.phrase_technique_pick
    Technique.HAMMER_ON -> Res.string.phrase_technique_hammer_on
    Technique.PULL_OFF -> Res.string.phrase_technique_pull_off
    Technique.SUSTAIN -> Res.string.phrase_technique_sustain
}

private fun tip(t: Technique): StringResource = when (t) {
    Technique.PICK -> Res.string.phrase_tip_pick
    Technique.HAMMER_ON -> Res.string.phrase_tip_hammer_on
    Technique.PULL_OFF -> Res.string.phrase_tip_pull_off
    Technique.SUSTAIN -> Res.string.phrase_tip_sustain
}

@Composable
private fun yellow() = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary, contentColor = MaterialTheme.colorScheme.onSecondary)
