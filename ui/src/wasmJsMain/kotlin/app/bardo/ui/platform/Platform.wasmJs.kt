package app.bardo.ui.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import app.bardo.tutoring.personalization.PracticeReminder
import app.bardo.ui.resources.Res
import app.bardo.ui.resources.web_mic_denied
import kotlin.time.Duration.Companion.minutes
import kotlin.time.ExperimentalTime
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.StringResource

/**
 * The site's "Back": the browser's Back button, the Esc key and the "Voltar" over the videos. The
 * newest screen that asked handles it, as on Android.
 */
object WebBack {
    private val handlers = mutableListOf<BackEntry>()

    internal class BackEntry(var enabled: Boolean, var onBack: () -> Unit)

    internal fun add(entry: BackEntry) {
        handlers += entry
    }

    internal fun remove(entry: BackEntry) {
        handlers -= entry
    }

    /** Runs the newest enabled handler. Returns false if no screen wanted it. */
    fun press(): Boolean {
        val entry = handlers.lastOrNull { it.enabled } ?: return false
        entry.onBack()
        return true
    }
}

@Composable
actual fun PlatformBackHandler(enabled: Boolean, onBack: () -> Unit) {
    val current by rememberUpdatedState(onBack)
    val entry = remember { WebBack.BackEntry(enabled) { current() } }
    entry.enabled = enabled
    DisposableEffect(entry) {
        WebBack.add(entry)
        onDispose { WebBack.remove(entry) }
    }
}

@Composable
actual fun rememberMicrophoneAccess(askAtOnce: Boolean): MicrophoneAccess = MicrophoneAccess(
    granted = BrowserMicrophone.allowed,
    denied = BrowserMicrophone.denied,
    ask = BrowserMicrophone::allow,
)

actual val micDeniedMessage: StringResource get() = Res.string.web_mic_denied

/** Google Agenda's page, in a new tab, with the practice filled in; the student saves it there. */
@Composable
actual fun rememberPracticeCalendar(): (PracticeReminder, String, String) -> Unit = { reminder, title, description ->
    openInNewTab(googleCalendarUrl(reminder, title, description, browserTimeZone()))
}

/** The address of Google Agenda's "new event" page for [reminder], in the student's time zone [zone]. */
@OptIn(ExperimentalTime::class)
internal fun googleCalendarUrl(reminder: PracticeReminder, title: String, description: String, zone: String): String {
    val tz = runCatching { TimeZone.of(zone) }.getOrDefault(TimeZone.currentSystemDefault())
    val start = reminder.start
    val end = (start.toInstant(tz) + reminder.durationMinutes.minutes).toLocalDateTime(tz)
    return "https://calendar.google.com/calendar/render?action=TEMPLATE" +
        "&text=" + encode(title) +
        "&details=" + encode(description) +
        "&dates=" + stamp(start) + "/" + stamp(end) +
        "&ctz=" + encode(zone) +
        "&recur=" + encode("RRULE:" + reminder.recurrence)
}

private fun stamp(t: LocalDateTime): String =
    t.year.toString().padStart(4, '0') + two(t.month.ordinal + 1) + two(t.day) + "T" + two(t.hour) + two(t.minute) + "00"

private fun two(n: Int) = n.toString().padStart(2, '0')

private fun encode(text: String): String = encodeUriComponent(text)

private fun encodeUriComponent(text: String): String = js("encodeURIComponent(text)")

private fun browserTimeZone(): String = js("(Intl.DateTimeFormat().resolvedOptions().timeZone || 'UTC')")

private fun openInNewTab(url: String): Unit = js("{ window.open(url, '_blank', 'noopener'); }")

/** In the browser, a computer is the usual case; a phone shows the hint too, which does no harm. */
@Composable
actual fun hasKeyboard(): Boolean = true

/** The browser's prefers-reduced-motion, read once per screen. */
@Composable
actual fun reduceMotion(): Boolean = remember { prefersReducedMotion() }

private fun prefersReducedMotion(): Boolean =
    js("(typeof window !== 'undefined' && !!window.matchMedia && window.matchMedia('(prefers-reduced-motion: reduce)').matches)")
