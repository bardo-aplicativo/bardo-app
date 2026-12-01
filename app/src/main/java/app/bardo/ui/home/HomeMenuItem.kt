package app.bardo.ui.home

import androidx.annotation.StringRes
import app.bardo.R

/** The items of the Home menu that do not have a screen yet: tapping them shows "chega em breve". */
enum class HomeMenuItem(@StringRes val label: Int) {
    PROFILE(R.string.menu_my_profile),
    MY_ACCOUNT(R.string.menu_my_account),
    TUNER(R.string.menu_tuner),
    LIBRARY(R.string.menu_library),
    FAQ(R.string.menu_faq),
}
