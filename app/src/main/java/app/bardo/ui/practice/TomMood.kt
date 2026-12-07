package app.bardo.ui.practice

import androidx.annotation.DrawableRes
import app.bardo.R

/** The faces of Tom in the lesson screens (Figma page "Tela de lição"). */
enum class TomMood(@param:DrawableRes val drawable: Int) {
    /** Listening, waiting ("CABEÇA TOM ORIGINAL"). */
    CALM(R.drawable.img_tom_head_calm),

    /** A string came out right ("CABEÇA TOM FELIZ"). */
    HAPPY(R.drawable.img_tom_head_happy),

    /** A string did not come out right ("CABEÇA TOM CONFUSO"). */
    CONFUSED(R.drawable.img_tom_head_confused),
}
