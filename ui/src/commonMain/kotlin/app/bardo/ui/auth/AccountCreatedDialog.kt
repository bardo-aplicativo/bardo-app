package app.bardo.ui.auth

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.bardo.ui.resources.*
import app.bardo.ui.components.BardoPrimaryButton

/**
 * Pop-up shown on "Entrar" right after "Criar conta", until the Interface team designs a screen for
 * it (not in Figma yet). Uses only theme colours and text styles.
 */
@Composable
fun AccountCreatedDialog(onDismiss: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(32.dp),
        containerColor = colors.background,
        title = {
            Text(
                text = stringResource(Res.string.account_created_title),
                style = MaterialTheme.typography.headlineSmall,
                color = colors.tertiary,
                textAlign = TextAlign.Center,
            )
        },
        text = {
            Text(
                text = stringResource(Res.string.account_created_message),
                style = MaterialTheme.typography.bodyLarge,
                color = colors.onBackground,
                textAlign = TextAlign.Center,
            )
        },
        confirmButton = {
            BardoPrimaryButton(text = stringResource(Res.string.account_created_ok), onClick = onDismiss)
        },
    )
}
