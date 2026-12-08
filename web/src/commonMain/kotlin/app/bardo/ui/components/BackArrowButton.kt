package app.bardo.ui.components

// COPY of app/src/main/java/app/bardo/ui/components/BackArrowButton.kt for the web version, until the screens move to a module
// shared by Android and the browser (CLAUDE.md, section 17). Change both files together.

import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.unit.dp
import app.bardo.web.resources.*

/** The white arrow at the top left of the login screens (Figma "seta", 53 x 53). */
@Composable
fun BackArrowButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    IconButton(onClick = onClick, modifier = modifier.size(53.dp)) {
        Icon(
            painter = painterResource(Res.drawable.ic_arrow_back),
            contentDescription = stringResource(Res.string.back),
            tint = MaterialTheme.colorScheme.onTertiary,
            modifier = Modifier.size(53.dp),
        )
    }
}
