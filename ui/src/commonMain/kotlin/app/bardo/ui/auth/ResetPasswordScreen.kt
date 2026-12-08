package app.bardo.ui.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import app.bardo.ui.resources.*
import app.bardo.account.PasswordProblem
import app.bardo.ui.components.AuthCardLayout
import app.bardo.ui.components.BardoPasswordField
import app.bardo.ui.components.BardoPrimaryButton
import app.bardo.ui.components.BardoTextField

/**
 * Figma "Esqueci a senha 3" ("Redefinindo sua senha"): the code from the e-mail, the new password
 * twice, then "Confirmar". The code field is not in Figma yet; it reuses the e-mail field's style.
 */
@Composable
fun ResetPasswordScreen(
    state: ForgotPasswordUiState,
    onCodeChange: (String) -> Unit,
    onNewPasswordChange: (String) -> Unit,
    onConfirmationChange: (String) -> Unit,
    onConfirm: () -> Unit,
    onBack: () -> Unit,
) {
    // "As senhas não são iguais" belongs under the second field; the other problems under the first.
    val problem = state.newPasswordProblem
    val firstError = problem?.takeIf { it != PasswordProblem.DOES_NOT_MATCH }?.message()
    val secondError = problem?.takeIf { it == PasswordProblem.DOES_NOT_MATCH }?.message()

    AuthCardLayout(
        onBack = onBack,
        title = stringResource(Res.string.reset_password_title),
        body = null,
        cardHorizontalPadding = 20.dp,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(24.dp)) {
            BardoTextField(
                label = stringResource(Res.string.reset_code_label),
                value = state.code,
                onValueChange = onCodeChange,
                placeholder = stringResource(Res.string.reset_code_placeholder),
                errorMessage = state.codeProblem?.message(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword, imeAction = ImeAction.Next),
            )
            BardoPasswordField(
                label = stringResource(Res.string.new_password_label),
                value = state.newPassword,
                onValueChange = onNewPasswordChange,
                errorMessage = firstError,
                imeAction = ImeAction.Next,
            )
            BardoPasswordField(
                label = stringResource(Res.string.confirm_password_label),
                value = state.confirmation,
                onValueChange = onConfirmationChange,
                errorMessage = secondError,
                imeAction = ImeAction.Done,
                onImeAction = onConfirm,
            )
        }
        BardoPrimaryButton(text = stringResource(Res.string.confirm), onClick = onConfirm, loading = state.isLoading)
    }
}
