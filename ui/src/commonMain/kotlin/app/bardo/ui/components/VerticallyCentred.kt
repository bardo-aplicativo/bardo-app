package app.bardo.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp

/**
 * Centres [content] vertically in at least [minHeight], inside a scrolling column. Content taller than that
 * just grows and scrolls as before. Used at the end of a pass on a tall computer screen (2026-12-22), where the
 * result sat at the top and the lower half of the window stayed empty.
 */
@Composable
fun VerticallyCentred(minHeight: Dp, content: @Composable () -> Unit) {
    Box(Modifier.fillMaxWidth().heightIn(min = minHeight), contentAlignment = Alignment.CenterStart) { content() }
}
