package app.bardo.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString

/**
 * A text with arguments that are themselves loaded texts (a song title), read with getString.
 * On the web, stringResource could keep such a line empty on a screen opened first (2026-12-18).
 * Empty until the text is read, and while any text argument is still empty.
 */
@Composable
internal fun rememberFormattedString(resource: StringResource, vararg args: Any): String {
    val keys = args.toList()
    val text by produceState("", resource, keys) {
        value = if (keys.any { it is String && it.isEmpty() }) "" else getString(resource, *args)
    }
    return text
}
