package app.bardo.ui.platform

import androidx.compose.runtime.Composable

/**
 * The student asked the system for fewer animations (Android: "Remover animações"; a browser:
 * prefers-reduced-motion). Then confetti, pulses and pops stay still (WCAG 2.3.3), since 2026-12-17.
 */
@Composable
expect fun reduceMotion(): Boolean
