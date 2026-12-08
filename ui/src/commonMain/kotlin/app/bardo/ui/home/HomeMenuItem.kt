package app.bardo.ui.home

import org.jetbrains.compose.resources.StringResource

import app.bardo.ui.resources.*

/**
 * The items of the Home menu. "Afinador" opens the tuner; the others have no screen yet and show
 * "chega em breve" (CLAUDE.md, section 13).
 */
enum class HomeMenuItem(val label: StringResource) {
    PROFILE(Res.string.menu_my_profile),
    MY_ACCOUNT(Res.string.menu_my_account),
    TUNER(Res.string.menu_tuner),
    LIBRARY(Res.string.menu_library),
    FAQ(Res.string.menu_faq),
}
