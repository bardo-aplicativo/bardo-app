package app.bardo.ui.auth

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import app.bardo.R
import app.bardo.account.EmailProblem
import app.bardo.account.PasswordProblem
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

    @Test
    fun emailScreenShowsTheEmailProblem() {
        rule.setContent {
            BardoTheme {
                LoginEmailScreen(
                    state = LoginUiState(email = "bardopombo", emailProblem = EmailProblem.INVALID),
                    onEmailChange = {}, onNext = {}, onBack = {}, onSocialClick = {}, onCreateAccount = {},
                )
            }
        }
        rule.onNodeWithText(text(R.string.error_email_invalid)).assertIsDisplayed()
    }

    @Test
    fun passwordScreenShowsWrongPassword() {
        rule.setContent {
            BardoTheme {
                LoginPasswordScreen(
                    state = LoginUiState(email = "a@b.co", password = "errada1", wrongPassword = true),
                    onPasswordChange = {}, onSignIn = {}, onForgotPassword = {}, onBack = {},
                )
            }
        }
        rule.onNodeWithText(text(R.string.error_password_wrong)).assertIsDisplayed()
    }

    @Test
    fun eyeButtonTogglesPasswordVisibility() {
        rule.setContent {
            BardoTheme {
                LoginPasswordScreen(
                    state = LoginUiState(password = "segredo"),
                    onPasswordChange = {}, onSignIn = {}, onForgotPassword = {}, onBack = {},
                )
            }
        }
        rule.onNodeWithContentDescription(text(R.string.show_password)).performClick()
        rule.onNodeWithContentDescription(text(R.string.hide_password)).assertIsDisplayed()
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
                    onNewPasswordChange = {}, onConfirmationChange = {}, onConfirm = {}, onBack = {},
                )
            }
        }
        rule.onNodeWithText(text(R.string.error_passwords_differ)).assertIsDisplayed()
        // Each password field has its own eye button.
        rule.onAllNodesWithContentDescription(text(R.string.show_password)).assertCountEquals(2)
    }
}
