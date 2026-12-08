package app.bardo.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.bardo.ui.resources.*

private val CardShape = RoundedCornerShape(48.dp)

/**
 * Layout of the "Esqueci a senha" screens: dark teal background, back arrow, white logo, title,
 * optional explanation and a white rounded card with the form. Scrolls above the keyboard.
 */
@Composable
fun AuthCardLayout(
    onBack: () -> Unit,
    title: String,
    body: String?,
    modifier: Modifier = Modifier,
    cardHorizontalPadding: Dp = 16.dp,
    card: @Composable ColumnScope.() -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Box(modifier.fillMaxSize().background(colors.tertiary)) {
        BoxWithConstraints(Modifier.fillMaxSize().imePadding()) {
            val viewportHeight = maxHeight
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .heightIn(min = viewportHeight)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(start = 16.dp, end = 16.dp, top = 116.dp, bottom = 48.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Image(
                    painter = painterResource(Res.drawable.img_logo_white),
                    contentDescription = stringResource(Res.string.logo_description),
                    modifier = Modifier.width(122.dp),
                )
                Spacer(Modifier.height(96.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = colors.onTertiary,
                    textAlign = TextAlign.Center,
                )
                if (body != null) {
                    Spacer(Modifier.height(20.dp))
                    Text(
                        text = body,
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.onTertiary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.widthIn(max = 362.dp),
                    )
                }
                Spacer(Modifier.height(48.dp))
                Column(
                    modifier = Modifier
                        .widthIn(max = 380.dp)
                        .fillMaxWidth()
                        .clip(CardShape)
                        .background(colors.background)
                        .padding(start = cardHorizontalPadding, end = cardHorizontalPadding, top = 40.dp, bottom = 56.dp),
                    verticalArrangement = Arrangement.spacedBy(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    content = card,
                )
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
