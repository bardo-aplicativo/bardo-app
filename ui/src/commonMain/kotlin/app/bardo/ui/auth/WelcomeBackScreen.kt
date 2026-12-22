package app.bardo.ui.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.bardo.ui.resources.*
import app.bardo.ui.components.BardoPrimaryButton
import app.bardo.ui.components.TextWithLink
import app.bardo.ui.theme.LinkSemiBoldStyle

/**
 * Figma "Entrar 1" (with the buttons) and the welcome screen shown right after signing in
 * (Figma 507:1902, same layout without buttons: [onSignIn] = null).
 */
@Composable
fun WelcomeBackScreen(
    userName: String,
    onSignIn: (() -> Unit)?,
    onCreateAccount: () -> Unit = {},
) {
    val colors = MaterialTheme.colorScheme
    // Weights follow the Figma frame (917 dp tall): title at 114, then the pigeon 60 dp below.
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.weight(90f))
        Text(
            text = stringResource(Res.string.welcome_back_title, userName),
            style = MaterialTheme.typography.headlineLarge,
            color = colors.tertiary,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.weight(60f))
        MascotHead(onDarkBackground = false, modifier = Modifier.weight(369f))
        if (onSignIn != null) {
            Spacer(Modifier.weight(60f))
            BardoPrimaryButton(text = stringResource(Res.string.sign_in), onClick = onSignIn, modifier = Modifier.widthIn(max = 420.dp))
            Spacer(Modifier.height(12.dp))
            TextWithLink(
                text = stringResource(Res.string.no_account),
                link = stringResource(Res.string.create_one),
                linkStyle = LinkSemiBoldStyle,
                onLinkClick = onCreateAccount,
            )
            Spacer(Modifier.weight(110f))
        } else {
            Spacer(Modifier.weight(290f))
        }
    }
}
