package app.bardo.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Whether the window is short (under 480 dp high), as a phone lying down: lesson paths then use lower cards. */
@Composable
internal fun isShortWindow(): Boolean {
    val height = LocalWindowInfo.current.containerSize.height
    return with(LocalDensity.current) { height.toDp() } < SHORT_WINDOW
}

private val SHORT_WINDOW = 480.dp

/** The window's height, in dp. */
@Composable
internal fun windowHeight(): Dp {
    val height = LocalWindowInfo.current.containerSize.height
    return with(LocalDensity.current) { height.toDp() }
}

/** The window's width, in dp. */
@Composable
internal fun windowWidth(): Dp {
    val width = LocalWindowInfo.current.containerSize.width
    return with(LocalDensity.current) { width.toDp() }
}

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

/**
 * Whether the window is a computer screen (or a tablet lying down): wide (900 dp or more) and wider than
 * it is high. Lesson paths then use their lower cards too, so more than one lesson shows without scrolling
 * (2026-12-18). Until 2026-12-22 it also had to be under 1000 dp high, which left out a Full HD screen
 * (1920 x 1080): only two lessons showed there.
 */
@Composable
internal fun isLowWideWindow(): Boolean {
    val size = LocalWindowInfo.current.containerSize
    return with(LocalDensity.current) { size.width.toDp() >= LOW_WIDE_MIN_WIDTH && size.width > size.height }
}

private val LOW_WIDE_MIN_WIDTH = 900.dp

/**
 * A phone standing up (under 480 dp wide) with big system text (130% or more, WCAG 1.4.4, 2026-12-22): the text takes
 * the screen as on a small phone, so screens that put the next step first on a small phone do it here too.
 */
@Composable
internal fun isBigTextPhone(): Boolean =
    LocalDensity.current.fontScale >= BIG_TEXT_SCALE && windowWidth() < BIG_TEXT_PHONE_WIDTH

private const val BIG_TEXT_SCALE = 1.3f
private val BIG_TEXT_PHONE_WIDTH = 480.dp
