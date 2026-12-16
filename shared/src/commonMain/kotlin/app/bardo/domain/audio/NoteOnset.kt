package app.bardo.domain.audio

/**
 * One note plucked, as [NoteOnsetListener] heard it.
 *
 * @property atSeconds when it was plucked, in seconds since the listener started hearing.
 * @property frequencyHz the note it gave; null when no clear note came out (a muted string, a knock).
 */
data class NoteOnset(val atSeconds: Double, val frequencyHz: Double?)
