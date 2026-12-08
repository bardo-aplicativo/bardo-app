package app.bardo.ui.practice

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.painterResource

/** Tom's head, changing face with a little jump (Figma "Lição-foco", "Lição-certo", "Lição-errado"). Decoration only. */
@Composable
fun TomHead(mood: TomMood, modifier: Modifier = Modifier) {
    AnimatedContent(
        targetState = mood,
        transitionSpec = { (fadeIn() + scaleIn(initialScale = 0.8f)) togetherWith fadeOut() },
        label = "Tom",
        modifier = modifier,
    ) { face ->
        Image(painterResource(face.drawable), contentDescription = null)
    }
}
