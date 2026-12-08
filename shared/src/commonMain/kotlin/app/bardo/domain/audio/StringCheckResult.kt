package app.bardo.domain.audio

sealed interface StringCheckResult {
    val expectedHz: Double

    data class Correct(val heardHz: Double, override val expectedHz: Double) : StringCheckResult

    data class Wrong(
        val type: StringErrorType,
        val heardHz: Double?,
        override val expectedHz: Double,
    ) : StringCheckResult
}
