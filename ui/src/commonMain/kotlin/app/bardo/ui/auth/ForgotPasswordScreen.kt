package app.bardo.ui.auth

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.bardo.ui.resources.*
import app.bardo.account.CredentialRules
import app.bardo.ui.components.AuthCardLayout
import app.bardo.ui.components.BardoPrimaryButton
import app.bardo.ui.components.BardoTextField
import app.bardo.ui.theme.LinkSemiBoldStyle

/**
 * Figma "Esqueci a senha 1" (before sending, "Continuar") and "Esqueci a senha 2" (after sending,
 * [sent] = true, "Reenviar e-mail"). The e-mail carries a code; screen 2 links to "Redefinindo sua
 * senha", where it is typed. The "Digitar o código" link is not in Figma yet.
 */
@Composable
fun ForgotPasswordScreen(
    state: ForgotPasswordUiState,
    sent: Boolean,
    onEmailChange: (String) -> Unit,
    onSend: () -> Unit,
    onEnterCode: () -> Unit,
    onBack: () -> Unit,
) {
    AuthCardLayout(
        onBack = onBack,
        title = stringResource(Res.string.forgot_password_title),
        body = stringResource(Res.string.forgot_password_body),
    ) {
        BardoTextField(
            label = stringResource(Res.string.email_label),
            value = state.email,
            onValueChange = onEmailChange,
            placeholder = stringResource(Res.string.email_placeholder),
            errorMessage = state.emailProblem?.message(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Send),
            keyboardActions = KeyboardActions(onSend = { onSend() }),
        )
        BardoPrimaryButton(
            text = stringResource(if (sent) Res.string.resend_email else Res.string.continue_button),
            onClick = onSend,
            loading = state.isLoading,
        )
        if (sent && state.sentTo != null) {
            Text(
                text = stringResource(Res.string.reset_email_sent, CredentialRules.RESET_CODE_LENGTH, state.sentTo),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
            Text(
                text = stringResource(Res.string.reset_enter_code),
                style = LinkSemiBoldStyle,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.clickable(role = Role.Button, onClick = onEnterCode).padding(vertical = 12.dp),
            )
        }
    }
}
