package app.bardo.ui.auth

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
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

/** Figma "Entrar 2": e-mail, password, "Esqueceu a senha?", "Entrar", social sign-in, "Crie uma.". */
@Composable
fun LoginScreen(
    state: LoginUiState,
    onEmailChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onForgotPassword: () -> Unit,
    onSocialClick: (SocialProvider) -> Unit,
    onCreateAccount: () -> Unit,
) {
    AuthSheetLayout(
        header = {
            Image(
                painter = painterResource(Res.drawable.img_logo_white),
                contentDescription = stringResource(Res.string.logo_description),
                modifier = Modifier.width(122.dp),
            )
        },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(24.dp)) {
            BardoTextField(
                label = stringResource(Res.string.email_label),
                value = state.email,
                onValueChange = onEmailChange,
                placeholder = stringResource(Res.string.email_placeholder),
                errorMessage = state.emailProblem?.message(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
            )
            BardoPasswordField(
                label = stringResource(Res.string.password_label),
                value = state.password,
                onValueChange = onPasswordChange,
                errorMessage = if (state.wrongPassword) stringResource(Res.string.error_password_wrong) else state.passwordProblem?.message(),
                imeAction = ImeAction.Done,
                onImeAction = onSubmit,
            )
        }
        Text(
            text = stringResource(Res.string.forgot_password_question),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.clickable(role = Role.Button, onClick = onForgotPassword).padding(vertical = 4.dp),
        )
        BardoPrimaryButton(text = stringResource(Res.string.sign_in), onClick = onSubmit, loading = state.isLoading)
        SocialSignInRow(onProviderClick = onSocialClick)
        TextWithLink(
            text = stringResource(Res.string.no_account),
            link = stringResource(Res.string.create_one),
            linkStyle = LinkSemiBoldStyle,
            onLinkClick = onCreateAccount,
        )
    }
}
