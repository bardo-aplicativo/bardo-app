package app.bardo.ui.auth

import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import app.bardo.R
import app.bardo.ui.components.AuthSplitLayout
import app.bardo.ui.components.BardoPrimaryButton
import app.bardo.ui.components.BardoTextField
import app.bardo.ui.components.SocialProvider
import app.bardo.ui.components.SocialSignInRow
import app.bardo.ui.components.TextWithLink
import app.bardo.ui.theme.LinkSemiBoldStyle

/** Figma "Entrar 2": e-mail, "Avançar", social sign-in, "Crie uma.". */
@Composable
fun LoginEmailScreen(
    state: LoginUiState,
    onEmailChange: (String) -> Unit,
    onNext: () -> Unit,
    onBack: () -> Unit,
    onSocialClick: (SocialProvider) -> Unit,
    onCreateAccount: () -> Unit,
) {
    AuthSplitLayout(
        onBack = onBack,
        panel = {
            MascotHead(
                eyes = MascotEyes.CLOSED,
                modifier = Modifier.align(Alignment.Center).fillMaxHeight(369f / 412f),
            )
        },
    ) {
        BardoTextField(
            label = stringResource(R.string.email_label),
            value = state.email,
            onValueChange = onEmailChange,
            placeholder = stringResource(R.string.email_placeholder),
            errorMessage = state.emailProblem?.message(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
            keyboardActions = KeyboardActions(onNext = { onNext() }),
        )
        BardoPrimaryButton(text = stringResource(R.string.next), onClick = onNext)
        SocialSignInRow(onProviderClick = onSocialClick)
        TextWithLink(
            text = stringResource(R.string.no_account),
            link = stringResource(R.string.create_account),
            linkStyle = LinkSemiBoldStyle,
            onLinkClick = onCreateAccount,
        )
    }
}
