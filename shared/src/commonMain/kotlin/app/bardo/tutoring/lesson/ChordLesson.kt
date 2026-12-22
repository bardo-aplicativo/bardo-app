package app.bardo.tutoring.lesson

import app.bardo.domain.Chord

/**
 * One guided chord lesson, in the seven stages of [GuidedLessonStage] (CLAUDE.md, section 11,
 * "Aula 3 guiada"). Each chord is its own skill in the BKT (CLAUDE.md, section 5).
 *
 * @property video the video of the demonstration stage; null when the team has not chosen one yet:
 *   the stage then shows the chord on the neck.
 */
data class ChordLesson(
    val chord: Chord,
    val family: ChordFamily,
    val video: LessonVideo? = null,
)
