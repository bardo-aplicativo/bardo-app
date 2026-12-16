package app.bardo.tutoring.guided

import app.bardo.domain.GuitarString.FIRST
import app.bardo.domain.GuitarString.FOURTH
import app.bardo.domain.GuitarString.SECOND
import app.bardo.domain.GuitarString.THIRD
import app.bardo.domain.melody.Melody
import app.bardo.domain.melody.MelodyNote
import app.bardo.domain.melody.Technique.HAMMER_ON
import app.bardo.domain.melody.Technique.PICK
import app.bardo.domain.melody.Technique.PULL_OFF
import app.bardo.domain.melody.Technique.SUSTAIN

/** The phrases of the free study (decided on 2026-12-14, CLAUDE.md, section 18). */
object GuidedPhrases {
    /**
     * An original melody in A major, 4 bars of 4/4 at 76 beats per minute (the team's package
     * "Bardo | Guitarra guiada", `exercicio.json`). It starts on A3 (220 Hz), 3rd string, 2nd fret.
     */
    val A_MAJOR = GuidedPhrase(
        id = "a-major-phrase",
        audioFile = "guided_phrase_a_major",
        melody = Melody(
            beatsPerMinute = 76,
            beatsPerBar = 4,
            notes = listOf(
                MelodyNote(0.0, 0.5, THIRD, 2, PICK, "A"),
                MelodyNote(0.5, 0.5, THIRD, 4, HAMMER_ON, "A"),
                MelodyNote(1.0, 1.0, SECOND, 2, PICK, "A"),
                MelodyNote(2.0, 0.5, SECOND, 5, PICK, "A"),
                MelodyNote(2.5, 0.5, SECOND, 2, PULL_OFF, "A"),
                MelodyNote(3.0, 1.0, THIRD, 2, SUSTAIN, "A"),
                MelodyNote(4.0, 0.5, FOURTH, 4, PICK, "F♯m"),
                MelodyNote(4.5, 0.5, THIRD, 2, PICK, "F♯m"),
                MelodyNote(5.0, 1.0, SECOND, 2, PICK, "F♯m"),
                MelodyNote(6.0, 0.5, SECOND, 5, PICK, "F♯m"),
                MelodyNote(6.5, 0.5, FIRST, 2, PICK, "F♯m"),
                MelodyNote(7.0, 1.0, SECOND, 2, SUSTAIN, "F♯m"),
                MelodyNote(8.0, 0.5, SECOND, 3, PICK, "D"),
                MelodyNote(8.5, 0.5, SECOND, 5, HAMMER_ON, "D"),
                MelodyNote(9.0, 1.0, FIRST, 2, PICK, "D"),
                MelodyNote(10.0, 0.5, FIRST, 5, PICK, "D"),
                MelodyNote(10.5, 0.5, FIRST, 2, PULL_OFF, "D"),
                MelodyNote(11.0, 1.0, SECOND, 3, SUSTAIN, "D"),
                MelodyNote(12.0, 0.5, SECOND, 5, PICK, "E"),
                MelodyNote(12.5, 0.5, SECOND, 3, PULL_OFF, "E"),
                MelodyNote(13.0, 0.5, SECOND, 2, PICK, "E"),
                MelodyNote(13.5, 0.5, THIRD, 4, PICK, "E"),
                MelodyNote(14.0, 2.0, THIRD, 2, SUSTAIN, "A"),
            ),
        ),
    )
}
