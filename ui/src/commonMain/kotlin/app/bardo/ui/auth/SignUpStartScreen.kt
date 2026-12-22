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

/** Figma "Primeira vez | Conta 1": "Vamos começar, minha estrela do rock!", pigeon, "Criar conta". */
@Composable
fun SignUpStartScreen(onCreateAccount: () -> Unit, onSignIn: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    // Weights follow the Figma frame (917 dp tall): title at 114, pigeon 369 tall, buttons near the bottom.
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.tertiary)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.weight(90f))
        Text(
            text = stringResource(Res.string.sign_up_start_title),
            style = MaterialTheme.typography.headlineLarge,
            color = colors.onTertiary,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.weight(93f))
        MascotHead(onDarkBackground = true, modifier = Modifier.weight(369f))
        Spacer(Modifier.weight(93f))
        BardoPrimaryButton(text = stringResource(Res.string.create_account), onClick = onCreateAccount, modifier = Modifier.widthIn(max = 420.dp))
        Spacer(Modifier.height(12.dp))
        TextWithLink(
            text = stringResource(Res.string.have_account),
            link = stringResource(Res.string.sign_in_here),
            linkStyle = LinkSemiBoldStyle,
            onLinkClick = onSignIn,
            textColor = colors.onTertiary,
            linkColor = colors.secondary,
        )
        Spacer(Modifier.weight(60f))
    }
}
