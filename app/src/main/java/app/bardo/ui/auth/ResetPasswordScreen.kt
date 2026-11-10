package app.bardo.ui.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import app.bardo.R
import app.bardo.account.PasswordProblem
import app.bardo.ui.components.AuthSplitLayout
import app.bardo.ui.components.BardoPasswordField
import app.bardo.ui.components.BardoPrimaryButton

/** Figma "Esqueci a senha 3" ("Redefinindo sua senha"): new password twice, then "Confirmar". */
@Composable
fun ResetPasswordScreen(
    state: ForgotPasswordUiState,
    onNewPasswordChange: (String) -> Unit,
    onConfirmationChange: (String) -> Unit,
    onConfirm: () -> Unit,
    onBack: () -> Unit,
) {
    // "As senhas não são iguais" belongs under the second field; the other problems under the first.
    val problem = state.newPasswordProblem
    val firstError = problem?.takeIf { it != PasswordProblem.DOES_NOT_MATCH }?.message()
    val secondError = problem?.takeIf { it == PasswordProblem.DOES_NOT_MATCH }?.message()

    AuthSplitLayout(
        onBack = onBack,
        panel = {
            ForgotPasswordPanel(
                title = stringResource(R.string.reset_password_title),
                body = null,
                modifier = Modifier.align(Alignment.CenterStart),
            )
        },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(24.dp)) {
            BardoPasswordField(
                label = stringResource(R.string.new_password_label),
                value = state.newPassword,
                onValueChange = onNewPasswordChange,
                errorMessage = firstError,
                imeAction = ImeAction.Next,
            )
            BardoPasswordField(
                label = stringResource(R.string.confirm_password_label),
                value = state.confirmation,
                onValueChange = onConfirmationChange,
                errorMessage = secondError,
                imeAction = ImeAction.Done,
                onImeAction = onConfirm,
            )
        }
        BardoPrimaryButton(text = stringResource(R.string.confirm), onClick = onConfirm, loading = state.isLoading)
    }
}
