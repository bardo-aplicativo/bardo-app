package app.bardo.ui.practice

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.bardo.ui.resources.Res
import app.bardo.ui.resources.song_path_cheer_label
import org.jetbrains.compose.resources.stringResource

/**
 * The Tom's head with a speech bubble beside it, cheering the student on top of a path (the song path and,
 * since 2026-12-18, the chord lists). Read as one line: "O Tom diz: …". Theme colours only.
 */
@Composable
fun TomSpeech(line: String, mood: TomMood, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val label = stringResource(Res.string.song_path_cheer_label, line)
    Row(
        modifier.widthIn(max = 560.dp).fillMaxWidth().semantics(mergeDescendants = true) { contentDescription = label },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        TomHead(mood, Modifier.size(64.dp).clearAndSetSemantics { })
        Text(
            line,
            style = MaterialTheme.typography.bodyLarge,
            color = colors.onSurface,
            modifier = Modifier.weight(1f).clearAndSetSemantics { }
                .background(colors.surface, RoundedCornerShape(topStart = 4.dp, topEnd = 18.dp, bottomEnd = 18.dp, bottomStart = 18.dp))
                .padding(horizontal = 14.dp, vertical = 10.dp),
        )
    }
}
