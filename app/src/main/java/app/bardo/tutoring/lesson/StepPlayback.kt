package app.bardo.tutoring.lesson

/**
 * Where a part of the guided lesson that plays by itself is (the slow demonstration, [ChordDemo],
 * and the play-along, [PlayAlong]), and what "Iniciar", "Pausar", "Continuar" and "Repetir" do.
 * The screen only waits the time of one step and calls [tick].
 *
 * @property stepCount how many steps the part has.
 * @property index the step shown; -1 before the first "Iniciar".
 * @property playing the steps go on by themselves.
 */
data class StepPlayback(val stepCount: Int, val index: Int = -1, val playing: Boolean = false) {

    init {
        require(stepCount > 0) { "stepCount must be positive" }
        require(index in -1 until stepCount) { "index out of range: $index" }
    }

    private val last: Int get() = stepCount - 1

    /** Paused half-way: "Continuar" goes on from here. False before the start and at the end. */
    val started: Boolean get() = index in 0 until last

    /** The last step was shown for its whole time. */
    val finished: Boolean get() = index == last && !playing

    /** "Iniciar" or "Continuar": from the first step, or from where it was paused. */
    fun play(): StepPlayback = copy(index = if (started) index else 0, playing = true)

    /** "Pausar": stays on this step. */
    fun pause(): StepPlayback = copy(playing = false)

    /** "Repetir": from the first step again. */
    fun restart(): StepPlayback = copy(index = 0, playing = true)

    /** The time of one step has passed: the next step, or the end after the last one. */
    fun tick(): StepPlayback = when {
        !playing -> this
        index < last -> copy(index = index + 1)
        else -> copy(playing = false)
    }
}
