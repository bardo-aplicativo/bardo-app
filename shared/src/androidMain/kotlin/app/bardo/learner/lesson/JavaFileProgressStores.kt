package app.bardo.learner.lesson

import app.bardo.storage.JavaTextFile
import java.io.File

// The lesson and tutorial progress opened on a real file of the phone, as before they moved to the shared module.

fun FileLessonProgressStore(file: File): FileLessonProgressStore = FileLessonProgressStore(JavaTextFile(file))

fun FileTutorialProgressStore(file: File): FileTutorialProgressStore = FileTutorialProgressStore(JavaTextFile(file))
