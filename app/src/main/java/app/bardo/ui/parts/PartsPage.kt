package app.bardo.ui.parts

import app.bardo.tutoring.lesson.ExerciseState
import app.bardo.tutoring.lesson.PartsTutorial

/** The screens of "Partes do violão" (Figma "fluxo exercícios"). */
sealed interface PartsPage {
    /** The three tutorial cards (nodes 837:520 and 849:1549). */
    data object Module : PartsPage

    /** The tutorial video, full screen and lying down. */
    data class Video(val tutorial: PartsTutorial) : PartsPage

    /** "Sua vez!", after the video (nodes 841:750 and 849:1682). */
    data class YourTurn(val tutorial: PartsTutorial) : PartsPage

    /** The question of the tutorial (nodes 843:868 to 843:1345, 851:281 to 857:512). */
    data class Exercise(val tutorial: PartsTutorial, val state: ExerciseState = ExerciseState()) : PartsPage

    /** "Lição Concluída!" (nodes 843:1444 and 857:734). */
    data class Done(val tutorial: PartsTutorial) : PartsPage
}
