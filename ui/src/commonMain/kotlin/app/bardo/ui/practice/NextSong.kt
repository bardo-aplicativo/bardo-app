package app.bardo.ui.practice

/**
 * "Próxima música: <title>" at the end of a play-along pass (since 2026-12-17); [open] goes to it.
 * Scaffolding (2026-12-17): the next song may still be closed. [wasOpen] says whether it was open when
 * the pass began, and [isOpen] reads it again once the pass's stars are saved, so the screen can say
 * "Nova música desbloqueada!" or what is still missing.
 */
data class NextSong(val title: String, val wasOpen: Boolean = true, val isOpen: () -> Boolean = { true }, val open: () -> Unit)
