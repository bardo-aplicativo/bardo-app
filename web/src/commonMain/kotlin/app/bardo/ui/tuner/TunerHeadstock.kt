package app.bardo.ui.tuner

// COPY of app/src/main/java/app/bardo/ui/tuner/TunerHeadstock.kt for the web version, until the screens move to a module
// shared by Android and the browser (CLAUDE.md, section 17). Change both files together.

import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.style.BaselineShift
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import app.bardo.web.resources.*
import app.bardo.domain.GuitarString
import app.bardo.ui.theme.pegLetterStyle
import app.bardo.ui.theme.pegNumberStyle
import app.bardo.ui.theme.TunerColors
import kotlin.math.PI
import kotlin.math.sin

// The picture of the guitar head, in its own units (Figma "image 41": 348 x 522).
private const val ART_WIDTH = 348f
private const val ART_HEIGHT = 522f
private const val PEG_SIZE = 64f
private const val CHANGE_MILLIS = 350

/** Where each peg is in the picture (its centre) and which layers draw it. */
private class PegSpot(
    val string: GuitarString,
    val centerX: Float,
    val centerY: Float,
    val peg: DrawableResource,
    val line: DrawableResource,
    val name: StringResource,
)

private val spots = listOf(
    PegSpot(GuitarString.SIXTH, 35f, 330f, Res.drawable.img_tuner_peg_6, Res.drawable.img_tuner_string_6, Res.string.tuner_string_6),
    PegSpot(GuitarString.FIFTH, 35f, 236.5f, Res.drawable.img_tuner_peg_5, Res.drawable.img_tuner_string_5, Res.string.tuner_string_5),
    PegSpot(GuitarString.FOURTH, 35.5f, 143f, Res.drawable.img_tuner_peg_4, Res.drawable.img_tuner_string_4, Res.string.tuner_string_4),
    PegSpot(GuitarString.THIRD, 313f, 143f, Res.drawable.img_tuner_peg_3, Res.drawable.img_tuner_string_3, Res.string.tuner_string_3),
    PegSpot(GuitarString.SECOND, 313f, 236.5f, Res.drawable.img_tuner_peg_2, Res.drawable.img_tuner_string_2, Res.string.tuner_string_2),
    PegSpot(GuitarString.FIRST, 313f, 330f, Res.drawable.img_tuner_peg_1, Res.drawable.img_tuner_string_1, Res.string.tuner_string_1),
)

/** The Portuguese name of a string, as the tuner says it ("Ré", "Mi grave"...). */
fun tunerStringName(string: GuitarString): StringResource = spots.first { it.string == string }.name

/**
 * The guitar head of the tuner (348 x 522): the string being tuned and its peg are teal. Tapping a
 * peg chooses its string; the change is animated: the colours move from one string to the other,
 * the new peg bounces and the new string shakes a little, as if it had been plucked.
 */
@Composable
fun TunerHeadstock(selected: GuitarString, onSelect: (GuitarString) -> Unit, modifier: Modifier = Modifier) {
    Box(modifier.size(ART_WIDTH.dp, ART_HEIGHT.dp).selectableGroup()) {
        Image(
            painter = painterResource(Res.drawable.img_tuner_headstock),
            contentDescription = null,
            contentScale = ContentScale.FillBounds,
            modifier = Modifier.fillMaxSize(),
        )
        spots.forEach { StringLine(it, it.string == selected) }
        spots.forEach { Peg(it, it.string == selected, onSelect) }
    }
}

@Composable
private fun StringLine(spot: PegSpot, selected: Boolean) {
    val color by animateColorAsState(
        if (selected) TunerColors.selected else TunerColors.stringIdle,
        tween(CHANGE_MILLIS),
        label = "string ${spot.string.number}",
    )
    // 0 -> 1 once, when this string is chosen: a short shake that fades.
    val shake = remember { Animatable(1f) }
    LaunchedEffect(selected) {
        if (selected) {
            shake.snapTo(0f)
            shake.animateTo(1f, tween(700, easing = LinearEasing))
        }
    }
    Image(
        painter = painterResource(spot.line),
        contentDescription = null,
        contentScale = ContentScale.FillBounds,
        colorFilter = ColorFilter.tint(color),
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                val p = shake.value
                translationX = (sin(p * PI * 10) * (1 - p) * 1.6.dp.toPx()).toFloat()
            },
    )
}

@Composable
private fun Peg(spot: PegSpot, selected: Boolean, onSelect: (GuitarString) -> Unit) {
    val fill by animateColorAsState(if (selected) TunerColors.selected else TunerColors.pegIdle, tween(CHANGE_MILLIS), label = "peg")
    val letterColor by animateColorAsState(
        if (selected) TunerColors.letterSelected else TunerColors.letterIdle,
        tween(CHANGE_MILLIS),
        label = "letter",
    )
    val scale = remember { Animatable(1f) }
    LaunchedEffect(selected) {
        if (selected) {
            scale.animateTo(1.15f, tween(140))
            scale.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow))
        }
    }
    val origin = TransformOrigin(spot.centerX / ART_WIDTH, spot.centerY / ART_HEIGHT)
    Image(
        painter = painterResource(spot.peg),
        contentDescription = null,
        contentScale = ContentScale.FillBounds,
        colorFilter = ColorFilter.tint(fill),
        modifier = Modifier.fillMaxSize().graphicsLayer {
            scaleX = scale.value
            scaleY = scale.value
            transformOrigin = origin
        },
    )

    val name = stringResource(spot.name)
    val description = stringResource(Res.string.tuner_peg_description, spot.string.number, name)
    val letter = spot.string.openNote.take(1)
    val numberStyle = pegNumberStyle()
    // Two pegs are "E": a small number tells them apart, as in Figma (E₆ and E₁).
    val needsNumber = GuitarString.entries.count { it.openNote.take(1) == letter } > 1
    Box(
        modifier = Modifier
            .offset((spot.centerX - PEG_SIZE / 2).dp, (spot.centerY - PEG_SIZE / 2).dp)
            .size(PEG_SIZE.dp)
            .graphicsLayer { scaleX = scale.value; scaleY = scale.value }
            .selectable(selected = selected, role = Role.RadioButton, onClick = { onSelect(spot.string) })
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = buildAnnotatedString {
                append(letter)
                if (needsNumber) {
                    withStyle(SpanStyle(fontSize = numberStyle.fontSize, fontFamily = numberStyle.fontFamily, baselineShift = BaselineShift(-0.15f))) {
                        append(spot.string.number.toString())
                    }
                }
            },
            style = pegLetterStyle(),
            color = letterColor,
            modifier = Modifier.clearAndSetSemantics {}, // the peg already says "4ª corda, Ré"
        )
    }
}
