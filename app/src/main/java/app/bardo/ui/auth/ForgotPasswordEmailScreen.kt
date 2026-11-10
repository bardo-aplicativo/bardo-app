package app.bardo.ui.auth

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.bardo.R
import app.bardo.ui.components.AuthSplitLayout
import app.bardo.ui.components.BardoPrimaryButton
import app.bardo.ui.components.BardoTextField
import app.bardo.ui.theme.LinkSemiBoldStyle

/**
 * Figma "Esqueci a senha" (before sending) and "Esqueci a senha 2" (after sending, [sent] = true).
 * Both have the e-mail field; the second one says "Reenviar e-mail" and, as no real e-mail exists yet,
 * offers a TEMPORARY link that opens "Redefinindo sua senha" directly.
 */
@Composable
fun ForgotPasswordEmailScreen(
    state: ForgotPasswordUiState,
    sent: Boolean,
    onEmailChange: (String) -> Unit,
    onSend: () -> Unit,
    onOpenResetLink: () -> Unit,
    onBack: () -> Unit,
) {
    AuthSplitLayout(
        onBack = onBack,
        panel = {
            ForgotPasswordPanel(
                title = stringResource(R.string.forgot_password_title),
                body = stringResource(R.string.forgot_password_body),
                modifier = Modifier.align(Alignment.CenterStart),
            )
        },
    ) {
        BardoTextField(
            label = stringResource(R.string.email_label),
            value = state.email,
            onValueChange = onEmailChange,
            placeholder = stringResource(R.string.email_placeholder),
            errorMessage = state.emailProblem?.message(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Send),
            keyboardActions = KeyboardActions(onSend = { onSend() }),
        )
        BardoPrimaryButton(
            text = stringResource(if (sent) R.string.resend_email else R.string.next),
            onClick = onSend,
            loading = state.isLoading,
        )
        if (sent && state.sentTo != null) {
            Text(
                text = stringResource(R.string.reset_email_sent, state.sentTo),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
            Text(
                text = stringResource(R.string.reset_open_link_test),
                style = LinkSemiBoldStyle,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.clickable(role = Role.Button, onClick = onOpenResetLink).padding(vertical = 12.dp),
            )
        }
    }
}
