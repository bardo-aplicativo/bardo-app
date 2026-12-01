package app.bardo.ui.home

import androidx.annotation.StringRes
import app.bardo.R

/**
 * The items of the Home menu. "Afinador" opens the tuner; the others have no screen yet and show
 * "chega em breve" (CLAUDE.md, section 13).
 */
enum class HomeMenuItem(@StringRes val label: Int) {
    PROFILE(R.string.menu_my_profile),
    MY_ACCOUNT(R.string.menu_my_account),
    TUNER(R.string.menu_tuner),
    LIBRARY(R.string.menu_library),
    FAQ(R.string.menu_faq),
}
