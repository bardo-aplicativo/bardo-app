package app.bardo.ui.parts

import org.jetbrains.compose.resources.DrawableResource

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.bardo.ui.resources.*
import app.bardo.ui.components.BackArrowButton
import app.bardo.ui.theme.SmallButtonStyle

/**
 * Top of the "Partes do violão" screens: "Módulo 1: Conhecendo o Violão" and, under it, [subtitle]
 * ("Partes do violão", or the tutorial on the exercise). The arrow goes back.
 */
@Composable
internal fun PartsHeader(subtitle: String, onBack: () -> Unit, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth()) {
        BackArrowButton(onClick = onBack, modifier = Modifier.align(Alignment.TopStart))
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 56.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = stringResource(Res.string.parts_module_title),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onTertiary,
                textAlign = TextAlign.Center,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onTertiary,
                textAlign = TextAlign.Center,
            )
        }
    }
}

/** Figma: the small rounded buttons ("Assistir", "Exercícios", "Próxima aula"), 29 tall. */
@Composable
internal fun SmallPillButton(
    text: String,
    container: Color,
    content: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    width: Dp? = 160.dp,
    icon: DrawableResource? = null,
) {
    Button(
        onClick = onClick,
        modifier = (if (width != null) modifier.width(width) else modifier).height(29.dp),
        shape = RoundedCornerShape(11.dp),
        colors = ButtonDefaults.buttonColors(containerColor = container, contentColor = content),
        contentPadding = PaddingValues(horizontal = 8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
            if (icon != null) {
                Icon(painterResource(icon), contentDescription = null, tint = content, modifier = Modifier.size(width = 9.dp, height = 11.dp))
                Spacer(Modifier.width(6.dp))
            }
            Text(text, style = SmallButtonStyle, textAlign = TextAlign.Center)
        }
    }
}

/** The dark-teal circle drawn behind the pigeon in "Sua vez!". */
@Composable
internal fun DarkCircle(size: Dp, modifier: Modifier = Modifier) {
    Box(modifier.size(size).background(MaterialTheme.colorScheme.tertiaryContainer, CircleShape))
}
