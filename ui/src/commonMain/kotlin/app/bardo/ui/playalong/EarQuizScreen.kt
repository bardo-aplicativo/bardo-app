package app.bardo.ui.playalong

import app.bardo.ui.practice.defaultBests
import app.bardo.ui.components.rememberButtonFocus
import app.bardo.ui.components.focusRing
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.bardo.domain.Chord
import app.bardo.tutoring.lesson.EarQuiz
import app.bardo.tutoring.rhythm.BeatResult
import app.bardo.ui.audio.GuitarSamples
import app.bardo.ui.audio.ReferenceTrack
import app.bardo.ui.audio.rememberSoundPlayer
import app.bardo.ui.chords.ChordBox
import androidx.compose.ui.input.key.Key
import app.bardo.ui.components.BackArrowButton
import app.bardo.ui.components.keyShortcuts
import app.bardo.ui.components.optionIndex
import app.bardo.ui.platform.hasKeyboard
import app.bardo.ui.components.pressScale
import app.bardo.ui.platform.PlatformBackHandler
import app.bardo.ui.practice.PassStatTiles
import app.bardo.ui.practice.PlayAlongProgress
import app.bardo.ui.practice.TomHead
import app.bardo.ui.practice.TomMood
import app.bardo.ui.practice.chordName
import app.bardo.ui.practice.inkOn
import app.bardo.ui.practice.resultColor
import app.bardo.ui.practice.resultMark
import app.bardo.ui.resources.*
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/**
 * "Qual acorde tocou?" (2026-12-17, a lesson variation): the app plays a chord with its own guitar sound
 * and the student taps its chart. Then a strip says if it was right, with the answer, and "Continuar".
 * No microphone and no BKT ([EarQuiz]). Theme colours only (CLAUDE.md, section 6).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EarQuizScreen(onExit: () -> Unit) {
    PlatformBackHandler(enabled = true, onBack = onExit)
    val colors = MaterialTheme.colorScheme
    var game by remember { mutableIntStateOf(0) }
    // Chords the student already played first (2026-12-18, EarQuiz.familiarPool).
    val rounds = remember(game) { EarQuiz.rounds(EarQuiz.familiarPool(defaultBests())) }
    val results = remember(game) { mutableStateListOf<BeatResult>() }
    val mixes = remember(game) { mutableStateListOf<EarQuiz.Mix>() }
    var index by remember(game) { mutableIntStateOf(0) }
    var chosen by remember(game, index) { mutableStateOf<Chord?>(null) }
    val player = rememberSoundPlayer()
    val finished = index >= rounds.size
    val round = rounds.getOrNull(index)
    // Each new round plays its chord once by itself.
    LaunchedEffect(game, index) {
        GuitarSamples.load()
        round?.let { player.play(ReferenceTrack.chord(it.answer)) }
    }

    val keyboard = hasKeyboard()
    fun pick(option: Chord) {
        val answer = round?.answer ?: return
        if (chosen != null) return
        chosen = option
        results += if (option.id == answer.id) BeatResult.RIGHT else BeatResult.WRONG_CHORD
        if (option.id != answer.id) mixes += EarQuiz.Mix(played = answer, picked = option)
    }
    fun next() {
        player.stop()
        index++
    }
    // Keys (2026-12-18): 1 to 4 pick a chart, Enter goes on, R plays the chord again.
    val keys = Modifier.keyShortcuts(focusKey = game to index) { key ->
        val current = round ?: return@keyShortcuts false
        val option = key.optionIndex()?.let { current.options.getOrNull(it) }
        when {
            option != null && chosen == null -> { pick(option); true }
            (key == Key.Enter || key == Key.NumPadEnter) && chosen != null -> { next(); true }
            key == Key.R -> { player.play(ReferenceTrack.chord(current.answer)); true }
            else -> false
        }
    }
    Surface(Modifier.fillMaxSize(), color = colors.tertiary, contentColor = colors.onTertiary) {
        Column(
            Modifier.fillMaxSize().then(keys).safeDrawingPadding().verticalScroll(rememberScrollState())
                .wrapContentWidth(Alignment.CenterHorizontally).widthIn(max = 900.dp).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // The round pill goes under the title on a narrow phone, instead of squeezing it into three lines (2026-12-18).
            FlowRow(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(6.dp),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    BackArrowButton(onClick = onExit)
                    Text(
                        stringResource(Res.string.ear_quiz_title),
                        style = MaterialTheme.typography.headlineSmall,
                        color = colors.inverseOnSurface,
                        modifier = Modifier.padding(start = 12.dp),
                    )
                }
                if (!finished) {
                    Text(
                        stringResource(Res.string.ear_quiz_round, index + 1, rounds.size),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.onSurface,
                        modifier = Modifier.background(colors.surface, RoundedCornerShape(50)).padding(horizontal = 14.dp, vertical = 6.dp),
                    )
                }
            }
            PlayAlongProgress(results.size / rounds.size.toFloat(), stringResource(Res.string.ear_quiz_round, minOf(index + 1, rounds.size), rounds.size))
            if (round == null) {
                Summary(results, EarQuiz.mostConfused(mixes), onListen = { player.play(ReferenceTrack.chord(it)) }, onPlayAgain = { game++ }, onExit = onExit)
            } else {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    val mood = when {
                        chosen == null -> TomMood.CALM
                        chosen?.id == round.answer.id -> TomMood.HAPPY
                        else -> TomMood.CONFUSED
                    }
                    TomHead(mood, Modifier.size(72.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(stringResource(Res.string.ear_quiz_ask), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        val againFocus = rememberButtonFocus(colors.secondary)
                        OutlinedButton(onClick = { player.play(ReferenceTrack.chord(round.answer)) }, modifier = againFocus.modifier, interactionSource = againFocus.source) {
                            Icon(painterResource(Res.drawable.ic_replay), contentDescription = null, tint = colors.onTertiary, modifier = Modifier.size(20.dp))
                            Text(stringResource(Res.string.ear_quiz_listen_again), color = colors.onTertiary, modifier = Modifier.padding(start = 8.dp))
                        }
                    }
                }
                // On a computer or tablet the four charts grow, so they read from further away (2026-12-18).
                BoxWithConstraints(Modifier.fillMaxWidth()) {
                val large = maxWidth >= LARGE_OPTIONS_WIDTH
                // On a small phone (320 dp) two cards still fit side by side, so the four charts show in two rows (2026-12-22).
                val small = maxWidth < 312.dp
                FlowRow(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    round.options.forEachIndexed { number, option ->
                        val state = when {
                            chosen == null -> null
                            option.id == round.answer.id -> BeatResult.RIGHT
                            option.id == chosen?.id -> BeatResult.WRONG_CHORD
                            else -> null
                        }
                        OptionCard(option, state, enabled = chosen == null, keyNumber = if (keyboard) number + 1 else null, large = large, small = small) { pick(option) }
                    }
                }
                }
                if (keyboard && chosen == null) {
                    Text(stringResource(Res.string.ear_quiz_keys_hint), style = MaterialTheme.typography.bodyMedium, color = colors.inverseOnSurface)
                }
                chosen?.let { picked ->
                    AnswerStrip(right = picked.id == round.answer.id, answer = chordName(round.answer), onContinue = ::next)
                }
            }
        }
    }
}

@Composable
private fun OptionCard(chord: Chord, state: BeatResult?, enabled: Boolean, keyNumber: Int?, large: Boolean = false, small: Boolean = false, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val press = remember { MutableInteractionSource() }
    val name = chordName(chord)
    val description = stringResource(Res.string.ear_quiz_option, chord.symbol, name)
    val edge = state?.let { resultColor(it) } ?: colors.surface
    Column(
        Modifier
            .width(if (large) 200.dp else if (small) 136.dp else 150.dp)
            .pressScale(press)
            // Yellow ring over the card's edge while the keyboard is on it (WCAG 2.4.7).
            .focusRing(press, RoundedCornerShape(20.dp), colors.secondary)
            .clip(RoundedCornerShape(20.dp))
            .background(colors.surface)
            .border(4.dp, edge, RoundedCornerShape(20.dp))
            .clickable(enabled = enabled, interactionSource = press, indication = LocalIndication.current, role = Role.Button, onClick = onClick)
            .clearAndSetSemantics {
                contentDescription = description
                role = Role.Button
                selected = state != null
                if (enabled) onClick { onClick(); true }
            }
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        ChordBox(chord, if (large) Modifier.size(width = 136.dp, height = 148.dp) else if (small) Modifier.size(width = 88.dp, height = 96.dp) else Modifier.size(width = 96.dp, height = 104.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            // With a keyboard, the key that picks this chart, before its name.
            keyNumber?.let {
                Text(
                    "$it",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = colors.onTertiary,
                    modifier = Modifier.background(colors.tertiary, RoundedCornerShape(6.dp)).padding(horizontal = 7.dp, vertical = 1.dp),
                )
            }
            Text(chord.symbol, style = MaterialTheme.typography.headlineSmall, color = colors.onSurface)
            // The same marks as the play-along, beside the name so they never cover the chart (WCAG 1.4.1).
            state?.let { Canvas(Modifier.size(22.dp)) { drawResultMark(it) } }
        }
        Text(name, style = MaterialTheme.typography.labelMedium, color = colors.onSurface)
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawResultMark(result: BeatResult) =
    resultMark(center, size.minDimension / 2, result)

/** The strip at the bottom after an answer, as in game-like learning apps: right or not, the answer, "Continuar". */
@Composable
private fun AnswerStrip(right: Boolean, answer: String, onContinue: () -> Unit) {
    val result = if (right) BeatResult.RIGHT else BeatResult.WRONG_CHORD
    val ink = inkOn(result)
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(resultColor(result)).padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            stringResource(if (right) Res.string.ear_quiz_right else Res.string.ear_quiz_wrong, answer),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = ink,
            modifier = Modifier.weight(1f).semantics { liveRegion = LiveRegionMode.Polite },
        )
        val continueFocus = rememberButtonFocus(ink)
        Button(
            onClick = onContinue,
            modifier = continueFocus.modifier,
            interactionSource = continueFocus.source,
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer, contentColor = MaterialTheme.colorScheme.onTertiaryContainer),
        ) { Text(stringResource(Res.string.ear_quiz_continue), style = MaterialTheme.typography.titleMedium) }
    }
}

