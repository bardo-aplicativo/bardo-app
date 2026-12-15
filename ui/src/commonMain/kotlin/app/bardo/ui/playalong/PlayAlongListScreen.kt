package app.bardo.ui.playalong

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
fun PlayAlongListScreen(onChordTrack: (ChordTrack) -> Unit, onExit: () -> Unit) {
    PlatformBackHandler(enabled = true, onBack = onExit)
    val colors = MaterialTheme.colorScheme
    Surface(Modifier.fillMaxSize(), color = colors.tertiary, contentColor = colors.onTertiary) {
        Column(
            Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState()).padding(16.dp),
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
            Text(stringResource(Res.string.play_along_chords_section), style = MaterialTheme.typography.titleMedium, color = colors.inverseOnSurface)
            PlayAlongCatalog.chordTracks.forEach { track ->
                val symbols = track.chords.joinToString(" · ") { it.symbol }
                val title = trackTitle(track)
                Column(
                    Modifier
                        .fillMaxWidth()
                        .background(colors.surface, RoundedCornerShape(16.dp))
                        .clickable(onClickLabel = stringResource(Res.string.play_along_open, title), role = Role.Button) { onChordTrack(track) }
                        .padding(16.dp),
                ) {
                    Text(symbols, style = MaterialTheme.typography.titleLarge, color = colors.onSurface)
                    Text(title, style = MaterialTheme.typography.bodyMedium, color = colors.onSurface)
                }
            }
        }
    }
}
