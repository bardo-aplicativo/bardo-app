package app.bardo.tutoring.lesson

import kotlin.math.roundToInt

/**
 * Where the student is in "Partes do violão" (decided on 2026-12-04):
 *
 * - a star for each tutorial done: "O corpo do violão" = video watched to the end AND exercise right;
 *   "A mão e o braço" and "Como apoiar o violão?" = video watched to the end;
 * - the tutorials open in order: each one opens when the one before has its star;
 * - three stars = Módulo 1 done, which opens Módulos 2 and 3 on the Home;
 * - the "evolução" of "Lição Concluída!" is the part of the three stars already earned.
 *
 * Nothing here touches the BKT (CLAUDE.md, section 11).
 */
data class PartsProgress(val watched: Set<PartsTutorial> = emptySet(), val exercisesDone: Set<PartsTutorial> = emptySet()) {

    fun hasStar(tutorial: PartsTutorial): Boolean =
        tutorial in watched && (!tutorial.hasExercise || tutorial in exercisesDone)

    val stars: Int get() = PartsTutorial.entries.count(::hasStar)

    fun isUnlocked(tutorial: PartsTutorial): Boolean {
        val before = PartsTutorial.entries.getOrNull(tutorial.ordinal - 1) ?: return true
        return hasStar(before)
    }

    val moduleOneDone: Boolean get() = stars == PartsTutorial.entries.size

    /** 0 to 100: the part of the stars already earned (33, 67, 100). */
    val percent: Int get() = (stars * 100.0 / PartsTutorial.entries.size).roundToInt()

    fun withWatched(tutorial: PartsTutorial) = copy(watched = watched + tutorial)

    fun withExerciseDone(tutorial: PartsTutorial) = copy(exercisesDone = exercisesDone + tutorial)

    /** As stored on the phone ([app.bardo.learner.lesson.TutorialProgressStore]). */
    fun toMarks(): Set<String> = watched.map { "${it.name}$WATCHED" }.toSet() + exercisesDone.map { "${it.name}$EXERCISE" }

    companion object {
        private const val WATCHED = ":video"
        private const val EXERCISE = ":exercise"

        fun fromMarks(marks: Set<String>): PartsProgress {
            fun pick(suffix: String) = marks.filter { it.endsWith(suffix) }
                .mapNotNull { mark -> PartsTutorial.entries.firstOrNull { it.name == mark.removeSuffix(suffix) } }
                .toSet()
            return PartsProgress(pick(WATCHED), pick(EXERCISE))
        }

        fun markWatched(tutorial: PartsTutorial) = "${tutorial.name}$WATCHED"

        fun markExerciseDone(tutorial: PartsTutorial) = "${tutorial.name}$EXERCISE"
    }
}
