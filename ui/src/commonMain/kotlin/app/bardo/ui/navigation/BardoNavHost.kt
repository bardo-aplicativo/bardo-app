package app.bardo.ui.navigation

import app.bardo.ui.practice.defaultBests
import app.bardo.ui.practice.defaultChallengeDone
import androidx.compose.runtime.produceState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import app.bardo.ui.auth.AccountCreatedDialog
import app.bardo.ui.auth.SignUpConfirmedScreen
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.navigation
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import app.bardo.ui.resources.*
import app.bardo.ui.auth.ConfirmEmailScreen
import app.bardo.ui.auth.ConfirmEmailViewModel
import app.bardo.ui.auth.ForgotPasswordScreen
import app.bardo.ui.auth.ForgotPasswordViewModel
import app.bardo.ui.auth.LoginScreen
import app.bardo.ui.auth.LoginViewModel
import app.bardo.ui.auth.ResetPasswordScreen
import app.bardo.ui.auth.SignUpScreen
import app.bardo.ui.auth.SignUpStartScreen
import app.bardo.ui.auth.SignUpViewModel
import app.bardo.ui.auth.WelcomeBackScreen
import app.bardo.ui.components.SocialProvider
import app.bardo.tutoring.lesson.LessonId
import app.bardo.ui.home.HomeMenuItem
import app.bardo.ui.home.HomeRoute
import app.bardo.ui.personalization.PersonalizationRoute
import app.bardo.ui.lesson.LessonRoute
import app.bardo.ui.parts.PartsRoute
import app.bardo.ui.practice.GuidedChordLessonRoute
import app.bardo.ui.chords.ChordListRoute
import app.bardo.ui.playalong.ChordTrackRoute
import app.bardo.ui.playalong.MelodyRoute
import app.bardo.ui.playalong.nextSong
import app.bardo.tutoring.lesson.PlayAlongSong
import app.bardo.ui.playalong.PlayAlongListScreen
import app.bardo.ui.playalong.EarQuizScreen
import app.bardo.tutoring.lesson.PlayAlongCatalog
import app.bardo.tutoring.lesson.ChordFamily
import app.bardo.tutoring.lesson.ChordLessonCatalog
import app.bardo.ui.tuner.TunerRoute
import app.bardo.ui.onboarding.OnboardingScreen
import app.bardo.ui.splash.SplashScreen
import app.bardo.ui.splash.StartDestination
import app.bardo.ui.splash.StartViewModel
import app.bardo.ui.navigation.BardoDestinations as D
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** How long "Bem vindo de volta" stays on screen after signing in. */
private const val SIGNED_IN_SPLASH_MILLIS = 2000L

/**
 * The map of the app: which screen opens which.
 *
 * First time:   Splash -> Onboarding 1-3 -> Vamos começar -> Criando a sua conta -> Entrar 2
 *               -> Personalizando o Bardo (intro, 5 questions, reminder) -> home
 *               (after any sign-in, the questionnaire comes if this account has not answered it on this phone)
 * Signed in:    Splash -> home (the session stays saved until "Sair"; no welcome screen)
 * Came back:    Splash -> Entrar 1 -> Entrar 2 -> Bem vindo de volta -> home (after "Sair")
 * Forgot:       Entrar 2 -> Esqueci a senha 1 -> 2 -> 3 -> back to Entrar 2
 * Sair:         home menu -> Entrar 1 ("Bem vindo de volta", the account is still known)
 */
