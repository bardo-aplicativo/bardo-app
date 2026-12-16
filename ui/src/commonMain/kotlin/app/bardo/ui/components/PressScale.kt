package app.bardo.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale

/**
 * A card that sinks a little while it is pressed, so the touch is felt before the next screen opens
 * (ISO 9241-110, self-descriptiveness: the system answers every action at once). Pass the same
 * [interactionSource] to the card's `clickable`.
 */
@Composable
fun Modifier.pressScale(interactionSource: MutableInteractionSource): Modifier {
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) PRESSED_SCALE else 1f, label = "press")
    return this.scale(scale)
}

private const val PRESSED_SCALE = 0.96f
