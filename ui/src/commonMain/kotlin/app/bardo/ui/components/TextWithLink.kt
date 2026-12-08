package app.bardo.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp

/** "Ainda não tem uma conta? Crie uma." / "Já tem uma conta? Entre aqui.": plain text plus a tappable link. */
@Composable
fun TextWithLink(
    text: String,
    link: String,
    linkStyle: TextStyle,
    onLinkClick: () -> Unit,
    modifier: Modifier = Modifier,
    textColor: Color = MaterialTheme.colorScheme.onBackground,
    linkColor: Color = MaterialTheme.colorScheme.primary,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = "$text ", style = MaterialTheme.typography.bodyLarge, color = textColor)
        Text(
            text = link,
            style = linkStyle,
            color = linkColor,
            modifier = Modifier
                .clickable(role = Role.Button, onClick = onLinkClick)
                .padding(vertical = 12.dp),
        )
    }
}
