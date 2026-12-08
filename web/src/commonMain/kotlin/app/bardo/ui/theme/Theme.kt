package app.bardo.ui.theme

// COPY of app/src/main/java/app/bardo/ui/theme/Theme.kt for the web version (CLAUDE.md, section 17).

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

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

/** The app theme, as on Android: always light, with the Bardo palette and fonts. */
@Composable
fun BardoTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = BardoColorScheme,
        typography = bardoTypography(),
        content = content,
    )
}
