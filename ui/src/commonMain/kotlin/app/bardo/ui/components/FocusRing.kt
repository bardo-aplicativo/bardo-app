package app.bardo.ui.components

import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

/**
 * A thick ring in [color] while the keyboard is on the element that uses [source] (WCAG 2.4.7, focus visible).
 * Put it before the element's clip and background, so the ring is drawn over them.
 */
@Composable
internal fun Modifier.focusRing(source: InteractionSource, shape: Shape, color: Color): Modifier {
    val focused by source.collectIsFocusedAsState()
    return if (focused) border(FOCUS_RING, color, shape) else this
}

private val FOCUS_RING = 4.dp
