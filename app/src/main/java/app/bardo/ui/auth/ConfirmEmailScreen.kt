package app.bardo.ui.auth

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import app.bardo.R
import app.bardo.account.CredentialRules
import app.bardo.account.ResetCodeProblem
import app.bardo.ui.components.AuthCardLayout
import app.bardo.ui.components.BardoPrimaryButton
import app.bardo.ui.components.BardoTextField

/**
 * "Confirme seu e-mail": the code e-mailed after "Criar conta", then "Confirmar". Not in Figma yet:
 * it follows "Redefinindo sua senha" (same card and code field) until the Interface team draws it.
 */
@Composable
fun ConfirmEmailScreen(
    state: ConfirmEmailUiState,
    onCodeChange: (String) -> Unit,
    onConfirm: () -> Unit,
    onResend: () -> Unit,
    onBack: () -> Unit,
) {
    AuthCardLayout(
        onBack = onBack,
        title = stringResource(R.string.confirm_email_title),
        body = stringResource(R.string.confirm_email_body, CredentialRules.RESET_CODE_LENGTH, state.email),
        cardHorizontalPadding = 20.dp,
    ) {
        BardoTextField(
            label = stringResource(R.string.reset_code_label),
            value = state.code,
            onValueChange = onCodeChange,
            placeholder = stringResource(R.string.reset_code_placeholder),
            errorMessage = state.codeProblem?.let {
                if (it == ResetCodeProblem.WRONG) stringResource(R.string.confirm_email_code_wrong) else it.message()
            },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword, imeAction = ImeAction.Done),
        )
        BardoPrimaryButton(text = stringResource(R.string.confirm), onClick = onConfirm, loading = state.isLoading)
        TextButton(onClick = onResend, enabled = state.canResend, modifier = Modifier.fillMaxWidth()) {
            Text(
                text = if (state.resendInSeconds > 0) {
                    stringResource(R.string.confirm_email_resend_wait, state.resendInSeconds)
                } else {
                    stringResource(R.string.confirm_email_resend)
                },
                style = MaterialTheme.typography.labelMedium,
            )
        }
    }
}
