package app.bardo.concurrency

import kotlinx.coroutines.CoroutineDispatcher

/**
 * Where to read and write the learner files and talk to the server: Dispatchers.IO on Android and
 * iPhone. The browser has a single thread, so there it is Dispatchers.Default.
 */
expect val ioDispatcher: CoroutineDispatcher
