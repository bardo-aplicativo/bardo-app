package app.bardo.ui.auth

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import app.bardo.ui.resources.*

/**
 * The pigeon's head (Figma "Cabeça do Bardo", 298 x 369). The circle behind it is darker on the dark
 * teal screens ([onDarkBackground] = true) and lighter on the white ones, as in Figma.
 * Give it a height (for example with a weight) and the width follows the drawing's proportions.
 */
@Composable
fun MascotHead(onDarkBackground: Boolean, modifier: Modifier = Modifier) {
    Image(
        painter = painterResource(if (onDarkBackground) Res.drawable.img_head_eyes_closed else Res.drawable.img_head_eyes_closed_light),
        contentDescription = stringResource(Res.string.mascot_description),
        modifier = modifier.aspectRatio(298f / 369f, matchHeightConstraintsFirst = true),
    )
}