@Composable
private fun Summary(
    results: List<BeatResult>,
    confused: EarQuiz.Mix?,
    onListen: (Chord) -> Unit,
    onPlayAgain: () -> Unit,
    onExit: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val right = results.count { it == BeatResult.RIGHT }
    val passed = EarQuiz.passed(right, results.size)
    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        TomHead(if (passed) TomMood.HAPPY else TomMood.CONFUSED, Modifier.size(80.dp))
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(stringResource(if (passed) Res.string.lesson_complete_title else Res.string.lesson_complete_title_retry), style = MaterialTheme.typography.headlineMedium)
            Text(stringResource(Res.string.ear_quiz_summary, right, results.size), style = MaterialTheme.typography.titleMedium)
            PassStatTiles(results, xp = null)
            confused?.let { CompareChords(it, onListen) }
            Text(stringResource(Res.string.ear_quiz_not_in_bkt), style = MaterialTheme.typography.bodyMedium, color = colors.inverseOnSurface)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val againFocus = rememberButtonFocus(colors.onSecondary)
                val exitFocus = rememberButtonFocus(colors.secondary)
                Button(onClick = onPlayAgain, modifier = againFocus.modifier, interactionSource = againFocus.source, colors = ButtonDefaults.buttonColors(containerColor = colors.secondary, contentColor = colors.onSecondary)) {
                    Text(stringResource(Res.string.ear_quiz_play_again))
                }
                OutlinedButton(onClick = onExit, modifier = exitFocus.modifier, interactionSource = exitFocus.source) { Text(stringResource(Res.string.play_along_back_to_list), color = colors.onTertiary) }
            }
        }
    }
}

