package app.bardo.ui.home

import org.jetbrains.compose.resources.DrawableResource

import org.jetbrains.compose.resources.StringResource

import app.bardo.tutoring.lesson.LessonId

/**
 * One card of the Home, as drawn in Figma: photo, level ("Básico"), title and progress ("1/3").
 *
 * @property total null shows "X", as the Figma drawing does when the number of lessons is not known.
 * @property photo null shows a provisional picture until the Interface team delivers the photos.
 * @property opens the lesson the card opens; null keeps the card as a drawing only (CLAUDE.md, section 13).
 * @property opensTuner the card opens the tuner ("Afinando o violão", decided on 2026-12-01).
 * @property opensGuidedPhrase the card opens the free study of a phrase ("Guitarra guiada", decided on 2026-12-14).
 * @property showsPartsProgress the stars and the "1/3" come from the student's "Partes do violão" (decided on 2026-12-04).
 */
data class HomeLessonCard(
    val level: StringResource,
    val title: StringResource,
    val done: Int,
    val total: Int?,
    val stars: Int = 0,
    val photo: DrawableResource? = null,
    val opens: LessonId? = null,
    val opensTuner: Boolean = false,
    val opensGuidedPhrase: Boolean = false,
    val showsPartsProgress: Boolean = false,
)
