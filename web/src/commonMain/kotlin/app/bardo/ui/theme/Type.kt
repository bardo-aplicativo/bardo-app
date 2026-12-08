package app.bardo.ui.theme

// COPY of the text styles in app/src/main/java/app/bardo/ui/theme/Type.kt that the web screens use
// (CLAUDE.md, section 17). In Compose Multiplatform a font file is read inside a composable, so the
// styles are built by functions instead of being plain values.

import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import app.bardo.web.resources.Res
import app.bardo.web.resources.fredoka
import app.bardo.web.resources.inter
import app.bardo.web.resources.onest
import org.jetbrains.compose.resources.Font
import org.jetbrains.compose.resources.FontResource

/** The three families, from the variable fonts of the Android app (SIL Open Font License 1.1). */
class BardoFonts(val fredoka: FontFamily, val onest: FontFamily, val inter: FontFamily)

@Composable
private fun variableFont(res: FontResource, weight: FontWeight) =
    Font(res, weight, variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight)))

@Composable
fun bardoFonts(): BardoFonts {
    val fredoka = FontFamily(variableFont(Res.font.fredoka, FontWeight.SemiBold))
    val onest = FontFamily(
        variableFont(Res.font.onest, FontWeight.Normal),
        variableFont(Res.font.onest, FontWeight.SemiBold),
    )
    val inter = FontFamily(
        variableFont(Res.font.inter, FontWeight.Light),
        variableFont(Res.font.inter, FontWeight.Normal),
        variableFont(Res.font.inter, FontWeight.SemiBold),
        variableFont(Res.font.inter, FontWeight.Bold),
    )
    return remember(fredoka, onest, inter) { BardoFonts(fredoka, onest, inter) }
}

@Composable
fun bardoTypography(): Typography {
    val f = bardoFonts()
    return remember(f) {
        Typography(
            headlineLarge = TextStyle(fontFamily = f.fredoka, fontWeight = FontWeight.SemiBold, fontSize = 32.sp, lineHeight = 38.4.sp),
            headlineMedium = TextStyle(fontFamily = f.fredoka, fontWeight = FontWeight.SemiBold, fontSize = 28.sp, lineHeight = 36.4.sp),
            headlineSmall = TextStyle(fontFamily = f.fredoka, fontWeight = FontWeight.SemiBold, fontSize = 24.sp, lineHeight = 28.8.sp),
            bodyLarge = TextStyle(fontFamily = f.onest, fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 19.2.sp, letterSpacing = 0.02.em),
            bodyMedium = TextStyle(fontFamily = f.onest, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 18.sp),
            titleMedium = TextStyle(fontFamily = f.inter, fontWeight = FontWeight.SemiBold, fontSize = 18.sp, lineHeight = 24.sp),
            titleSmall = TextStyle(fontFamily = f.inter, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 19.2.sp),
            titleLarge = TextStyle(fontFamily = f.inter, fontWeight = FontWeight.Normal, fontSize = 22.sp, lineHeight = 30.8.sp),
            labelLarge = TextStyle(fontFamily = f.onest, fontWeight = FontWeight.SemiBold, fontSize = 20.sp, lineHeight = 24.sp),
            labelMedium = TextStyle(fontFamily = f.onest, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 24.sp),
        )
    }
}

/** Figma tuner: the note letters on the pegs (D, A, E...). */
@Composable
fun pegLetterStyle() = TextStyle(fontFamily = bardoFonts().onest, fontWeight = FontWeight.SemiBold, fontSize = 26.sp, lineHeight = 26.sp)

/** Figma tuner: the small "6" and "1" next to the two E pegs. */
@Composable
fun pegNumberStyle() = TextStyle(fontFamily = bardoFonts().onest, fontWeight = FontWeight.SemiBold, fontSize = 11.sp, lineHeight = 11.sp)
