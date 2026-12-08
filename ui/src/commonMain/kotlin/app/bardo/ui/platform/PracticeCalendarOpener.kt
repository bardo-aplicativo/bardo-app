package app.bardo.ui.platform

import androidx.compose.runtime.Composable
import app.bardo.tutoring.personalization.PracticeReminder

/**
 * Opens a calendar with the practice filled in (decided on 2026-12-05): the phone's calendar app on
 * Android, Google Agenda's page on the site. The student saves it there; the app never writes in the
 * calendar by itself. Gives a function of (reminder, title, description).
 */
@Composable
expect fun rememberPracticeCalendar(): (PracticeReminder, String, String) -> Unit
