package app.bardo.ui.chords

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.ui.graphics.graphicsLayer
import app.bardo.tutoring.lesson.ChordLessonCatalog
import app.bardo.ui.components.WindingPath
import app.bardo.ui.components.isShortWindow
import app.bardo.ui.components.isLowWideWindow
import app.bardo.ui.platform.reduceMotion
import app.bardo.tutoring.gamification.PracticeEvent
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.draw.clip
import app.bardo.tutoring.MasteryLevel
import app.bardo.ui.practice.RecordStars
import app.bardo.ui.practice.defaultBests
import androidx.compose.runtime.produceState
import app.bardo.ui.components.pressScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.remember
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import app.bardo.tutoring.lesson.ChordFamily
import app.bardo.tutoring.lesson.ChordLesson
import app.bardo.ui.components.BackArrowButton
import app.bardo.ui.components.BardoLessonCard
import app.bardo.ui.components.MasteryBandLabel
import app.bardo.ui.components.labelRes
import app.bardo.ui.platform.PlatformBackHandler
import app.bardo.ui.practice.chordName
import app.bardo.ui.practice.TomMood
import app.bardo.ui.practice.TomSpeech
import app.bardo.ui.resources.*
import app.bardo.ui.audio.rememberSoundPlayer
import app.bardo.ui.playalong.ListenChordChip

/** The title of each chord card of the Home. */
val ChordFamily.titleRes: StringResource
    get() = when (this) {
        ChordFamily.MINOR -> Res.string.home_lesson_minor_chords
        ChordFamily.MAJOR -> Res.string.home_lesson_major_chords
        ChordFamily.SEVENTH -> Res.string.home_lesson_seventh_chords
    }

/** The chord lessons of a Home card ("Acordes menores"…), with the band of each (decided on 2026-12-15). */
@Composable
fun ChordListRoute(
    family: ChordFamily,
    onChord: (ChordLesson) -> Unit,
    onExit: () -> Unit,
    vm: ChordListViewModel = viewModel(key = "chords-$family", factory = ChordListViewModel.factory(family)),
) {
    LaunchedEffect(Unit) { vm.refresh() } // again on coming back from a lesson
    val items by vm.items.collectAsState()
    PlatformBackHandler(enabled = true, onBack = onExit)
    // The record of each chord's "Tocar junto", read again on coming back from a lesson.
    val bests by produceState(emptyMap<String, Int>(), items) { value = defaultBests() }
    ChordListScreen(family, items, onChord, onExit, bests)
}

