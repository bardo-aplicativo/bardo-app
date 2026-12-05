package app.bardo.tutoring.lesson

/**
 * The exercise of "O corpo do violão" (Figma node 843:868): "Como se chama esta peça presa no tampo,
 * onde fica encaixado o rastilho?". One question; the answer is "Cavalete". The texts are in
 * strings.xml; this says only which answer is right.
 */
enum class PartsExerciseAnswer(val correct: Boolean) {
    ROSETTE(false),
    BRIDGE(true),
    BACK(false),
    SOUND_HOLE(false),
}