@Composable
fun BardoNavHost(navController: NavHostController = rememberNavController()) {
    val snackbarHostState = remember { SnackbarHostState() }
    // "Conta criada com sucesso" pop-up, shown on Entrar 2 right after "Criar conta".
    var accountCreated by rememberSaveable { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val showMessage: (String) -> Unit = { message ->
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(message)
        }
    }
    // A text from the resources, read in the background (Compose resources load them that way).
    val say: (suspend () -> String) -> Unit = { text -> scope.launch { showMessage(text()) } }
    val showSocialSoon: (SocialProvider) -> Unit = { provider ->
        say { getString(Res.string.social_sign_in_soon, getString(provider.brand)) }
    }
    // Leaves the account screens behind: Back from home closes the app instead of returning to them.
    val goTo: (String) -> Unit = { route ->
        navController.navigate(route) { popUpTo(navController.graph.id) { inclusive = true } }
    }

    Box(Modifier.fillMaxSize()) {
        NavHost(navController = navController, startDestination = D.SPLASH) {
            composable(D.SPLASH) {
                val start: StartViewModel = viewModel(factory = StartViewModel.Factory)
                val destination by start.destination.collectAsState()
                var splashDone by remember { mutableStateOf(false) }
                LaunchedEffect(splashDone, destination) {
                    if (!splashDone) return@LaunchedEffect
                    when (destination) {
                        null -> Unit // the saved session is still loading
                        StartDestination.ONBOARDING -> goTo(D.ONBOARDING)
                        StartDestination.WELCOME_BACK -> goTo(D.WELCOME_BACK)
                        StartDestination.PERSONALIZATION -> goTo(D.PERSONALIZATION)
                        // Still signed in: no welcome screen, only the first time (decided on 2026-12-03).
                        StartDestination.HOME -> goTo(D.HOME)
                    }
                }
                SplashScreen(onFinished = { splashDone = true })
            }
            composable(D.ONBOARDING) {
                OnboardingScreen(onFinished = { goTo(D.SIGN_UP_START) })
            }

            navigation(startDestination = D.SIGN_UP_START, route = D.AUTH) {
                composable(D.SIGN_UP_START) {
                    SignUpStartScreen(
                        onCreateAccount = { navController.navigate(D.SIGN_UP) },
                        onSignIn = { navController.navigate(D.LOGIN) },
                    )
                }
                composable(D.SIGN_UP) { entry ->
                    val vm: SignUpViewModel = authViewModel(navController, entry, SignUpViewModel.Factory)
                    val state by vm.state.collectAsState()
                    val loginVm: LoginViewModel = authViewModel(navController, entry, LoginViewModel.Factory)
                    val confirmVm: ConfirmEmailViewModel = authViewModel(navController, entry, ConfirmEmailViewModel.Factory)
                    LaunchedEffect(state.signedUpAccount) {
                        val account = state.signedUpAccount ?: return@LaunchedEffect
                        val needsConfirmation = state.needsEmailConfirmation
                        vm.onSignedUpHandled()
                        if (needsConfirmation) {
                            // The server e-mailed a code: "Confirme seu e-mail" first (decided on 2026-12-03).
                            confirmVm.start(account.email, codeJustSent = true)
                            navController.navigate(D.CONFIRM_EMAIL)
                            return@LaunchedEffect
                        }
                        // The new account signs in on Entrar 2, like everyone else; the questionnaire
                        // comes after that sign-in.
                        loginVm.onSignedUp(account.email)
                        navController.navigate(D.LOGIN) {
                            popUpTo(D.SIGN_UP) { inclusive = true }
                            launchSingleTop = true
                        }
                        accountCreated = true
                    }
                    LaunchedEffect(state.unavailable) {
                        if (state.unavailable) {
                            vm.onUnavailableHandled()
                            say { getString(Res.string.error_service_unavailable) }
                        }
                    }
                    SignUpScreen(
                        state = state,
                        onUsernameChange = vm::onUsernameChange,
                        onEmailChange = vm::onEmailChange,
                        onPasswordChange = vm::onPasswordChange,
                        onSubmit = vm::submit,
                        onSocialClick = showSocialSoon,
                        onSignIn = { navController.navigate(D.LOGIN) },
                    )
                }
                composable(D.WELCOME_BACK) {
                    val start: StartViewModel = viewModel(factory = StartViewModel.Factory)
                    WelcomeBackScreen(
                        userName = start.knownAccount?.username ?: stringResource(Res.string.default_user_name),
                        onSignIn = { navController.navigate(D.LOGIN) },
                        onCreateAccount = { navController.navigate(D.SIGN_UP) },
                    )
                }
                composable(D.CONFIRM_EMAIL) { entry ->
                    val vm: ConfirmEmailViewModel = authViewModel(navController, entry, ConfirmEmailViewModel.Factory)
                    val loginVm: LoginViewModel = authViewModel(navController, entry, LoginViewModel.Factory)
                    val state by vm.state.collectAsState()
                    LaunchedEffect(state.confirmed) {
                        if (!state.confirmed) return@LaunchedEffect
                        vm.onConfirmedHandled()
                        // "Cadastro confirmado!" (decided on 2026-12-04); its button goes to Entrar 2.
                        // The code screen and the sign-up form are done: Back must not return to them.
                        navController.popBackStack(D.CONFIRM_EMAIL, inclusive = true)
                        navController.popBackStack(D.SIGN_UP, inclusive = true)
                        navController.navigate(D.SIGN_UP_CONFIRMED) { launchSingleTop = true }
                    }
                    LaunchedEffect(state.resendLimit) {
                        if (state.resendLimit) {
                            vm.onResendLimitHandled()
                            say { getString(Res.string.confirm_email_too_many) }
                        }
                    }
                    LaunchedEffect(state.resent) {
                        if (state.resent) {
                            vm.onResentHandled()
                            say { getString(Res.string.confirm_email_resent) }
                        }
                    }
                    LaunchedEffect(state.unavailable) {
                        if (state.unavailable) {
                            vm.onUnavailableHandled()
                            say { getString(Res.string.error_service_unavailable) }
                        }
                    }
                    ConfirmEmailScreen(
                        state = state,
                        onCodeChange = vm::onCodeChange,
                        onConfirm = vm::confirm,
                        onResend = vm::resend,
                        onBack = { navController.popBackStack() },
                    )
                }
                composable(D.SIGN_UP_CONFIRMED) { entry ->
                    val confirmVm: ConfirmEmailViewModel = authViewModel(navController, entry, ConfirmEmailViewModel.Factory)
                    val loginVm: LoginViewModel = authViewModel(navController, entry, LoginViewModel.Factory)
                    SignUpConfirmedScreen(
                        onGoToLogin = {
                            // Entrar 2 with the e-mail already filled in, like after any sign-up.
                            loginVm.onSignedUp(confirmVm.state.value.email)
                            navController.navigate(D.LOGIN) {
                                popUpTo(D.SIGN_UP_CONFIRMED) { inclusive = true }
                                launchSingleTop = true
                            }
                        },
                    )
                }
                composable(D.LOGIN) { entry ->
                    val vm: LoginViewModel = authViewModel(navController, entry, LoginViewModel.Factory)
                    val forgotVm: ForgotPasswordViewModel = authViewModel(navController, entry, ForgotPasswordViewModel.Factory)
                    val confirmVm: ConfirmEmailViewModel = authViewModel(navController, entry, ConfirmEmailViewModel.Factory)
                    val state by vm.state.collectAsState()
                    val fallbackName = stringResource(Res.string.default_user_name)
                    LaunchedEffect(state.emailNotConfirmed) {
                        val email = state.emailNotConfirmed ?: return@LaunchedEffect
                        vm.onEmailNotConfirmedHandled()
                        // The sign-in sent a fresh code if the old one ran out, so "Reenviar" waits a minute.
                        confirmVm.start(email, codeJustSent = true)
                        navController.navigate(D.CONFIRM_EMAIL)
                        say { getString(Res.string.confirm_email_needed) }
                    }
                    LaunchedEffect(state.signedInAccount) {
                        val account = state.signedInAccount ?: return@LaunchedEffect
                        val firstTime = state.firstTime
                        vm.onSignedInHandled()
                        // First time on this phone: "Personalizando o Bardo"; otherwise "Bem vindo de volta".
                        goTo(if (firstTime) D.PERSONALIZATION else D.signedIn(account.username.ifBlank { fallbackName }))
                    }
                    LaunchedEffect(state.unavailable) {
                        if (state.unavailable) {
                            vm.onUnavailableHandled()
                            say { getString(Res.string.error_service_unavailable) }
                        }
                    }
                    LoginScreen(
                        state = state,
                        onEmailChange = vm::onEmailChange,
                        onPasswordChange = vm::onPasswordChange,
                        onSubmit = vm::submit,
                        onForgotPassword = {
                            forgotVm.prefillEmail(state.email.trim())
                            navController.navigate(D.FORGOT_PASSWORD)
                        },
                        onSocialClick = showSocialSoon,
                        onCreateAccount = { navController.navigate(D.SIGN_UP) },
                    )
                }
                composable(D.FORGOT_PASSWORD) { entry ->
                    val vm: ForgotPasswordViewModel = authViewModel(navController, entry, ForgotPasswordViewModel.Factory)
                    val state by vm.state.collectAsState()
                    LaunchedEffect(state.emailSent) {
                        if (state.emailSent) {
                            vm.onEmailSentHandled()
                            navController.navigate(D.FORGOT_PASSWORD_SENT)
                        }
                    }
                    LaunchedEffect(state.unavailable) {
                        if (state.unavailable) {
                            vm.onUnavailableHandled()
                            say { getString(Res.string.error_service_unavailable) }
                        }
                    }
                    ForgotPasswordScreen(
                        state = state,
                        sent = false,
                        onEmailChange = vm::onEmailChange,
                        onSend = vm::sendResetEmail,
                        onEnterCode = {},
                        onBack = { navController.popBackStack() },
                    )
                }
                composable(D.FORGOT_PASSWORD_SENT) { entry ->
                    val vm: ForgotPasswordViewModel = authViewModel(navController, entry, ForgotPasswordViewModel.Factory)
                    val state by vm.state.collectAsState()
                    // Resending stays on this screen: only clear the signal.
                    LaunchedEffect(state.emailSent) { if (state.emailSent) vm.onEmailSentHandled() }
                    LaunchedEffect(state.unavailable) {
                        if (state.unavailable) {
                            vm.onUnavailableHandled()
                            say { getString(Res.string.error_service_unavailable) }
                        }
                    }
                    ForgotPasswordScreen(
                        state = state,
                        sent = true,
                        onEmailChange = vm::onEmailChange,
                        onSend = vm::sendResetEmail,
                        onEnterCode = { navController.navigate(D.RESET_PASSWORD) },
                        onBack = { navController.popBackStack() },
                    )
                }
                composable(D.RESET_PASSWORD) { entry ->
                    val vm: ForgotPasswordViewModel = authViewModel(navController, entry, ForgotPasswordViewModel.Factory)
                    val loginVm: LoginViewModel = authViewModel(navController, entry, LoginViewModel.Factory)
                    val state by vm.state.collectAsState()
                    LaunchedEffect(state.passwordRedefined) {
                        if (state.passwordRedefined) {
                            loginVm.onPasswordRedefined(state.sentTo ?: state.email.trim())
                            vm.onPasswordRedefinedHandled()
                            navController.popBackStack(D.LOGIN, inclusive = false)
                            say { getString(Res.string.password_reset_done) }
                        }
                    }
                    LaunchedEffect(state.unavailable) {
                        if (state.unavailable) {
                            vm.onUnavailableHandled()
                            say { getString(Res.string.error_service_unavailable) }
                        }
                    }
                    ResetPasswordScreen(
                        state = state,
                        onCodeChange = vm::onCodeChange,
                        onNewPasswordChange = vm::onNewPasswordChange,
                        onConfirmationChange = vm::onConfirmationChange,
                        onConfirm = vm::redefinePassword,
                        onBack = { navController.popBackStack() },
                    )
                }
            }

            composable(
                route = D.SIGNED_IN,
                arguments = listOf(navArgument(D.SIGNED_IN_ARG_NAME) { type = NavType.StringType }),
            ) { entry ->
                LaunchedEffect(Unit) {
                    delay(SIGNED_IN_SPLASH_MILLIS)
                    goTo(D.HOME)
                }
                WelcomeBackScreen(
                    userName = entry.savedStateHandle.get<String>(D.SIGNED_IN_ARG_NAME) ?: stringResource(Res.string.default_user_name),
                    onSignIn = null,
                )
            }

            composable(D.PERSONALIZATION) {
                PersonalizationRoute(onFinished = { goTo(D.HOME) })
            }

            composable(D.HOME) {
                HomeRoute(
                    onMenuItem = { item ->
                        if (item == HomeMenuItem.TUNER) {
                            navController.navigate(D.TUNER)
                        } else {
                            say { getString(Res.string.menu_item_soon, getString(item.label)) }
                        }
                    },
                    onTuner = { navController.navigate(D.TUNER) },
                    onSignedOut = { goTo(D.WELCOME_BACK) },
                    onAccountDeleted = {
                        say { getString(Res.string.delete_account_done) }
                        goTo(D.SIGN_UP_START)
                    },
                    onDeleteFailed = { say { getString(Res.string.delete_account_failed) } },
                    onLockedModule = { say { getString(Res.string.home_module_locked) } },
                    onChords = { family -> navController.navigate(D.chords(family.name)) },
                    onPlayAlong = { navController.navigate(D.PLAY_ALONG) },
                    onSong = { navController.navigate(D.chordTrack(it)) },
                    onLesson = { lesson ->
                        when (lesson) {
                            // "Partes do violão" opens its tutorials (decided on 2026-12-04).
                            LessonId.LESSON_1 -> navController.navigate(D.PARTS)
                            LessonId.LESSON_3 -> navController.navigate(D.PRACTICE_E_MINOR)
                            else -> navController.navigate(D.lesson(lesson.number))
                        }
                    },
                )
            }

            composable(D.PRACTICE_E_MINOR) { GuidedChordLessonRoute(onExit = { navController.popBackStack() }) }

            composable(
                D.CHORDS,
                arguments = listOf(navArgument(D.CHORDS_ARG_FAMILY) { type = NavType.StringType }),
            ) { entry ->
                val family = ChordFamily.entries.firstOrNull { it.name == entry.savedStateHandle.get<String>(D.CHORDS_ARG_FAMILY) }
                if (family != null) {
                    ChordListRoute(
                        family = family,
                        onChord = { navController.navigate(D.chordLesson(it.chord.id)) },
                        onExit = { if (navController.currentDestination?.route == D.CHORDS) navController.popBackStack() },
                    )
                } else {
                    LaunchedEffect(Unit) { navController.popBackStack() }
                }
            }

            composable(D.PLAY_ALONG) {
                // Read again each time the list shows, so a new record appears on coming back.
                val bests by produceState(emptyMap<String, Int>()) { value = defaultBests() }
                val challengeDone by produceState(false) { value = defaultChallengeDone() }
                PlayAlongListScreen(
                    bests = bests,
                    challengeDone = challengeDone,
                    onChordTrack = { navController.navigate(D.chordTrack(it.id)) },
                    onMelody = { navController.navigate(D.melody(it.id)) },
                    onExit = { if (navController.currentDestination?.route == D.PLAY_ALONG) navController.popBackStack() },
                    onEarQuiz = { navController.navigate(D.EAR_QUIZ) },
                    onLocked = { message -> say { message } },
                )
            }

            composable(D.EAR_QUIZ) {
                EarQuizScreen(onExit = { if (navController.currentDestination?.route == D.EAR_QUIZ) navController.popBackStack() })
            }

            composable(
                D.CHORD_TRACK,
                arguments = listOf(navArgument(D.CHORD_TRACK_ARG_ID) { type = NavType.StringType }),
            ) { entry ->
                val track = entry.savedStateHandle.get<String>(D.CHORD_TRACK_ARG_ID)?.let(PlayAlongCatalog::chordTrack)
                if (track != null) {
                    ChordTrackRoute(
                        track, onExit = { navController.popBackStack() }, next = nextSong(track.id) { navController.openSong(it) },
                        onChordLesson = { navController.navigate(D.chordLesson(it)) },
                    )
                } else {
                    LaunchedEffect(Unit) { navController.popBackStack() }
                }
            }

            composable(
                D.MELODY,
                arguments = listOf(navArgument(D.MELODY_ARG_ID) { type = NavType.StringType }),
            ) { entry ->
                val melody = entry.savedStateHandle.get<String>(D.MELODY_ARG_ID)?.let(PlayAlongCatalog::melody)
                if (melody != null) {
                    MelodyRoute(melody, onExit = { navController.popBackStack() }, next = nextSong(melody.id) { navController.openSong(it) })
                } else {
                    LaunchedEffect(Unit) { navController.popBackStack() }
                }
            }

            composable(
                D.CHORD_LESSON,
                arguments = listOf(navArgument(D.CHORD_LESSON_ARG_ID) { type = NavType.StringType }),
            ) { entry ->
                val lesson = entry.savedStateHandle.get<String>(D.CHORD_LESSON_ARG_ID)?.let(ChordLessonCatalog::byChordId)
                if (lesson != null) {
                    GuidedChordLessonRoute(
                        lesson,
                        onExit = { navController.popBackStack() },
                        // The next lesson takes this one's place, so Back still returns to the chord list.
                        onNextLesson = { next ->
                            navController.navigate(D.chordLesson(next.chord.id)) {
                                popUpTo(D.CHORD_LESSON) { inclusive = true }
                            }
                        },
                    )
                } else {
                    LaunchedEffect(Unit) { navController.popBackStack() }
                }
            }

            composable(D.PARTS) {
                PartsRoute(
                    // Guard: a second Back while leaving must not close the Home too.
                    onLeave = { if (navController.currentDestination?.route == D.PARTS) navController.popBackStack() },
                    onMessage = showMessage,
                )
            }

            composable(D.TUNER) {
                TunerRoute(
                    onBack = { navController.popBackStack() },
                    onHowTo = { say { getString(Res.string.tuner_soon, getString(Res.string.tuner_how_to)) } },
                    onPractice = { say { getString(Res.string.tuner_soon, getString(Res.string.tuner_practice)) } },
                )
            }

            composable(
                D.LESSON,
                arguments = listOf(navArgument(D.LESSON_ARG_NUMBER) { type = NavType.IntType }),
            ) { entry ->
                val number = entry.savedStateHandle.get<Int>(D.LESSON_ARG_NUMBER)
                val lesson = LessonId.entries.firstOrNull { it.number == number && it != LessonId.LESSON_3 }
                if (lesson != null) {
                    LessonRoute(lesson, onFinished = {
                        navController.popBackStack()
                        say { getString(Res.string.lesson_completed, it.number) }
                    })
                }
            }
        }
        if (accountCreated) AccountCreatedDialog(onDismiss = { accountCreated = false })
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter).safeDrawingPadding(),
        )
    }
}

/** A ViewModel shared by all the account screens (kept while any of them is open). */
@Composable
private inline fun <reified T : ViewModel> authViewModel(
    navController: NavHostController,
    entry: NavBackStackEntry,
    factory: ViewModelProvider.Factory,
): T {
    val authEntry = remember(entry) { navController.getBackStackEntry(D.AUTH) }
    return viewModel(viewModelStoreOwner = authEntry, factory = factory)
}

/** Opens [song] in place of the one that just ended: Back still goes to the play-along list. */
private fun androidx.navigation.NavController.openSong(song: PlayAlongSong) {
    val route = when (song) {
        is PlayAlongSong.Melody -> D.melody(song.id)
        is PlayAlongSong.Chords -> D.chordTrack(song.id)
    }
    navigate(route) { popUpTo(D.PLAY_ALONG) }
}
