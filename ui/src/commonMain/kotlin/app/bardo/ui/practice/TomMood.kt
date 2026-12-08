package app.bardo.ui.practice

import org.jetbrains.compose.resources.DrawableResource

import app.bardo.ui.resources.*

/** The faces of Tom in the lesson screens (Figma page "Tela de lição"). */
enum class TomMood(val drawable: DrawableResource) {
    /** Listening, waiting ("CABEÇA TOM ORIGINAL"). */
    CALM(Res.drawable.img_tom_head_calm),

    /** A string came out right ("CABEÇA TOM FELIZ"). */
    HAPPY(Res.drawable.img_tom_head_happy),

    /** A string did not come out right ("CABEÇA TOM CONFUSO"). */
    CONFUSED(Res.drawable.img_tom_head_confused),
}
