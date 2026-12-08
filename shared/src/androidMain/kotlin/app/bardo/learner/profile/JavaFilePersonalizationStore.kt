package app.bardo.learner.profile

import app.bardo.storage.JavaTextFile
import java.io.File

/** The personalization answers opened on a real file of the phone, as before they moved to the shared module. */
fun FilePersonalizationStore(file: File): FilePersonalizationStore = FilePersonalizationStore(JavaTextFile(file))
