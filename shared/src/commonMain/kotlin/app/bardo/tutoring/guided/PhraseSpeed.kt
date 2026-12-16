package app.bardo.tutoring.guided

/** How fast the recording plays in "Ouvir"; the pitch never changes. */
enum class PhraseSpeed(val factor: Float, val percent: Int) {
    HALF(0.5f, 50),
    THREE_QUARTERS(0.75f, 75),
    NORMAL(1f, 100),
}