/**
 * The mix-up of the quiz, to hear the two chords side by side (2026-12-18, [EarQuiz.mostConfused]):
 * comparing them is how the ear learns the difference.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CompareChords(mix: EarQuiz.Mix, onListen: (Chord) -> Unit) {
    val colors = MaterialTheme.colorScheme
    Column(
        Modifier.clip(RoundedCornerShape(20.dp)).background(colors.surface).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            stringResource(Res.string.ear_quiz_confused, chordName(mix.played), chordName(mix.picked)),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = colors.onSurface,
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(mix.played, mix.picked).forEach { chord ->
                // The screen reader hears the full name ("Ouvir Lá menor"), the screen shows the symbol.
                val spoken = stringResource(Res.string.ear_quiz_listen_chord, chordName(chord))
                val listenFocus = rememberButtonFocus(colors.onSurface)
                OutlinedButton(onClick = { onListen(chord) }, interactionSource = listenFocus.source, modifier = listenFocus.modifier.clearAndSetSemantics {
                    contentDescription = spoken
                    role = Role.Button
                    onClick { onListen(chord); true }
                }) {
                    ChordBox(chord, Modifier.size(width = 32.dp, height = 36.dp))
                    Text(
                        stringResource(Res.string.ear_quiz_listen_chord, chord.symbol),
                        color = colors.onSurface,
                        modifier = Modifier.padding(start = 8.dp),
                    )
                }
            }
        }
    }
}

/** From this width the four answer cards are drawn bigger: 4 × 200 dp plus the gaps. */
private val LARGE_OPTIONS_WIDTH = 850.dp
