package app.bardo.ui.auth

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.bardo.R

/** Left panel of the "Esqueci a senha" screens: white logo, title and (optionally) explanation. */
@Composable
fun ForgotPasswordPanel(title: String, body: String?, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.padding(start = 76.dp, end = 24.dp),
        verticalArrangement = Arrangement.spacedBy(30.dp),
    ) {
        Image(
            painter = painterResource(R.drawable.img_logo_white),
            contentDescription = stringResource(R.string.logo_description),
            modifier = Modifier.width(222.dp),
        )
        Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
            Text(text = title, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onTertiary)
            if (body != null) {
                Text(text = body, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onTertiary)
            }
        }
    }
}
