package app.bardo.ui.home

import androidx.annotation.StringRes

/** A group of cards on the Home, under a title such as "Módulo 1 - Conhecendo o violão". */
data class HomeModule(@StringRes val title: Int, val lessons: List<HomeLessonCard>)
