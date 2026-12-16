package app.bardo.ui.playalong

import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.layout.widthIn
import org.jetbrains.compose.resources.painterResource
import app.bardo.tutoring.gamification.XpRules
import app.bardo.tutoring.gamification.PracticeEvent
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.Image
import app.bardo.ui.components.pressScale
import androidx.compose.runtime.remember
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import app.bardo.tutoring.lesson.PlayAlongCatalog
import app.bardo.tutoring.rhythm.ChordTrack
import app.bardo.tutoring.rhythm.MelodyTrack
import app.bardo.ui.components.BackArrowButton
import app.bardo.ui.platform.PlatformBackHandler
import app.bardo.ui.practice.chordName
import app.bardo.ui.resources.*

/** "Mi menor e Lá menor": the chords of a track, in the order they come. */
@Composable
fun trackTitle(track: ChordTrack): String {
    val names = track.chords.map { chordName(it) }
    return if (names.size == 1) names[0] else names.dropLast(1).joinToString(", ") + stringResource(Res.string.practice_and) + names.last()
}

/**
 * The play-along lessons, scrolling sideways (decided on 2026-12-15), opened by the "Músicas infantis"
 * card. **Provisional** look, with theme tokens only, until there are Figma screens for it.
 */
@Composable
fun PlayAlongListScreen(
    onChordTrack: (ChordTrack) -> Unit,
    onMelody: (MelodyTrack) -> Unit = {},
    onExit: () -> Unit,
    bests: Map<String, Int> = emptyMap(),
) {
    PlatformBackHandler(enabled = true, onBack = onExit)
    val colors = MaterialTheme.colorScheme
    Surface(Modifier.fillMaxSize(), color = colors.tertiary, contentColor = colors.onTertiary) {
        Column(
            Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState())
                .wrapContentWidth(Alignment.CenterHorizontally).widthIn(max = 900.dp).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                BackArrowButton(onClick = onExit)
                Text(
                    stringResource(Res.string.play_along_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = colors.inverseOnSurface,
                    modifier = Modifier.padding(start = 12.dp),
                )
            }
            Text(stringResource(Res.string.play_along_intro), style = MaterialTheme.typography.bodyLarge)
            Text(stringResource(Res.string.play_along_melody_section), style = MaterialTheme.typography.titleMedium, color = colors.inverseOnSurface)
            PlayAlongCatalog.melodies.forEach { melody ->
                val title = melodyTitle(melody)
                // The best of any speed: the record shown on the card.
                val best = PlayAlongCatalog.melodyBest(bests, melody.id)
                ListCard(title, stringResource(Res.string.play_along_melody_subtitle), stringResource(Res.string.play_along_open, title), best) { onMelody(melody) }
            }
            Text(stringResource(Res.string.play_along_chords_section), style = MaterialTheme.typography.titleMedium, color = colors.inverseOnSurface)
            PlayAlongCatalog.chordTracks.forEach { track ->
                val title = trackTitle(track)
                val best = bests[PracticeEvent.chordSongId(track.chords.map { it.symbol })]
                ListCard(track.chords.joinToString(" · ") { it.symbol }, title, stringResource(Res.string.play_along_open, title), best) { onChordTrack(track) }
            }
        }
    }
}

/** The name of a melody ("Brilha, brilha, estrelinha"), from strings.xml. */
@Composable
fun melodyTitle(melody: MelodyTrack): String = stringResource(
    when (melody.id) {
        "ode_to_joy" -> Res.string.melody_ode_to_joy
        else -> Res.string.melody_twinkle
    },
)

@Composable
private fun ListCard(title: String, subtitle: String, clickLabel: String, best: Int?, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val press = remember { MutableInteractionSource() }
    Column(
        Modifier
            .fillMaxWidth()
            .pressScale(press)
            .background(colors.surface, RoundedCornerShape(16.dp))
            .clickable(interactionSource = press, indication = LocalIndication.current, onClickLabel = clickLabel, role = Role.Button, onClick = onClick)
            .padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleLarge, color = colors.onSurface)
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = colors.onSurface)
            }
            if (best != null) BestBadge(best)
        }
    }
}

/** The song's record: its stars and the best percent ("Recorde: 90%"). */
@Composable
private fun BestBadge(best: Int) {
    val colors = MaterialTheme.colorScheme
    val stars = XpRules.starsForPercent(best)
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Row {
            repeat(3) { i ->
                Image(
                    painterResource(if (i < stars) Res.drawable.ic_star_filled else Res.drawable.ic_star_outline),
                    contentDescription = null,
                    colorFilter = if (i < stars) null else ColorFilter.tint(colors.onSurfaceVariant),
                    modifier = Modifier.size(20.dp),
                )
            }
        }
        Text(stringResource(Res.string.reward_best, best), style = MaterialTheme.typography.labelMedium, color = colors.onSurface)
    }
}
