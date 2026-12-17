package app.bardo.ui.practice

/** "Próxima música: <title>" at the end of a play-along pass (since 2026-12-17); [open] goes to it. */
data class NextSong(val title: String, val open: () -> Unit)
