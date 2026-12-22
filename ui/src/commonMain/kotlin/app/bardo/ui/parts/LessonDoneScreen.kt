package app.bardo.ui.parts

import kotlin.math.PI
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.StrokeCap
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import app.bardo.ui.resources.*
import app.bardo.ui.theme.CongratsStyle
import app.bardo.ui.theme.PercentCaptionStyle
import app.bardo.ui.theme.PercentStyle
import kotlin.math.cos
import kotlin.math.sin

/** How long the arc takes to fill. */
private const val ARC_FILL_MILLIS = 1400

/** The arc of "Lição Concluída!" in Figma: 249 x 129. */
private val ArcWidth = 249.dp
private val ArcHeight = 129.dp
private val ArcStroke = 18.dp

/** The small pigeon riding the end of the arc (Figma 843:1478): 30 x 38. */
private val RiderWidth = 30.dp
private val RiderHeight = 38.dp

/**
 * "Lição Concluída!" (Figma 843:1444 upright, 857:734 lying down). The arc fills up to [percent],
 * the part of the "Partes do violão" stars already earned, with the small pigeon riding its end.
 *
 * @param onNext "Próxima aula"; null hides it (after the last tutorial).
 */
@Composable
fun LessonDoneScreen(
    percent: Int,
    onBackToStart: () -> Unit,
    onNext: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(
        modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.tertiary)
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        // Short phones get a smaller pigeon, so the buttons stay near the first screenful.
        val short = maxHeight < 820.dp
        if (maxWidth > maxHeight) {
            Row(
                Modifier.fillMaxSize().padding(24.dp),
                horizontalArrangement = Arrangement.spacedBy(32.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Title()
                    Spacer(Modifier.height(12.dp))
                    Image(
                        painterResource(Res.drawable.img_pombo_correct),
                        contentDescription = null,
                        modifier = Modifier.size(width = 150.dp, height = 187.dp),
                    )
                }
                Column(
                    Modifier.weight(1f).verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) { Details(percent, onBackToStart, onNext) }
            }
        } else {
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Title()
                Spacer(Modifier.height(16.dp))
                Image(
                    painterResource(Res.drawable.img_pombo_correct),
                    contentDescription = null,
                    modifier = if (short) Modifier.size(width = 150.dp, height = 187.dp) else Modifier.size(width = 233.dp, height = 291.dp),
                )
                Spacer(Modifier.height(16.dp))
                Details(percent, onBackToStart, onNext)
            }
        }
    }
}

@Composable
private fun Title() {
    Text(
        text = stringResource(Res.string.parts_done_title),
        style = MaterialTheme.typography.headlineMedium,
        color = MaterialTheme.colorScheme.onTertiary,
        textAlign = TextAlign.Center,
    )
}

@Composable
private fun Details(percent: Int, onBackToStart: () -> Unit, onNext: (() -> Unit)?) {
    ProgressArc(percent)
    Spacer(Modifier.height(20.dp))
    val congrats = stringResource(Res.string.parts_done_congrats)
    val body = stringResource(Res.string.parts_done_body)
    Text(
        text = buildAnnotatedString {
            withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(congrats) }
            append(" ")
            append(body)
        },
        style = CongratsStyle,
        color = MaterialTheme.colorScheme.onTertiary,
        textAlign = TextAlign.Center,
    )
    Spacer(Modifier.height(24.dp))
    val colors = MaterialTheme.colorScheme
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SmallPillButton(
            text = stringResource(Res.string.parts_back_to_start),
            container = colors.tertiaryContainer,
            content = colors.inverseOnSurface,
            onClick = onBackToStart,
            width = null,
            modifier = Modifier.widthIn(max = 280.dp).fillMaxWidth(),
        )
        if (onNext != null) {
            SmallPillButton(
                text = stringResource(Res.string.parts_next_lesson),
                container = colors.secondary,
                content = colors.onSecondary,
                onClick = onNext,
                width = null,
                modifier = Modifier.widthIn(max = 280.dp).fillMaxWidth(),
            )
        }
    }
}

/** The half circle: light grey track, yellow up to [percent], the small pigeon at the end. */
@Composable
private fun ProgressArc(percent: Int) {
    val fill = remember { Animatable(0f) }
    LaunchedEffect(percent) {
        fill.animateTo(percent.coerceIn(0, 100) / 100f, tween(ARC_FILL_MILLIS, easing = FastOutSlowInEasing))
    }
    val track = MaterialTheme.colorScheme.inverseOnSurface
    val yellow = MaterialTheme.colorScheme.secondary
    val description = stringResource(Res.string.parts_done_percent, percent) + " " + stringResource(Res.string.parts_done_percent_caption)
    Box(
        Modifier
            .size(width = ArcWidth + RiderWidth, height = ArcHeight + RiderHeight / 2)
            .semantics(mergeDescendants = true) { contentDescription = description },
        contentAlignment = Alignment.BottomCenter,
    ) {
        Canvas(Modifier.size(ArcWidth, ArcHeight).align(Alignment.BottomCenter)) {
            val stroke = ArcStroke.toPx()
            val radius = size.width / 2 - stroke / 2
            val topLeft = Offset(stroke / 2, stroke / 2)
            val box = Size(radius * 2, radius * 2)
            drawArc(track, startAngle = 180f, sweepAngle = 180f, useCenter = false, topLeft = topLeft, size = box, style = Stroke(stroke, cap = StrokeCap.Round))
            if (fill.value > 0f) {
                drawArc(yellow, startAngle = 180f, sweepAngle = 180f * fill.value, useCenter = false, topLeft = topLeft, size = box, style = Stroke(stroke, cap = StrokeCap.Round))
            }
        }
        // The pigeon sits on the end of the yellow part.
        val angle = (180.0 + 180.0 * fill.value) * PI / 180.0
        val radiusDp = ArcWidth / 2 - ArcStroke / 2
        val centreFromBottom = ArcHeight - ArcWidth / 2 // the arc's centre, measured up from the bottom of the box
        Image(
            painterResource(Res.drawable.img_pombo_your_turn),
            contentDescription = null,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .offset(
                    x = radiusDp * cos(angle).toFloat(),
                    y = -(centreFromBottom) + radiusDp * sin(angle).toFloat() + RiderHeight / 2,
                )
                .size(RiderWidth, RiderHeight),
        )
        Column(Modifier.align(Alignment.BottomCenter).padding(bottom = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(stringResource(Res.string.parts_done_percent, percent), style = PercentStyle, color = track)
            Text(stringResource(Res.string.parts_done_percent_caption), style = PercentCaptionStyle, color = MaterialTheme.colorScheme.onTertiary)
        }
    }
}
