package app.bardo.ui.practice

import androidx.compose.runtime.staticCompositionLocalOf

/**
 * The unit of the song path a play-along pass belongs to (since 2026-12-18): [wasDone] says whether the
 * unit was already done when the pass began, and [isDone] reads it again once the pass's stars are saved,
 * so the end of the pass can say "Unidade concluída!".
 */
data class UnitMilestone(val title: String, val wasDone: Boolean, val isDone: () -> Boolean)

/** The unit of the song being played; null for a song that is not on the path. */
val LocalUnitMilestone = staticCompositionLocalOf<UnitMilestone?> { null }
