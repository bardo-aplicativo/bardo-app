package app.bardo.ui.components

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import app.bardo.R

/** The "Ou entrar com" buttons. None of them works yet (no server); tapping shows "em breve". */
enum class SocialProvider(
    @param:DrawableRes val icon: Int,
    @param:StringRes val brand: Int,
    @param:StringRes val description: Int,
) {
    GOOGLE(R.drawable.ic_google, R.string.brand_google, R.string.sign_in_with_google),
    APPLE(R.drawable.ic_apple, R.string.brand_apple, R.string.sign_in_with_apple),
    FACEBOOK(R.drawable.ic_facebook, R.string.brand_facebook, R.string.sign_in_with_facebook),
}
