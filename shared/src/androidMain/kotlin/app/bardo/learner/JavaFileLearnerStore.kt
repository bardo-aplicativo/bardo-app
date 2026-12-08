package app.bardo.learner

import app.bardo.storage.JavaTextFile
import app.bardo.storage.newRandomId
import java.io.File

/** The learner model opened on a real file of the phone, as before it moved to the shared module. */
fun FileLearnerStore(file: File, newId: () -> String = { newRandomId() }): FileLearnerStore =
    FileLearnerStore(JavaTextFile(file), newId)
