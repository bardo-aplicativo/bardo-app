package app.bardo.ui.home

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes

/**
 * One card of the Home, as drawn in Figma: photo, level ("Básico"), title and progress ("1/3").
 *
 * @property total null shows "X", as the Figma drawing does when the number of lessons is not known.
 * @property photo null shows a provisional picture until the Interface team delivers the photos.
 */
data class HomeLessonCard(
    @StringRes val level: Int,
    @StringRes val title: Int,
    val done: Int,
    val total: Int?,
    val stars: Int = 0,
    @DrawableRes val photo: Int? = null,
)
