package app.bardo.ui.components

import org.jetbrains.compose.resources.DrawableResource

import org.jetbrains.compose.resources.StringResource

import app.bardo.ui.resources.*

/** The "Ou entrar com" buttons. None of them works yet (no server); tapping shows "em breve". */
enum class SocialProvider(
    val icon: DrawableResource,
    val brand: StringResource,
    val description: StringResource,
) {
    GOOGLE(Res.drawable.ic_google, Res.string.brand_google, Res.string.sign_in_with_google),
    APPLE(Res.drawable.ic_apple, Res.string.brand_apple, Res.string.sign_in_with_apple),
    FACEBOOK(Res.drawable.ic_facebook, Res.string.brand_facebook, Res.string.sign_in_with_facebook),
}
