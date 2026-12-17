package app.bardo.domain.audio

/**
 * One note plucked, as [NoteOnsetListener] heard it.
 *
 * @property atSeconds when it was plucked, in seconds since the listener started hearing.
 * @property frequencyHz the note it gave; null when no clear note came out (a muted string, a knock).
 * @property levelDb how loud it was (RMS of the windows looked at, in dB, 0 = full scale).
 * @property underTrack since 2026-12-17: not louder than the reference track in the speaker by
 *   [StrumEcho.MARGIN_DB], so it may be only the track: it must not count as the student's note.
 */
data class NoteOnset(
    val atSeconds: Double,
    val frequencyHz: Double?,
    val levelDb: Double = 0.0,
    val underTrack: Boolean = false,
)
