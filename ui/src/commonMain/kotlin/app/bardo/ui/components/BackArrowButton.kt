package app.bardo.ui.components

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.unit.dp
import app.bardo.ui.resources.*

/**
 * The white arrow at the top left of the login screens (Figma "seta", 53 x 53). With the keyboard
 * (Tab) it gets a thick yellow ring, like the cards (WCAG 2.4.7, 2026-12-18).
 */
@Composable
fun BackArrowButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val focus = remember { MutableInteractionSource() }
    IconButton(
        onClick = onClick,
        interactionSource = focus,
        modifier = modifier.size(53.dp).focusRing(focus, CircleShape, MaterialTheme.colorScheme.secondary),
    ) {
        Icon(
            painter = painterResource(Res.drawable.ic_arrow_back),
            contentDescription = stringResource(Res.string.back),
            tint = MaterialTheme.colorScheme.onTertiary,
            modifier = Modifier.size(53.dp),
        )
    }
}
