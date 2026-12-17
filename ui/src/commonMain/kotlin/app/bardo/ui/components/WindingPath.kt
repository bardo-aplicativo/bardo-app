package app.bardo.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * A lesson path, as in game-like learning apps: the items one under the other, swinging left, centre,
 * right, centre…, joined by a dashed trail. A stretch of the trail is [doneColor] when [done] says the
 * item it leaves from was practised, [todoColor] otherwise. On a narrow screen the swing shrinks, so the
 * items never leave the screen.
 */
@Composable
fun WindingPath(
    count: Int,
    done: (Int) -> Boolean,
    doneColor: Color,
    todoColor: Color,
    modifier: Modifier = Modifier,
    gap: Dp = 36.dp,
    maxSwing: Dp = 210.dp,
    item: @Composable (Int) -> Unit,
) {
    val centres = remember { mutableStateListOf<Offset>() }
    Layout(
        content = { repeat(count) { item(it) } },
        modifier = modifier.drawBehind {
            val width = 10.dp.toPx()
            val dash = PathEffect.dashPathEffect(floatArrayOf(18.dp.toPx(), 14.dp.toPx()))
            for (i in 0 until centres.size - 1) {
                val a = centres[i]
                val b = centres[i + 1]
                val midY = (a.y + b.y) / 2
                val path = Path().apply {
                    moveTo(a.x, a.y)
                    cubicTo(a.x, midY, b.x, midY, b.x, b.y)
                }
                drawPath(path, if (done(i)) doneColor else todoColor, style = Stroke(width, cap = StrokeCap.Round, pathEffect = dash))
            }
        },
    ) { measurables, constraints ->
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val placeables = measurables.map { it.measure(loose) }
        val width = constraints.maxWidth
        val gapPx = gap.roundToPx()
        val height = placeables.sumOf { it.height } + gapPx * (placeables.size - 1).coerceAtLeast(0)
        val xs = placeables.mapIndexed { i, p ->
            val room = ((width - p.width) / 2).coerceAtLeast(0)
            val swing = minOf(room, maxSwing.roundToPx())
            val side = when (i % 4) { 1 -> 1; 3 -> -1; else -> 0 }
            (width - p.width) / 2 + side * swing
        }
        layout(width, height) {
            var y = 0
            val newCentres = ArrayList<Offset>(placeables.size)
            placeables.forEachIndexed { i, p ->
                p.place(xs[i], y)
                newCentres += Offset(xs[i] + p.width / 2f, y + p.height / 2f)
                y += p.height + gapPx
            }
            if (newCentres != centres.toList()) {
                centres.clear()
                centres.addAll(newCentres)
            }
        }
    }
}
