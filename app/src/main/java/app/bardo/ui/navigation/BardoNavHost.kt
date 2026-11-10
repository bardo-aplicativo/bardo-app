package app.bardo.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.navigation
import androidx.navigation.compose.rememberNavController
import app.bardo.R
import app.bardo.ui.auth.ForgotPasswordEmailScreen
import app.bardo.ui.auth.ForgotPasswordViewModel
import app.bardo.ui.auth.LoginEmailScreen
import app.bardo.ui.auth.LoginPasswordScreen
import app.bardo.ui.auth.LoginViewModel
import app.bardo.ui.auth.ResetPasswordScreen
import app.bardo.ui.auth.WelcomeBackScreen
import app.bardo.ui.components.SocialProvider
import app.bardo.ui.dev.TarsosTestScreen
import app.bardo.ui.onboarding.OnboardingScreen
import app.bardo.ui.splash.SplashScreen
import app.bardo.ui.navigation.BardoDestinations as D
import kotlinx.coroutines.launch

/**
 * The map of the app: which screen opens which.
 *
 * Splash -> Onboarding 1-3 -> Entrar 1 -> Entrar 2 (e-mail) -> Entrar 3 (senha) -> home (temporary)
 * Entrar 3 -> Esqueci a senha 1 -> 2 -> 3 -> back to Entrar 3
 */
@Composable
fun BardoNavHost(navController: NavHostController = rememberNavController()) {
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val showMessage: (String) -> Unit = { message ->
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(message)
        }
    }
    val showMessageRes: (Int) -> Unit = { id -> showMessage(context.getString(id)) }
    val showSocialSoon: (SocialProvider) -> Unit = { provider ->
        showMessage(context.getString(R.string.social_sign_in_soon, context.getString(provider.brand)))
    }

    Box(Modifier.fillMaxSize()) {
        NavHost(navController = navController, startDestination = D.SPLASH) {
            composable(D.SPLASH) {
                SplashScreen(onFinished = {
                    navController.navigate(D.ONBOARDING) { popUpTo(D.SPLASH) { inclusive = true } }
                })
            }
            composable(D.ONBOARDING) {
                OnboardingScreen(onFinished = {
                    navController.navigate(D.AUTH) { popUpTo(D.ONBOARDING) { inclusive = true } }
                })
            }

            navigation(startDestination = D.WELCOME_BACK, route = D.AUTH) {
                composable(D.WELCOME_BACK) {
                    WelcomeBackScreen(
                        onSignIn = { navController.navigate(D.LOGIN_EMAIL) },
                        onCreateAccount = { showMessageRes(R.string.sign_up_soon) },
                    )
                }
                composable(D.LOGIN_EMAIL) { entry ->
                    val vm: LoginViewModel = authViewModel(navController, entry, LoginViewModel.Factory)
                    val state by vm.state.collectAsState()
                    LoginEmailScreen(
                        state = state,
                        onEmailChange = vm::onEmailChange,
                        onNext = { if (vm.submitEmail()) navController.navigate(D.LOGIN_PASSWORD) },
                        onBack = { navController.popBackStack() },
                        onSocialClick = showSocialSoon,
                        onCreateAccount = { showMessageRes(R.string.sign_up_soon) },
                    )
                }
                composable(D.LOGIN_PASSWORD) { entry ->
                    val vm: LoginViewModel = authViewModel(navController, entry, LoginViewModel.Factory)
                    val forgotVm: ForgotPasswordViewModel = authViewModel(navController, entry, ForgotPasswordViewModel.Factory)
                    val state by vm.state.collectAsState()
                    LaunchedEffect(state.signedIn) {
                        if (state.signedIn) {
                            vm.onSignedInHandled()
                            navController.navigate(D.HOME) { popUpTo(D.AUTH) { inclusive = true } }
                        }
                    }
                    LoginPasswordScreen(
                        state = state,
                        onPasswordChange = vm::onPasswordChange,
                        onSignIn = vm::submitPassword,
                        onForgotPassword = {
                            forgotVm.prefillEmail(state.email.trim())
                            navController.navigate(D.FORGOT_PASSWORD)
                        },
                        onBack = { navController.popBackStack() },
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
                    ForgotPasswordEmailScreen(
                        state = state,
                        sent = false,
                        onEmailChange = vm::onEmailChange,
                        onSend = vm::sendResetEmail,
                        onOpenResetLink = {},
                        onBack = { navController.popBackStack() },
                    )
                }
                composable(D.FORGOT_PASSWORD_SENT) { entry ->
                    val vm: ForgotPasswordViewModel = authViewModel(navController, entry, ForgotPasswordViewModel.Factory)
                    val state by vm.state.collectAsState()
                    // Resending stays on this screen: only clear the signal.
                    LaunchedEffect(state.emailSent) { if (state.emailSent) vm.onEmailSentHandled() }
                    ForgotPasswordEmailScreen(
                        state = state,
                        sent = true,
                        onEmailChange = vm::onEmailChange,
                        onSend = vm::sendResetEmail,
                        onOpenResetLink = { navController.navigate(D.RESET_PASSWORD) },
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
                            navController.popBackStack(D.LOGIN_PASSWORD, inclusive = false)
                            showMessageRes(R.string.password_reset_done)
                        }
                    }
                    ResetPasswordScreen(
                        state = state,
                        onNewPasswordChange = vm::onNewPasswordChange,
                        onConfirmationChange = vm::onConfirmationChange,
                        onConfirm = vm::redefinePassword,
                        onBack = { navController.popBackStack() },
                    )
                }
            }

            composable(D.HOME) {
                // TEMPORARY home: the TarsosDSP test screen (docs/teste-tarsos.md).
                Surface(Modifier.fillMaxSize()) { TarsosTestScreen() }
            }
        }
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter).safeDrawingPadding(),
        )
    }
}

/** A ViewModel shared by all the login screens (kept while any of them is open). */
@Composable
private inline fun <reified T : ViewModel> authViewModel(
    navController: NavHostController,
    entry: NavBackStackEntry,
    factory: ViewModelProvider.Factory,
): T {
    val authEntry = remember(entry) { navController.getBackStackEntry(D.AUTH) }
    return viewModel(viewModelStoreOwner = authEntry, factory = factory)
}
