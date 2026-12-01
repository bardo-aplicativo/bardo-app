package app.bardo.ui.auth

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import app.bardo.R
import app.bardo.account.EmailProblem
import app.bardo.account.PasswordProblem
import app.bardo.account.ResetCodeProblem
import app.bardo.account.UsernameProblem
import app.bardo.ui.theme.BardoTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Checks the states that were not in Figma (errors, password eye) on a real Android screen. */
@RunWith(AndroidJUnit4::class)
class LoginScreensTest {

    @get:Rule
    val rule = createComposeRule()

    private fun text(id: Int, vararg args: Any) =
        InstrumentationRegistry.getInstrumentation().targetContext.getString(id, *args)

    private fun showLogin(state: LoginUiState) = rule.setContent {
        BardoTheme {
            LoginScreen(
                state = state,
                onEmailChange = {}, onPasswordChange = {}, onSubmit = {}, onForgotPassword = {},
                onSocialClick = {}, onCreateAccount = {},
            )
        }
    }

    @Test
    fun loginShowsTheEmailProblem() {
        showLogin(LoginUiState(email = "bardopombo", emailProblem = EmailProblem.INVALID))
        rule.onNodeWithText(text(R.string.error_email_invalid)).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun loginShowsWrongPassword() {
        showLogin(LoginUiState(email = "a@b.co", password = "errada1", wrongPassword = true))
        rule.onNodeWithText(text(R.string.error_password_wrong)).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun eyeButtonTogglesPasswordVisibility() {
        showLogin(LoginUiState(password = "segredo"))
        rule.onNodeWithContentDescription(text(R.string.show_password)).performScrollTo().performClick()
        rule.onNodeWithContentDescription(text(R.string.hide_password)).assertExists()
    }

    @Test
    fun signUpShowsEachFieldProblem() {
        rule.setContent {
            BardoTheme {
                SignUpScreen(
                    state = SignUpUiState(
                        username = "ab",
                        usernameProblem = UsernameProblem.TOO_SHORT,
                        email = "a@b.co",
                        emailAlreadyUsed = true,
                    ),
                    onUsernameChange = {}, onEmailChange = {}, onPasswordChange = {}, onSubmit = {},
                    onSocialClick = {}, onSignIn = {},
                )
            }
        }
        rule.onNodeWithText(text(R.string.error_username_too_short, 3)).performScrollTo().assertIsDisplayed()
        rule.onNodeWithText(text(R.string.error_email_already_used)).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun resetScreenShowsMismatchUnderConfirmation() {
        rule.setContent {
            BardoTheme {
                ResetPasswordScreen(
                    state = ForgotPasswordUiState(
                        newPassword = "violao123",
                        confirmation = "violao124",
                        newPasswordProblem = PasswordProblem.DOES_NOT_MATCH,
                    ),
                    onCodeChange = {}, onNewPasswordChange = {}, onConfirmationChange = {}, onConfirm = {}, onBack = {},
                )
            }
        }
        rule.onNodeWithText(text(R.string.error_passwords_differ)).performScrollTo().assertIsDisplayed()
        // Each password field has its own eye button.
        rule.onAllNodesWithContentDescription(text(R.string.show_password)).assertCountEquals(2)
    }

    @Test
    fun resetScreenShowsWrongCodeUnderTheCodeField() {
        rule.setContent {
            BardoTheme {
                ResetPasswordScreen(
                    state = ForgotPasswordUiState(code = "000000", codeProblem = ResetCodeProblem.WRONG),
                    onCodeChange = {}, onNewPasswordChange = {}, onConfirmationChange = {}, onConfirm = {}, onBack = {},
                )
            }
        }
        rule.onNodeWithText(text(R.string.reset_code_label)).performScrollTo().assertIsDisplayed()
        rule.onNodeWithText(text(R.string.error_code_wrong)).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun signUpShowsUsernameTaken() {
        rule.setContent {
            BardoTheme {
                SignUpScreen(
                    state = SignUpUiState(username = "bardo_o_pombo67", usernameProblem = UsernameProblem.TAKEN),
                    onUsernameChange = {}, onEmailChange = {}, onPasswordChange = {}, onSubmit = {},
                    onSocialClick = {}, onSignIn = {},
                )
            }
        }
        rule.onNodeWithText(text(R.string.error_username_taken)).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun accountCreatedPopUpShowsAndCloses() {
        var closed = false
        rule.setContent { BardoTheme { AccountCreatedDialog(onDismiss = { closed = true }) } }
        rule.onNodeWithText(text(R.string.account_created_title)).assertIsDisplayed()
        rule.onNodeWithText(text(R.string.account_created_message)).assertIsDisplayed()
        rule.onNodeWithText(text(R.string.account_created_ok)).performClick()
        org.junit.Assert.assertTrue("the pop-up closes", closed)
    }
}
