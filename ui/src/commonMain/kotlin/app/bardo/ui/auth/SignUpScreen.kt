package app.bardo.ui.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.bardo.ui.resources.*
import app.bardo.ui.components.AuthSheetLayout
import app.bardo.ui.components.BardoPasswordField
import app.bardo.ui.components.BardoPrimaryButton
import app.bardo.ui.components.BardoTextField
import app.bardo.ui.components.SocialProvider
import app.bardo.ui.components.SocialSignInRow
import app.bardo.ui.components.TextWithLink
import app.bardo.ui.theme.LinkSemiBoldStyle

/** Figma "Primeira vez | Conta 2" ("Criando a sua conta"): name, e-mail, password, "Criar conta". */
@Composable
fun SignUpScreen(
    state: SignUpUiState,
    onUsernameChange: (String) -> Unit,
    onEmailChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onSocialClick: (SocialProvider) -> Unit,
    onSignIn: () -> Unit,
) {
    AuthSheetLayout(
        headerToSheetGap = 86.dp,
        header = {
            Text(
                text = stringResource(Res.string.sign_up_title),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onTertiary,
                textAlign = TextAlign.Center,
            )
        },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(24.dp)) {
            BardoTextField(
                label = stringResource(Res.string.username_label),
                value = state.username,
                onValueChange = onUsernameChange,
                placeholder = stringResource(Res.string.username_placeholder),
                errorMessage = state.usernameProblem?.message(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text, imeAction = ImeAction.Next),
            )
            BardoTextField(
                label = stringResource(Res.string.email_label),
                value = state.email,
                onValueChange = onEmailChange,
                placeholder = stringResource(Res.string.email_placeholder),
                errorMessage = if (state.emailAlreadyUsed) stringResource(Res.string.error_email_already_used) else state.emailProblem?.message(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
            )
            BardoPasswordField(
                label = stringResource(Res.string.password_label),
                value = state.password,
                onValueChange = onPasswordChange,
                errorMessage = state.passwordProblem?.message(),
                imeAction = ImeAction.Done,
                onImeAction = onSubmit,
            )
        }
        BardoPrimaryButton(text = stringResource(Res.string.create_account), onClick = onSubmit, loading = state.isLoading)
        SocialSignInRow(onProviderClick = onSocialClick)
        TextWithLink(
            text = stringResource(Res.string.have_account),
            link = stringResource(Res.string.sign_in_here_dot),
            linkStyle = LinkSemiBoldStyle,
            onLinkClick = onSignIn,
        )
    }
}
