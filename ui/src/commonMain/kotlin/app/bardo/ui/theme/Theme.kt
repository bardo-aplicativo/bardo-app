package app.bardo.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

// How the Figma colours map to Material roles (used by every screen):
//   primary   = teal        -> links, highlighted text, splash background
//   secondary = yellow      -> main buttons ("Entrar", "Avançar"...)
//   tertiary  = dark teal   -> titles and the left panel of the login screens
//   tertiaryContainer       -> answer buttons on the dark teal questionnaire screens
//   surfaceVariant          -> text field background, "Não" button
//   inverseOnSurface        -> light grey text and lines on dark teal (Home module titles, dividers)
private val BardoColorScheme = lightColorScheme(
    primary = BardoTeal,
    onPrimary = BardoWhite,
    secondary = BardoYellow,
    onSecondary = BardoBlack,
    tertiary = BardoTealDark,
    onTertiary = BardoWhite,
    tertiaryContainer = BardoTealDeepest,
    onTertiaryContainer = BardoWhite,
    background = BardoWhite,
    onBackground = BardoBlack,
    surface = BardoWhite,
    onSurface = BardoBlack,
    surfaceVariant = BardoInputGray,
    onSurfaceVariant = BardoBlack,
    inverseOnSurface = BardoLightGray,
    outline = BardoNeutralGray,
    outlineVariant = BardoNeutralGray,
    error = BardoErrorRed,
    onError = BardoWhite,
)

/**
 * The app theme. Always light: the Figma file has no dark version yet, and the phone's own colours
 * ("dynamic color") are off so every phone shows the Bardo palette.
 */
@Composable
fun BardoTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = BardoColorScheme,
        typography = Typography,
        content = content,
    )
}
