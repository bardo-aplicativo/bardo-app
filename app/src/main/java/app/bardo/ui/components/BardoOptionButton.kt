package app.bardo.ui.components

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

/**
 * An answer on the dark teal questionnaire screens (Figma "Botão Formulário", 330 x 56).
 * Tapping it picks the answer: Figma has no separate "next" button.
 */
@Composable
fun BardoOptionButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Button(
        onClick = onClick,
        // Grows past 56 dp only if a long answer or a large system font needs two lines.
        modifier = modifier.fillMaxWidth().heightIn(min = 56.dp),
        shape = RoundedCornerShape(32.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = colors.tertiaryContainer,
            contentColor = colors.onTertiaryContainer,
        ),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 16.dp),
    ) {
        Text(text = text, style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center)
    }
}
