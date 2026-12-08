package app.bardo.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import app.bardo.ui.resources.*
import org.jetbrains.compose.resources.Font
import org.jetbrains.compose.resources.FontResource

// Fonts and text styles read from the Figma screens. PROVISIONAL, like Color.kt (CLAUDE.md, section 6).
// The font files are variable fonts from Google Fonts (SIL Open Font License 1.1, copies in
// assets/licenses). One file per family; the weight is picked with a variation setting.
// The same styles serve Android and the site (Compose resources): a font file is read inside a
// composable, so the families and styles are composable properties.

@Composable
private fun variableFont(res: FontResource, weight: FontWeight) =
    Font(res, weight, variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight)))

/** Figma "Fredoka": titles. */
private val Fredoka: FontFamily @Composable get() = FontFamily(variableFont(Res.font.fredoka, FontWeight.SemiBold))

/** Figma "Onest": body text, labels and buttons. */
private val Onest: FontFamily @Composable get() = FontFamily(
    variableFont(Res.font.onest, FontWeight.Normal),
    variableFont(Res.font.onest, FontWeight.SemiBold),
)

/** Figma "Inter": the links "Crie uma." and "Entre aqui", and the top of the Home menu. */
private val Inter: FontFamily @Composable get() = FontFamily(
    variableFont(Res.font.inter, FontWeight.Light),
    variableFont(Res.font.inter, FontWeight.Normal),
    variableFont(Res.font.inter, FontWeight.SemiBold),
    variableFont(Res.font.inter, FontWeight.Bold),
)

// Figma "Body" has letter spacing 2 (%), i.e. 0.02em.
private val BodyLetterSpacing = 0.02.em

val Typography: Typography @Composable get() = Typography(
    // Figma "H1": "Bem vindo de volta, Usuário Bardo!"
    headlineLarge = TextStyle(fontFamily = Fredoka, fontWeight = FontWeight.SemiBold, fontSize = 32.sp, lineHeight = 38.4.sp),
    // Figma "H2": onboarding texts.
    headlineMedium = TextStyle(fontFamily = Fredoka, fontWeight = FontWeight.SemiBold, fontSize = 28.sp, lineHeight = 36.4.sp),
    // Figma "H3": "Esqueceu sua senha?", "Redefinindo sua senha".
    headlineSmall = TextStyle(fontFamily = Fredoka, fontWeight = FontWeight.SemiBold, fontSize = 24.sp, lineHeight = 28.8.sp),
    // Figma "Body".
    bodyLarge = TextStyle(fontFamily = Onest, fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 19.2.sp, letterSpacing = BodyLetterSpacing),
    // Smaller body text for messages under fields (not in Figma: error/help texts).
    bodyMedium = TextStyle(fontFamily = Onest, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 18.sp),
    // Figma "Button".
    // Figma: "Meu perfil" in the Home menu (Inter Semi Bold 18, line height 24).
    titleMedium = TextStyle(fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 18.sp, lineHeight = 24.sp),
    // Figma: "Gerenciar perfil" in the Home menu (Inter Regular 14, line height 19.2).
    titleSmall = TextStyle(fontFamily = Inter, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 19.2.sp),
    // Figma: the tuner message ("Toque a corda ‘Ré’", Inter Regular 22, line height 140%).
    titleLarge = TextStyle(fontFamily = Inter, fontWeight = FontWeight.Normal, fontSize = 22.sp, lineHeight = 30.8.sp),
    labelLarge = TextStyle(fontFamily = Onest, fontWeight = FontWeight.SemiBold, fontSize = 20.sp, lineHeight = 24.sp),
    // Figma "Body Medium": field labels ("E-mail", "Senha").
    labelMedium = TextStyle(fontFamily = Onest, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 24.sp),
)

/** Figma: "Crie uma." and "Entre aqui" (Inter Semi Bold 16, line height 16). */
val LinkSemiBoldStyle: TextStyle @Composable get() = TextStyle(fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 16.sp, letterSpacing = 0.004.em)

/** Figma tuner: the note letters on the pegs (D, A, E...). Measured from the drawing, about 26 px tall. */
val PegLetterStyle: TextStyle @Composable get() = TextStyle(fontFamily = Onest, fontWeight = FontWeight.SemiBold, fontSize = 26.sp, lineHeight = 26.sp)

/** Figma tuner: the small "6" and "1" next to the two E pegs (Onest Semi Bold 11). */
val PegNumberStyle: TextStyle @Composable get() = TextStyle(fontFamily = Onest, fontWeight = FontWeight.SemiBold, fontSize = 11.sp, lineHeight = 11.sp)

/** Figma "Partes do violão": the small buttons "Assistir", "Exercícios", "Próxima aula" and the "1/3" (Onest Semi Bold 13.57). */
val SmallButtonStyle: TextStyle @Composable get() = TextStyle(fontFamily = Onest, fontWeight = FontWeight.SemiBold, fontSize = 13.57.sp, lineHeight = 16.sp)

/** Figma "Lição Concluída!": the percentage under the arc (Inter Bold 26). */
val PercentStyle: TextStyle @Composable get() = TextStyle(fontFamily = Inter, fontWeight = FontWeight.Bold, fontSize = 26.sp, lineHeight = 30.sp)

/** Figma "Lição Concluída!": "de evolução!" (Inter Light 15.2). */
val PercentCaptionStyle: TextStyle @Composable get() = TextStyle(fontFamily = Inter, fontWeight = FontWeight.Light, fontSize = 15.2.sp, lineHeight = 18.sp)

/** Figma "Lição Concluída!": the congratulations text (Inter 20; "Parabéns!" in bold). */
val CongratsStyle: TextStyle @Composable get() = TextStyle(fontFamily = Inter, fontWeight = FontWeight.Normal, fontSize = 20.sp, lineHeight = 26.sp)
