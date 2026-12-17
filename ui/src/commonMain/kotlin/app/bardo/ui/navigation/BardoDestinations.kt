package app.bardo.ui.navigation


/** Names of the screens, used by [BardoNavHost] to go from one to another. */
object BardoDestinations {
    const val SPLASH = "splash"
    const val ONBOARDING = "onboarding"

    /** Group of the account screens: they share what was typed (e-mail, password reset). */
    const val AUTH = "auth"
    const val SIGN_UP_START = "auth/start"
    const val SIGN_UP = "auth/sign-up"
    const val WELCOME_BACK = "auth/welcome"
    const val LOGIN = "auth/login"
    const val FORGOT_PASSWORD = "auth/forgot"
    const val FORGOT_PASSWORD_SENT = "auth/forgot/sent"
    const val RESET_PASSWORD = "auth/forgot/reset"

    /** "Confirme seu e-mail": the code e-mailed after "Criar conta" (when Supabase asks for it). */
    const val CONFIRM_EMAIL = "auth/confirm-email"

    /** "Cadastro confirmado!": the right code was typed; next, Entrar 2. */
    const val SIGN_UP_CONFIRMED = "auth/sign-up-confirmed"

    /** "Bem vindo de volta, <nome>!" shown for a moment right after signing in. */
    const val SIGNED_IN_ARG_NAME = "name"
    const val SIGNED_IN = "signed-in/{$SIGNED_IN_ARG_NAME}"
    fun signedIn(name: String) = "signed-in/${encodeRouteArgument(name)}"

    /** "Personalizando o Bardo": the questionnaire right after sign-up. */
    const val PERSONALIZATION = "personalization"

    /** The Home: lesson cards and the hamburger menu. */
    const val HOME = "home"

    /** Lesson 3 practice: Mi menor string by string. Opened by the "Acordes menores" card on the Home. */
    const val PRACTICE_E_MINOR = "lesson3/practice"

    /** The chord lessons of a Home card ("Acordes menores"…), by [app.bardo.tutoring.lesson.ChordFamily] name. */
    const val CHORDS_ARG_FAMILY = "family"
    const val CHORDS = "chords/{$CHORDS_ARG_FAMILY}"
    fun chords(family: String) = "chords/$family"

    /** A guided chord lesson, by chord id ("a_minor"). */
    const val CHORD_LESSON_ARG_ID = "chord"
    const val CHORD_LESSON = "chord-lesson/{$CHORD_LESSON_ARG_ID}"
    fun chordLesson(chordId: String) = "chord-lesson/${encodeRouteArgument(chordId)}"

    /** The play-along lessons ("Músicas infantis" card, 2026-12-15) and one track that changes chords, by id. */
    const val PLAY_ALONG = "play-along"

    /** "Qual acorde tocou?", the ear-training variation (2026-12-17). */
    const val EAR_QUIZ = "play-along/ear-quiz"
    const val CHORD_TRACK_ARG_ID = "track"
    const val CHORD_TRACK = "play-along/chords/{$CHORD_TRACK_ARG_ID}"
    fun chordTrack(id: String) = "play-along/chords/${encodeRouteArgument(id)}"

    /** A melody that plays along, by id (2026-12-15; evaluated, outside the BKT). */
    const val MELODY_ARG_ID = "melody"
    const val MELODY = "play-along/melody/{$MELODY_ARG_ID}"
    fun melody(id: String) = "play-along/melody/${encodeRouteArgument(id)}"

    /** The tuner: the "Afinando o violão" card and "Afinador" in the menu (CLAUDE.md, section 14). */
    const val TUNER = "tuner"

    /** "Partes do violão" (Módulo 1): tutorials, "Sua vez!", exercise and "Lição Concluída!" (2026-12-04). */
    const val PARTS = "lesson1/parts"

    /** Lessons 1 and 2: screens with a picture and a short text. */
    const val LESSON_ARG_NUMBER = "number"
    const val LESSON = "lesson/{$LESSON_ARG_NUMBER}"

    fun lesson(number: Int) = "lesson/$number"
}

/** Percent-encodes [value] for a route, like Android's Uri.encode: letters, digits and "-_.!~*'()" stay. */
internal fun encodeRouteArgument(value: String): String = buildString {
    for (byte in value.encodeToByteArray()) {
        val c = byte.toInt() and 0xff
        val ch = c.toChar()
        if (c < 0x80 && (ch.isLetterOrDigit() || ch in "-_.!~*'()")) {
            append(ch)
        } else {
            append('%')
            append("0123456789ABCDEF"[c ushr 4])
            append("0123456789ABCDEF"[c and 0x0f])
        }
    }
}
