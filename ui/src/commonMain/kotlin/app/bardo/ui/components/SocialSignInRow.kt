package app.bardo.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import app.bardo.ui.resources.*

/** "—— Ou entrar com ——" and the Google / Apple / Facebook buttons (Figma: Entrar 2). */
@Composable
fun SocialSignInRow(onProviderClick: (SocialProvider) -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Column(modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            HorizontalDivider(Modifier.weight(1f), color = colors.outlineVariant)
            Text(
                text = stringResource(Res.string.or_sign_in_with),
                style = MaterialTheme.typography.bodyLarge,
                color = colors.onBackground,
                modifier = Modifier.padding(horizontal = 12.dp),
            )
            HorizontalDivider(Modifier.weight(1f), color = colors.outlineVariant)
        }
        // 48 dp touch areas, 8 dp apart: the 40 dp icons end up 16 dp apart, as in Figma.
        Row(Modifier.padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SocialProvider.entries.forEach { provider ->
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clickable(role = Role.Button, onClick = { onProviderClick(provider) }),
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        painter = painterResource(provider.icon),
                        contentDescription = stringResource(provider.description),
                        modifier = Modifier.size(40.dp).clip(RoundedCornerShape(6.dp)).background(colors.background),
                    )
                }
            }
        }
    }
}
