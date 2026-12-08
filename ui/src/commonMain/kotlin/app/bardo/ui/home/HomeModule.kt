package app.bardo.ui.home

import org.jetbrains.compose.resources.StringResource


/**
 * A group of cards on the Home, under a title such as "Módulo 1 - Conhecendo o violão".
 *
 * @property needsModuleOne greyed out and closed until the student has the three stars of
 *   "Partes do violão" (decided on 2026-12-04).
 */
data class HomeModule(val title: StringResource, val lessons: List<HomeLessonCard>, val needsModuleOne: Boolean = false)
