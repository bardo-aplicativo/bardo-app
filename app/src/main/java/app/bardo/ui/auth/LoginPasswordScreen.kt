package app.bardo.ui.auth

import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import app.bardo.R
import app.bardo.ui.components.AuthSplitLayout
import app.bardo.ui.components.BardoPasswordField
import app.bardo.ui.components.BardoPrimaryButton
import app.bardo.ui.components.TextWithLink
import app.bardo.ui.theme.LinkBoldStyle

/** Figma "Entrar 3": password, "Esqueceu a senha? Clique aqui.", "Entrar". */
@Composable
fun LoginPasswordScreen(
    state: LoginUiState,
    onPasswordChange: (String) -> Unit,
    onSignIn: () -> Unit,
    onForgotPassword: () -> Unit,
    onBack: () -> Unit,
) {
    AuthSplitLayout(
        onBack = onBack,
        panel = {
            MascotHead(
                eyes = MascotEyes.OPEN,
                modifier = Modifier.align(Alignment.Center).fillMaxHeight(369f / 412f),
            )
        },
    ) {
        BardoPasswordField(
            label = stringResource(R.string.password_label),
            value = state.password,
            onValueChange = onPasswordChange,
            errorMessage = when {
                state.wrongPassword -> stringResource(R.string.error_password_wrong)
                else -> state.passwordProblem?.message()
            },
            imeAction = ImeAction.Done,
            onImeAction = onSignIn,
        )
        TextWithLink(
            text = stringResource(R.string.forgot_password_question),
            link = stringResource(R.string.forgot_password_link),
            linkStyle = LinkBoldStyle,
            onLinkClick = onForgotPassword,
        )
        BardoPrimaryButton(text = stringResource(R.string.sign_in), onClick = onSignIn, loading = state.isLoading)
    }
}