/**
 * **Provisional** list, until the Figma screens of the chord lessons are in. Since 2026-12-17 each chord is
 * drawn like the lesson cards of the Home (Figma "Group 32", the team's element library): the dark rounded
 * card, a picture on top (here the chord chart), the title and, at the bottom, the band (never the number,
 * CLAUDE.md, section 5) and the record. Since 2026-12-17 the cards make a winding lesson path ([WindingPath]).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChordListScreen(
    family: ChordFamily,
    items: List<ChordListItem>,
    onChord: (ChordLesson) -> Unit,
    onExit: () -> Unit,
    bests: Map<String, Int> = emptyMap(),
) {
    val colors = MaterialTheme.colorScheme
    Surface(Modifier.fillMaxSize(), color = colors.tertiary, contentColor = colors.onTertiary) {
        Column(
            Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState())
                .wrapContentWidth(Alignment.CenterHorizontally).widthIn(max = 1100.dp).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // A phone lying down (2026-12-22): the Tom's balloon beside the title, not under it, so the first
            // card shows without scrolling on a 915 × 412 screen.
            val cheerBeside = isShortWindow() && items.isNotEmpty()
            Row(verticalAlignment = Alignment.CenterVertically) {
                BackArrowButton(onClick = onExit)
                Text(
                    stringResource(family.titleRes),
                    style = MaterialTheme.typography.headlineSmall,
                    color = colors.inverseOnSurface,
                    modifier = Modifier.padding(start = 12.dp, end = 16.dp),
                )
                if (cheerBeside) ChordListCheer(items, Modifier.weight(1f))
            }
            // On a phone lying down the intro hid the first card; the Tom's balloon says what to do (2026-12-18).
            if (!isShortWindow()) Text(stringResource(Res.string.chord_list_intro), style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            // A lesson path, as in game-like learning apps (asked by the team on 2026-12-17): the cards one
            // under the other, swinging from side to side, with "Comece aqui" on the first one never practised.
            val start = ChordLessonCatalog.nextToStart(items.map { it.level != null })
            if (items.isNotEmpty() && !cheerBeside) ChordListCheer(items, Modifier.align(Alignment.CenterHorizontally))
            // A phone lying down: lower, wider cards and a shorter gap, so a chord does not take the whole screen.
            val lowWide = isLowWideWindow()
            val short = isShortWindow() || lowWide
            val player = rememberSoundPlayer()
            val listen = stringResource(Res.string.chord_list_listen)
            BoxWithConstraints(Modifier.fillMaxWidth().widthIn(max = if (lowWide) STAIRCASE_MAX_WIDTH else PATH_MAX_WIDTH).align(Alignment.CenterHorizontally)) {
                // On a tablet or computer the cards grow a little, like the song path (2026-12-18).
                val cardWidth = minOf(if (short) COMPACT_CARD_WIDTH else if (maxWidth >= 700.dp) WIDE_CARD_WIDTH else MAX_CARD_WIDTH, maxWidth * 0.66f)
                val staircase = lowWide && maxWidth >= cardWidth * 3 + 80.dp
                WindingPath(
                    count = items.size,
                    done = { items[it].level != null },
                    doneColor = colors.secondary,
                    todoColor = colors.onTertiary.copy(alpha = 0.3f),
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    gap = if (short) 20.dp else 36.dp,
                    // A computer: the cards step down like a staircase, side by side, so more lessons fit (2026-12-19).
                    stagger = staircase,
                    maxSwing = if (staircase) cardWidth + 40.dp else 210.dp,
                ) { index ->
                    val item = items[index]
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        if (index == start) StartHereSign()
                        ChordCard(
                            item,
                            bests[PracticeEvent.chordSongId(listOf(item.lesson.chord.symbol))],
                            startHere = index == start,
                            onClick = { onChord(item.lesson) },
                            compact = short,
                            modifier = Modifier.width(cardWidth),
                        )
                        // Hear the chord before the lesson (2026-12-18), with the guitar of the play-along tracks.
                        ListenChordChip(
                            item.lesson.chord,
                            player,
                            label = listen,
                            container = colors.tertiaryContainer,
                            ink = colors.onTertiaryContainer,
                            modifier = Modifier.padding(top = 8.dp),
                        )
                    }
                }
            }
        }
    }
}

/** "Comece aqui", bobbing gently above the card, still when the student asked for less motion (WCAG 2.3.3). */
@Composable
internal fun StartHereSign(text: String? = null, spoken: Boolean = false) {
    val colors = MaterialTheme.colorScheme
    val still = reduceMotion()
    val bob by rememberInfiniteTransition(label = "start here").animateFloat(
        initialValue = 0f,
        targetValue = if (still) 0f else 1f,
        animationSpec = infiniteRepeatable(tween(700, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "bob",
    )
    Text(
        text ?: stringResource(Res.string.chord_list_start_here),
        style = MaterialTheme.typography.titleMedium,
        color = colors.onSecondary,
        modifier = Modifier
            .padding(bottom = 10.dp)
            .graphicsLayer { translationY = -6.dp.toPx() * bob }
            .clip(RoundedCornerShape(14.dp))
            .background(colors.secondary)
            .padding(horizontal = 14.dp, vertical = 6.dp)
            .then(if (spoken) Modifier else Modifier.clearAndSetSemantics { }), // otherwise the card says it
    )
}

private val MAX_CARD_WIDTH = 220.dp
private val COMPACT_CARD_WIDTH = 260.dp
private val WIDE_CARD_WIDTH = 280.dp
private val PATH_MAX_WIDTH = 760.dp
private val STAIRCASE_MAX_WIDTH = 900.dp

@Composable
private fun ChordCard(item: ChordListItem, best: Int?, startHere: Boolean, onClick: () -> Unit, compact: Boolean = false, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val name = chordName(item.lesson.chord)
    val band = item.level?.let { stringResource(it.labelRes) } ?: stringResource(Res.string.chord_list_not_started)
    val open = stringResource(Res.string.chord_list_open, name)
    val record = best?.let { ". " + stringResource(Res.string.reward_best, it) } ?: ""
    val here = if (startHere) stringResource(Res.string.chord_list_start_here) + ". " else ""
    // The lesson's number on its card (2026-12-18, like the numbered steps of a lesson path): "1", "2"…
    val place = ChordLessonCatalog.placeOnCard(item.lesson)
    val placeSpoken = place?.let { (n, total) -> stringResource(Res.string.chord_list_place, n, total) + ". " } ?: ""
    val description = here + placeSpoken + stringResource(Res.string.chord_list_card_description, item.lesson.chord.symbol, name, band) + record
    BardoLessonCard(
        title = item.lesson.chord.symbol,
        subtitle = name,
        description = description,
        clickLabel = open,
        onClick = onClick,
        modifier = modifier,
        compact = compact,
        picture = {
            val box = if (compact) Modifier.padding(vertical = 6.dp).size(width = 72.dp, height = 78.dp)
            else Modifier.padding(top = 14.dp, bottom = 8.dp).size(width = 100.dp, height = 109.dp)
            ChordBox(item.lesson.chord, box)
            place?.let { (n, _) ->
                Box(
                    Modifier.align(Alignment.TopStart).padding(10.dp).size(32.dp).background(colors.tertiaryContainer, RoundedCornerShape(16.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("$n", style = MaterialTheme.typography.titleMedium, color = colors.onTertiaryContainer)
                }
            }
        },
    ) {
        BandSteps(item.level)
        Row(verticalAlignment = Alignment.CenterVertically) {
            // Two lines with big system text (WCAG 1.4.4): one line cut "Ainda não praticado" to "Ainda não".
            Text(band, style = MaterialTheme.typography.labelMedium, color = colors.onTertiaryContainer, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            best?.let { RecordStars(it, ink = colors.onTertiaryContainer, emptyStar = colors.onTertiaryContainer.copy(alpha = 0.45f)) }
        }
    }
}

/** The band as three steps (one per band, CLAUDE.md, section 5), in the yellow of the Home stars; none before practising. */
@Composable
internal fun BandSteps(level: MasteryLevel?) {
    val filled = when (level) {
        null -> 0
        MasteryLevel.NOT_MASTERED -> 1
        MasteryLevel.LEARNING -> 2
        MasteryLevel.MASTERED -> 3
    }
    val colors = MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        repeat(3) { step ->
            Box(
                Modifier.weight(1f).height(6.dp).clip(RoundedCornerShape(3.dp))
                    .background(if (step < filled) colors.secondary else colors.onTertiaryContainer.copy(alpha = 0.25f)),
            )
        }
    }
}

/** The Tom on top of the path (2026-12-18), cheering by the bands of the chords ([ChordLessonCatalog.cheer]). */
@Composable
private fun ChordListCheer(items: List<ChordListItem>, modifier: Modifier) {
    val cheer = ChordLessonCatalog.cheer(items.map { it.level })
    val line = when (cheer) {
        is ChordLessonCatalog.Cheer.Start -> stringResource(Res.string.chord_list_cheer_start, chordName(items[cheer.index].lesson.chord))
        is ChordLessonCatalog.Cheer.TryNext -> stringResource(Res.string.chord_list_cheer_next, chordName(items[cheer.index].lesson.chord))
        is ChordLessonCatalog.Cheer.KeepPractising -> if (cheer.left == 1) stringResource(Res.string.chord_list_cheer_one_left)
        else stringResource(Res.string.chord_list_cheer_left, cheer.left)
        ChordLessonCatalog.Cheer.AllMastered -> stringResource(Res.string.chord_list_cheer_all)
    }
    TomSpeech(line, if (cheer is ChordLessonCatalog.Cheer.AllMastered) TomMood.HAPPY else TomMood.CALM, modifier)
}
