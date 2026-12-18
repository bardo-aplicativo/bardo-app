package app.bardo.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.dp

/** Whether the window is short (under 480 dp high), as a phone lying down: lesson paths then use lower cards. */
@Composable
internal fun isShortWindow(): Boolean {
    val height = LocalWindowInfo.current.containerSize.height
    return with(LocalDensity.current) { height.toDp() } < SHORT_WINDOW
}

private val SHORT_WINDOW = 480.dp

/** Whether the window is narrow (under 400 dp wide), as a small phone standing up: chips get smaller. */
@Composable
internal fun isNarrowWindow(): Boolean {
    val width = LocalWindowInfo.current.containerSize.width
    return with(LocalDensity.current) { width.toDp() } < NARROW_WINDOW
}

private val NARROW_WINDOW = 400.dp

/** Whether the window is tall (800 dp high or more), as a tablet standing up: drawings can grow into the free space. */
@Composable
internal fun isTallWindow(): Boolean {
    val height = LocalWindowInfo.current.containerSize.height
    return with(LocalDensity.current) { height.toDp() } >= TALL_WINDOW
}

private val TALL_WINDOW = 800.dp

/** Whether the window is wide (700 dp wide or more), as a tablet or a computer: drawings can grow taller to keep their shape. */
@Composable
internal fun isWideWindow(): Boolean {
    val width = LocalWindowInfo.current.containerSize.width
    return with(LocalDensity.current) { width.toDp() } >= WIDE_WINDOW
}

private val WIDE_WINDOW = 700.dp
