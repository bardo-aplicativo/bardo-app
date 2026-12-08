package app.bardo.ui.personalization

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.provider.CalendarContract
import android.widget.Toast
import app.bardo.tutoring.personalization.PracticeReminder
import kotlin.time.ExperimentalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant

/** The Google Calendar app, tried first; any other calendar app works too. */
private const val GOOGLE_CALENDAR = "com.google.android.calendar"

/**
 * Opens the phone's calendar with the practice filled in (decided on 2026-12-05). The student taps
 * "Salvar" there: the app needs no calendar permission, no Google login and no new library, and
 * never writes in the calendar by itself.
 */
object PracticeCalendar {

    /** [noCalendar] is shown when the phone has no calendar app. */
    @OptIn(ExperimentalTime::class)
    fun open(context: Context, reminder: PracticeReminder, title: String, description: String, noCalendar: String) {
        val begin = reminder.start.toInstant(TimeZone.currentSystemDefault()).toEpochMilliseconds()
        val end = begin + reminder.durationMinutes * 60_000L
        val intent = Intent(Intent.ACTION_INSERT)
            .setData(CalendarContract.Events.CONTENT_URI)
            .putExtra(CalendarContract.Events.TITLE, title)
            .putExtra(CalendarContract.Events.DESCRIPTION, description)
            .putExtra(CalendarContract.Events.RRULE, reminder.recurrence)
            .putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, begin)
            .putExtra(CalendarContract.EXTRA_EVENT_END_TIME, end)
            .putExtra(CalendarContract.Events.HAS_ALARM, 1)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            context.startActivity(Intent(intent).setPackage(GOOGLE_CALENDAR))
        } catch (_: ActivityNotFoundException) {
            try {
                context.startActivity(intent)
            } catch (_: ActivityNotFoundException) {
                Toast.makeText(context, noCalendar, Toast.LENGTH_LONG).show()
            }
        }
    }
}
