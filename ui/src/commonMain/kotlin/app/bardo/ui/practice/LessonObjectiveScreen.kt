package app.bardo.ui.practice

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.unit.dp
import app.bardo.ui.resources.*
import app.bardo.ui.components.AdaptivePanes
import app.bardo.ui.components.BackArrowButton
import app.bardo.ui.components.BardoPrimaryButton

/** Stage 1 of the guided lesson: what the student will do in this lesson. */
@Composable
fun LessonObjectiveScreen(onStart: () -> Unit, onExit: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(Modifier.fillMaxSize(), color = colors.tertiary, contentColor = colors.onTertiary) {
        AdaptivePanes(
            modifier = Modifier.fillMaxSize().safeDrawingPadding().padding(16.dp),
            start = {
                LessonTitleRow(onExit)
                TomHead(TomMood.HAPPY, Modifier.size(180.dp).align(Alignment.CenterHorizontally))
            },
            end = {
                Text(stringResource(Res.string.guided_objective_title), style = MaterialTheme.typography.titleLarge, color = colors.inverseOnSurface)
                val chord = LocalChordLesson.current.chord
                val fingers = chord.playOrder.mapNotNull { it.finger }.sorted()
                listOf(
                    stringResource(Res.string.guided_objective_item_see, chordName(chord), chord.symbol),
                    if (fingers.size == 1) stringResource(Res.string.guided_objective_item_finger, fingers[0].toString())
                    else stringResource(Res.string.guided_objective_item_fingers, fingers.dropLast(1).joinToString(", ") + stringResource(Res.string.practice_and) + fingers.last()),
                    stringResource(Res.string.guided_objective_item_strings),
                    stringResource(Res.string.guided_objective_item_play_along),
                ).forEach { BulletText(it) }
                BardoPrimaryButton(text = stringResource(Res.string.guided_objective_start), onClick = onStart)
            },
        )
    }
}

/** The back arrow and the chord's name ("Mi menor"), on top of the stages that do not have their own header. */
@Composable
internal fun LessonTitleRow(onExit: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        BackArrowButton(onClick = onExit)
        Text(
            chordName(LocalChordLesson.current.chord),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.inverseOnSurface,
            modifier = Modifier.padding(start = 12.dp),
        )
    }
}

@Composable
internal fun BulletText(text: String) {
    Row {
        Text("•", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.secondary, modifier = Modifier.padding(end = 8.dp))
        Text(text, style = MaterialTheme.typography.bodyLarge)
    }
}
