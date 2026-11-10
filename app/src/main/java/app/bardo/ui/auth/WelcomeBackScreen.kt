package app.bardo.ui.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.bardo.R
import app.bardo.ui.components.BardoPrimaryButton
import app.bardo.ui.components.TextWithLink
import app.bardo.ui.theme.LinkSemiBoldStyle

/** Figma "Entrar 1": welcome text, "Entrar" button, blinking pigeon on the right. */
@Composable
fun WelcomeBackScreen(onSignIn: () -> Unit, onCreateAccount: () -> Unit) {
    // Weights follow the Figma frame (917 dp wide): margin, text column, gap, head, margin.
    Row(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Spacer(Modifier.weight(112f))
        Column(
            modifier = Modifier.weight(380f).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = stringResource(R.string.welcome_back_title),
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.tertiary,
            )
            Spacer(Modifier.height(99.dp))
            BardoPrimaryButton(text = stringResource(R.string.sign_in), onClick = onSignIn)
            Spacer(Modifier.height(12.dp))
            TextWithLink(
                text = stringResource(R.string.no_account),
                link = stringResource(R.string.create_account),
                linkStyle = LinkSemiBoldStyle,
                onLinkClick = onCreateAccount,
            )
        }
        Spacer(Modifier.weight(66f))
        Box(Modifier.weight(298f).fillMaxHeight(), contentAlignment = Alignment.Center) {
            MascotHead(eyes = MascotEyes.BLINKING, modifier = Modifier.fillMaxHeight(369f / 412f))
        }
        Spacer(Modifier.weight(61f))
    }
}
