package app.bardo.ui.guided

import app.bardo.tutoring.guided.PhraseMedia

/**
 * Opens the recording at [path] (in the app's files, `files/sounds/…`) to play it in "Ouvir": Android's
 * MediaPlayer, the browser's audio element. Both change the speed without changing the pitch. Null when
 * it cannot be opened; the phrase can still be practiced.
 */
expect suspend fun openPhraseMedia(path: String): PhraseMedia?
