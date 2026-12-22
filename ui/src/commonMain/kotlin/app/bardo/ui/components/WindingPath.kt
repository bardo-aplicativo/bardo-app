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
 *
 * With [stagger] (a low, wide window: a computer), an item that sits beside the one before it, with no
 * overlap, starts higher, halfway down that one, so the path climbs down like a staircase and more items
 * fit on the screen (2026-12-19). It never starts above the bottom of an earlier item it would overlap.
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
    stagger: Boolean = false,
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
        val xs = placeables.mapIndexed { i, p ->
            val room = ((width - p.width) / 2).coerceAtLeast(0)
            val swing = minOf(room, maxSwing.roundToPx())
            val side = when (i % 4) { 1 -> 1; 3 -> -1; else -> 0 }
            (width - p.width) / 2 + side * swing
        }
        val ys = IntArray(placeables.size)
        for (k in 1 until placeables.size) {
            val before = placeables[k - 1]
            ys[k] = if (!stagger) {
                ys[k - 1] + before.height + gapPx
            } else {
                var top = ys[k - 1] + before.height / 2
                for (j in 0 until k) {
                    val apart = xs[k] >= xs[j] + placeables[j].width + gapPx || xs[j] >= xs[k] + placeables[k].width + gapPx
                    if (!apart) top = maxOf(top, ys[j] + placeables[j].height + gapPx)
                }
                top
            }
        }
        val height = placeables.indices.maxOfOrNull { ys[it] + placeables[it].height } ?: 0
        layout(width, height) {
            val newCentres = ArrayList<Offset>(placeables.size)
            placeables.forEachIndexed { i, p ->
                p.place(xs[i], ys[i])
                newCentres += Offset(xs[i] + p.width / 2f, ys[i] + p.height / 2f)
            }
            if (newCentres != centres.toList()) {
                centres.clear()
                centres.addAll(newCentres)
            }
        }
    }
}
