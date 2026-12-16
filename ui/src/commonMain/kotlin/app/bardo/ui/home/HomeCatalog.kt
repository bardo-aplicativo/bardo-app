package app.bardo.ui.home

import app.bardo.ui.resources.*
import app.bardo.tutoring.lesson.LessonId

/**
 * The cards of the Home, copied from the Figma drawing (node 656:618), decided on 2026-12-01.
 *
 * ONLY A DRAWING for now: these cards are not the three lessons of the November slice
 * (CLAUDE.md, section 11), they do not open anything and the numbers do not come from the student's
 * progress. When the lessons exist ([app.bardo.tutoring]), the Home should get its cards from the
 * Tutoring layer through a ViewModel instead of this list.
 */
object HomeCatalog {
    val modules: List<HomeModule> = listOf(
        HomeModule(
            Res.string.home_module_1,
            listOf(
                // Decided on 2026-12-01: this card opens the tuner.
                HomeLessonCard(Res.string.home_level_basic, Res.string.home_lesson_tuning, done = 1, total = 1, opensTuner = true, photo = Res.drawable.img_card_tuning),
                // Decided on 2026-12-01: these two cards open lessons 1 and 2.
                // Decided on 2026-12-04: opens "Partes do violão"; its stars are the student's.
                HomeLessonCard(Res.string.home_level_basic, Res.string.home_lesson_parts, done = 0, total = 3, opens = LessonId.LESSON_1, showsPartsProgress = true, photo = Res.drawable.img_card_guitar_parts),
                HomeLessonCard(Res.string.home_level_basic, Res.string.home_lesson_strings_frets_fingers, done = 1, total = 2, opens = LessonId.LESSON_2, photo = Res.drawable.img_card_strings_frets),
            ),
        ),
        HomeModule(
            Res.string.home_module_2,
            listOf(
                // Decided on 2026-12-01: this card opens lesson 3 (Mi menor).
                HomeLessonCard(Res.string.home_level_basic, Res.string.home_lesson_minor_chords, done = 1, total = 4, opens = LessonId.LESSON_3),
                HomeLessonCard(Res.string.home_level_intermediate, Res.string.home_lesson_major_chords, done = 1, total = 6),
                HomeLessonCard(Res.string.home_level_intermediate, Res.string.home_lesson_seventh_chords, done = 1, total = 5),
            ),
            needsModuleOne = true,
        ),
        HomeModule(
            Res.string.home_module_3,
            listOf(
                HomeLessonCard(Res.string.home_level_basic, Res.string.home_lesson_children_songs, done = 1, total = null),
            ),
            needsModuleOne = true,
        ),
        // Decided on 2026-12-14, a pedido da equipe: free study, open without finishing another lesson
        // (CLAUDE.md, section 18). Not in the Figma drawing.
        HomeModule(
            Res.string.home_module_free_practice,
            listOf(
                HomeLessonCard(Res.string.home_level_free, Res.string.home_lesson_guided_phrase, done = 0, total = null, opensGuidedPhrase = true),
            ),
        ),
    )
}
