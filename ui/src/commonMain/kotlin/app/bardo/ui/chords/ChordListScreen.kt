package app.bardo.ui.chords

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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import app.bardo.tutoring.lesson.ChordFamily
import app.bardo.tutoring.lesson.ChordLesson
import app.bardo.ui.components.BackArrowButton
import app.bardo.ui.components.MasteryBandLabel
import app.bardo.ui.components.labelRes
import app.bardo.ui.platform.PlatformBackHandler
import app.bardo.ui.practice.chordName
import app.bardo.ui.resources.*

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
 * CLAUDE.md, section 5) and the record. The cards stay centred and keep their size on any screen.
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
            Row(verticalAlignment = Alignment.CenterVertically) {
                BackArrowButton(onClick = onExit)
                Text(
                    stringResource(family.titleRes),
                    style = MaterialTheme.typography.headlineSmall,
                    color = colors.inverseOnSurface,
                    modifier = Modifier.padding(start = 12.dp),
                )
            }
            Text(stringResource(Res.string.chord_list_intro), style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                val columns = ((maxWidth + CARD_GAP) / (MIN_CARD_WIDTH + CARD_GAP)).toInt().coerceIn(1, maxOf(1, items.size))
                val cardWidth = minOf(MAX_CARD_WIDTH, (maxWidth - CARD_GAP * (columns - 1)) / columns)
                FlowRow(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(CARD_GAP, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(CARD_GAP),
                ) {
                    items.forEach { item ->
                        ChordCard(
                            item,
                            bests[PracticeEvent.chordSongId(listOf(item.lesson.chord.symbol))],
                            onClick = { onChord(item.lesson) },
                            modifier = Modifier.width(cardWidth),
                        )
                    }
                }
            }
        }
    }
}

private val CARD_GAP = 16.dp
private val MIN_CARD_WIDTH = 160.dp
private val MAX_CARD_WIDTH = 230.dp

@Composable
private fun ChordCard(item: ChordListItem, best: Int?, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val name = chordName(item.lesson.chord)
    val band = item.level?.let { stringResource(it.labelRes) } ?: stringResource(Res.string.chord_list_not_started)
    val open = stringResource(Res.string.chord_list_open, name)
    val record = best?.let { ". " + stringResource(Res.string.reward_best, it) } ?: ""
    val description = stringResource(Res.string.chord_list_card_description, item.lesson.chord.symbol, name, band) + record
    val press = remember { MutableInteractionSource() }
    Column(
        modifier
            .height(270.dp)
            .pressScale(press)
            .clip(RoundedCornerShape(32.dp))
            .background(colors.tertiaryContainer)
            .clickable(interactionSource = press, indication = LocalIndication.current, onClickLabel = open, role = Role.Button, onClick = onClick)
            .clearAndSetSemantics {
                contentDescription = description
                role = Role.Button
                onClick(label = open) { onClick(); true }
            },
    ) {
        // The picture of the card: the chord chart, on the light surface so its lines read well.
        Box(Modifier.fillMaxWidth().height(131.dp).background(colors.surface), contentAlignment = Alignment.Center) {
            ChordBox(item.lesson.chord, Modifier.padding(top = 14.dp, bottom = 8.dp).size(width = 100.dp, height = 109.dp))
        }
        Column(Modifier.padding(start = 17.dp, top = 10.dp, end = 17.dp)) {
            Text(item.lesson.chord.symbol, style = MaterialTheme.typography.headlineSmall, color = colors.onTertiaryContainer, maxLines = 1)
            Text(name, style = MaterialTheme.typography.labelMedium, color = colors.onTertiaryContainer, maxLines = 1, modifier = Modifier.offset(y = (-3).dp))
        }
        Spacer(Modifier.weight(1f))
        Column(Modifier.fillMaxWidth().padding(start = 17.dp, end = 17.dp, bottom = 18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            BandSteps(item.level)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(band, style = MaterialTheme.typography.labelMedium, color = colors.onTertiaryContainer, maxLines = 1, modifier = Modifier.weight(1f))
                best?.let { RecordStars(it) }
            }
        }
    }
}

/** The band as three steps (one per band, CLAUDE.md, section 5), in the yellow of the Home stars; none before practising. */
@Composable
private fun BandSteps(level: MasteryLevel?) {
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
