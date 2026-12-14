package app.bardo.ui.sound

/**
 * The sound files of the app, in `ui/src/commonMain/sounds` (decided in 2026-12-14, CLAUDE.md,
 * section 11). Where each one comes from and its license: `docs/creditos-sons.md`.
 */
enum class LessonSound(val file: String) {
    // A real acoustic guitar, one note each (University of Iowa, edited by tonejs-instruments, CC BY 3.0).
    GUITAR_E2("guitar_e2"),
    GUITAR_B2("guitar_b2"),
    GUITAR_E3("guitar_e3"),
    GUITAR_G3("guitar_g3"),
    GUITAR_B3("guitar_b3"),
    GUITAR_E4("guitar_e4"),

    // The groove of "Tocar junto" (Versilian Community Sample Library, CC0).
    KICK("groove_kick"),
    SNARE("groove_snare"),
    SHAKER("groove_shaker"),
    COUNT("groove_count"),

    // The interface (Kenney Interface Sounds, CC0; the end of a lesson: VCSL glockenspiel, CC0).
    TAP("ui_tap"),
    CORRECT("ui_correct"),
    WRONG("ui_wrong"),
    STAR("ui_star"),
    COMPLETE("ui_complete"),
    ;

    val path: String get() = "files/sounds/$file.wav"

    companion object {
        /** The guitar notes there are, by their frequency in Hz (A = 440 Hz). */
        val guitarNotes: Map<LessonSound, Double> = mapOf(
            GUITAR_E2 to 82.4069,
            GUITAR_B2 to 123.4708,
            GUITAR_E3 to 164.8138,
            GUITAR_G3 to 195.9977,
            GUITAR_B3 to 246.9417,
            GUITAR_E4 to 329.6276,
        )

        /** The recorded note at [frequencyHz] (within a quarter of a semitone), or null when there is none. */
        fun guitarNote(frequencyHz: Double): LessonSound? =
            guitarNotes.entries.firstOrNull { kotlin.math.abs(1200 * kotlin.math.log2(frequencyHz / it.value)) < 25 }?.key
    }
}
