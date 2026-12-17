package app.bardo.ui.chords

import app.bardo.tutoring.gamification.PracticeEvent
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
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
 * **Provisional** look, with theme tokens only, until the Figma screens of the chord lessons are in:
 * one card per chord with its symbol, its name and its band (never the number, CLAUDE.md, section 5).
 */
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
        // On a computer or tablet the list keeps a readable width, centred.
        Column(
            Modifier.fillMaxSize().safeDrawingPadding().wrapContentWidth(Alignment.CenterHorizontally).widthIn(max = 1100.dp).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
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
            Text(stringResource(Res.string.chord_list_intro), style = MaterialTheme.typography.bodyLarge)
            LazyVerticalGrid(
                columns = GridCells.Adaptive(170.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(items, key = { it.lesson.chord.id }) { item ->
                    ChordCard(item, bests[PracticeEvent.chordSongId(listOf(item.lesson.chord.symbol))], onClick = { onChord(item.lesson) })
                }
            }
        }
    }
}

@Composable
private fun ChordCard(item: ChordListItem, best: Int?, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val name = chordName(item.lesson.chord)
    val band = item.level?.let { stringResource(it.labelRes) } ?: stringResource(Res.string.chord_list_not_started)
    val open = stringResource(Res.string.chord_list_open, name)
    val record = best?.let { ". " + stringResource(Res.string.reward_best, it) } ?: ""
    val description = stringResource(Res.string.chord_list_card_description, item.lesson.chord.symbol, name, band) + record
    val press = remember { MutableInteractionSource() }
    Column(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 180.dp) // the same height for every card, even when the band wraps
            .pressScale(press)
            .background(colors.surface, RoundedCornerShape(16.dp))
            .clickable(interactionSource = press, indication = LocalIndication.current, onClickLabel = open, role = Role.Button, onClick = onClick)
            .clearAndSetSemantics {
                contentDescription = description
                role = Role.Button
                onClick(label = open) { onClick(); true }
            }
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(Modifier.size(72.dp).background(colors.primary, RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
            Text(item.lesson.chord.symbol, style = MaterialTheme.typography.headlineMedium, color = colors.onPrimary)
        }
        Text(name, style = MaterialTheme.typography.titleMedium, color = colors.onSurface)
        val level = item.level
        if (level != null) MasteryBandLabel(level) else Text(band, style = MaterialTheme.typography.labelMedium, color = colors.onSurface, textAlign = TextAlign.Center)
        best?.let { RecordStars(it) }
    }
}
