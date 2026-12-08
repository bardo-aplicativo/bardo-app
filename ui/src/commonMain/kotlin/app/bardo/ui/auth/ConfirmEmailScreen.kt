package app.bardo.ui.auth

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.bardo.ui.resources.*
import app.bardo.account.CredentialRules
import app.bardo.account.ResetCodeProblem
import app.bardo.ui.components.BackArrowButton
import app.bardo.ui.components.BardoPrimaryButton
import app.bardo.ui.components.CodeBoxesField

private val CardShape = RoundedCornerShape(48.dp)

/**
 * "Confirme seu e-mail" (decided on 2026-12-04; not drawn in Figma yet): the Pombo (Figma sprite
 * "com alaúde", the same of the welcome screens), "Enviamos um código para o seu e-mail" and six
 * rounded boxes for the code, on the teal of the auth screens. The 6th digit sends the code;
 * "Confirmar" and "Reenviar código" stay below.
 */
@Composable
fun ConfirmEmailScreen(
    state: ConfirmEmailUiState,
    onCodeChange: (String) -> Unit,
    onConfirm: () -> Unit,
    onResend: () -> Unit,
    onBack: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    Box(Modifier.fillMaxSize().background(colors.tertiary)) {
        BoxWithConstraints(Modifier.fillMaxSize().imePadding()) {
            val viewportHeight = maxHeight
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .heightIn(min = viewportHeight)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(start = 16.dp, end = 16.dp, top = 64.dp, bottom = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Image(
                    painter = painterResource(Res.drawable.img_mascot_lute),
                    contentDescription = null,
                    modifier = Modifier.height(170.dp),
                )
                Spacer(Modifier.height(24.dp))
                Text(
                    text = stringResource(Res.string.confirm_email_headline),
                    style = MaterialTheme.typography.headlineSmall,
                    color = colors.onTertiary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.widthIn(max = 362.dp),
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    text = stringResource(Res.string.confirm_email_body, CredentialRules.RESET_CODE_LENGTH, state.email),
                    style = MaterialTheme.typography.bodyLarge,
                    color = colors.onTertiary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.widthIn(max = 362.dp),
                )
                Spacer(Modifier.height(32.dp))
                Column(
                    modifier = Modifier
                        .widthIn(max = 380.dp)
                        .fillMaxWidth()
                        .clip(CardShape)
                        .background(colors.background)
                        .padding(horizontal = 20.dp, vertical = 36.dp),
                    verticalArrangement = Arrangement.spacedBy(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    CodeBoxesField(
                        value = state.code,
                        onValueChange = onCodeChange,
                        length = CredentialRules.RESET_CODE_LENGTH,
                        description = stringResource(Res.string.confirm_email_code_description, CredentialRules.RESET_CODE_LENGTH),
                        isError = state.codeProblem != null,
                        onDone = onConfirm,
                        modifier = Modifier.focusRequester(focus),
                    )
                    state.codeProblem?.let { problem ->
                        Text(
                            text = when (problem) {
                                ResetCodeProblem.WRONG -> stringResource(Res.string.confirm_email_code_wrong)
                                else -> problem.message()
                            },
                            style = MaterialTheme.typography.bodyLarge,
                            color = colors.error,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
                        )
                    }
                    BardoPrimaryButton(text = stringResource(Res.string.confirm), onClick = onConfirm, loading = state.isLoading)
                    TextButton(onClick = onResend, enabled = state.canResend, modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = if (state.resendInSeconds > 0) {
                                stringResource(Res.string.confirm_email_resend_wait, state.resendInSeconds)
                            } else {
                                stringResource(Res.string.confirm_email_resend)
                            },
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }
                }
            }
        }
        BackArrowButton(
            onClick = onBack,
            modifier = Modifier
                .align(Alignment.TopStart)
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(start = 16.dp, top = 8.dp),
        )
    }
}
