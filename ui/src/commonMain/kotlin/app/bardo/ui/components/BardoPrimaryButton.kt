package app.bardo.ui.components

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.remember
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.bardo.ui.resources.*

/**
 * The yellow pill button from Figma ("Entrar", "Avançar", "Confirmar"...).
 * While [loading] it shows a spinner instead of the text and ignores taps.
 */
@Composable
fun BardoPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    loading: Boolean = false,
) {
    val colors = MaterialTheme.colorScheme
    val loadingDescription = stringResource(Res.string.loading)
    val focus = remember { MutableInteractionSource() }
    Button(
        onClick = { if (!loading) onClick() },
        // The dark ring inside the yellow pill shows where the keyboard is on any background (WCAG 2.4.7).
        modifier = modifier.fillMaxWidth().heightIn(min = 56.dp).focusRing(focus, RoundedCornerShape(32.dp), colors.onSecondary),
        interactionSource = focus,
        shape = RoundedCornerShape(32.dp),
        colors = ButtonDefaults.buttonColors(containerColor = colors.secondary, contentColor = colors.onSecondary),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
    ) {
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(24.dp).semantics { contentDescription = loadingDescription },
                color = colors.onSecondary,
                strokeWidth = 3.dp,
            )
        } else {
            Text(text = text, style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center)
        }
    }
}
