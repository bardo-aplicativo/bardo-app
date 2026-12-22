package app.bardo.ui.playalong

import androidx.compose.foundation.background
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.bardo.domain.Chord
import app.bardo.ui.audio.GuitarSamples
import app.bardo.ui.audio.ReferenceTrack
import app.bardo.ui.audio.SoundPlayer
import app.bardo.ui.audio.rememberSoundPlayer
import app.bardo.ui.components.focusRing
import app.bardo.ui.practice.chordName
import app.bardo.ui.resources.*
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/**
 * A round "▶ Em" chip that strums [chord] with the same guitar as the play-along tracks (2026-12-18):
 * on the unit banners of the song path and under each card of the chord lists. 48 dp tall (WCAG 2.5.5).
 * [label] replaces the chord symbol on the chip, e.g. "Ouvir". With the keyboard (Tab) it gets a ring
 * in its ink colour, which also shows on the yellow unit banners (WCAG 2.4.7, 2026-12-18).
 */
@Composable
internal fun ListenChordChip(
    chord: Chord,
    player: SoundPlayer = rememberSoundPlayer(),
    label: String = chord.symbol,
    container: Color = MaterialTheme.colorScheme.tertiary,
    ink: Color = MaterialTheme.colorScheme.onTertiary,
    modifier: Modifier = Modifier,
    ring: Color = ink,
    horizontalPadding: Dp = 14.dp,
) {
    LaunchedEffect(Unit) { GuitarSamples.load() }
    val spoken = stringResource(Res.string.song_path_listen_chord, chordName(chord))
    val focus = remember { MutableInteractionSource() }
    Row(
        modifier.heightIn(min = 48.dp)
            .background(container, RoundedCornerShape(24.dp))
            .focusRing(focus, RoundedCornerShape(24.dp), ring)
            .clickable(focus, indication = LocalIndication.current, role = Role.Button, onClickLabel = spoken) { player.play(ReferenceTrack.chord(chord)) }
            .semantics { contentDescription = spoken }
            .padding(horizontal = horizontalPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(painterResource(Res.drawable.ic_play), contentDescription = null, tint = ink, modifier = Modifier.size(16.dp))
        Text(label, style = MaterialTheme.typography.titleMedium, color = ink, modifier = Modifier.clearAndSetSemantics { })
    }
}
