package app.bardo.ui.auth

import app.bardo.ui.platform.PlatformBackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.bardo.ui.resources.*
import app.bardo.ui.components.BardoPrimaryButton

/**
 * "Cadastro confirmado!" (decided on 2026-12-04; not drawn in Figma yet): the right code was typed.
 * The Pombo of open arms (Figma sprite, the same of the welcome screens) and "Ir para o login". The
 * phone's Back button does the same as the button: the code screen is behind it, already done.
 */
@Composable
fun SignUpConfirmedScreen(onGoToLogin: () -> Unit) {
    PlatformBackHandler(onBack = onGoToLogin)
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.tertiary)
            .verticalScroll(rememberScrollState())
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 24.dp, vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Image(
            painter = painterResource(Res.drawable.img_mascot_open_arms),
            contentDescription = null,
            modifier = Modifier.height(240.dp),
        )
        Spacer(Modifier.height(32.dp))
        Text(
            text = stringResource(Res.string.sign_up_confirmed_title),
            style = MaterialTheme.typography.headlineLarge,
            color = colors.onTertiary,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(16.dp))
        Text(
            text = stringResource(Res.string.sign_up_confirmed_message),
            style = MaterialTheme.typography.bodyLarge,
            color = colors.onTertiary,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = 362.dp),
        )
        Spacer(Modifier.height(40.dp))
        BardoPrimaryButton(
            text = stringResource(Res.string.sign_up_confirmed_go_to_login),
            onClick = onGoToLogin,
            modifier = Modifier.widthIn(max = 362.dp).fillMaxWidth(),
        )
    }
}
