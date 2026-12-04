package app.bardo.ui.auth

import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import app.bardo.R
import app.bardo.account.CredentialRules
import app.bardo.account.FakeAuthRepository
import app.bardo.ui.theme.BardoTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** "Confirme seu e-mail" on a real Android screen, with the fake account server. */
@RunWith(AndroidJUnit4::class)
class ConfirmEmailScreenTest {

    @get:Rule
    val rule = createComposeRule()

    private fun text(id: Int, vararg args: Any) =
        InstrumentationRegistry.getInstrumentation().targetContext.getString(id, *args)

    private val repository = FakeAuthRepository(delayMillis = 0, requireEmailConfirmation = true)

    private fun show(vm: ConfirmEmailViewModel) = rule.setContent {
        BardoTheme {
            val state by vm.state.collectAsState()
            ConfirmEmailScreen(state, vm::onCodeChange, vm::confirm, vm::resend, onBack = {})
        }
    }

    private fun codeField() =
        rule.onNodeWithContentDescription(text(R.string.confirm_email_code_description, CredentialRules.RESET_CODE_LENGTH))

    @Test
    fun aWrongCodeIsShownAndTheRightOneConfirms() {
        val vm = ConfirmEmailViewModel(repository, resendWaitSeconds = 1)
        rule.runOnIdle { vm.start("aluno@bardo.app", codeJustSent = true) }
        show(vm)
        rule.onNodeWithText(text(R.string.confirm_email_headline)).assertIsDisplayed()
        rule.onNodeWithText(text(R.string.confirm_email_body, CredentialRules.RESET_CODE_LENGTH, "aluno@bardo.app")).assertIsDisplayed()

        // The 6th digit sends the code at once: no need to tap "Confirmar".
        codeField().performTextInput(FakeAuthRepository.WRONG_CODE)
        rule.waitUntil(5_000) { vm.state.value.codeProblem != null }
        rule.onNodeWithText(text(R.string.confirm_email_code_wrong)).performScrollTo().assertIsDisplayed()

        rule.runOnIdle { vm.onCodeChange("123456") }
        rule.waitUntil(5_000) { vm.state.value.confirmed }
        assertTrue(vm.state.value.confirmed)
    }

    @Test
    fun anExpiredCodeAsksForANewOne() {
        val vm = ConfirmEmailViewModel(repository, resendWaitSeconds = 1)
        rule.runOnIdle { vm.start("aluno@bardo.app", codeJustSent = true) }
        show(vm)
        codeField().performTextInput(FakeAuthRepository.EXPIRED_CODE)
        rule.waitUntil(5_000) { vm.state.value.codeProblem != null }
        rule.onNodeWithText(text(R.string.confirm_email_code_expired)).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun theBoxesTakeOnlyDigits() {
        val vm = ConfirmEmailViewModel(repository, resendWaitSeconds = 1)
        rule.runOnIdle { vm.start("aluno@bardo.app", codeJustSent = true) }
        show(vm)
        codeField().performTextInput("12a3")
        rule.runOnIdle { assertEquals("123", vm.state.value.code) }
    }

    @Test
    fun cadastroConfirmadoGoesToTheLogin() {
        var wentToLogin = false
        rule.setContent { BardoTheme { SignUpConfirmedScreen(onGoToLogin = { wentToLogin = true }) } }
        rule.onNodeWithText(text(R.string.sign_up_confirmed_title)).assertIsDisplayed()
        rule.onNodeWithText(text(R.string.sign_up_confirmed_go_to_login)).performScrollTo().performClick()
        assertTrue(wentToLogin)
    }

    @Test
    fun resendWaitsAndThenSendsANewCode() {
        val vm = ConfirmEmailViewModel(repository, resendWaitSeconds = 2)
        rule.runOnIdle { vm.start("aluno@bardo.app", codeJustSent = true) }
        show(vm)
        // The countdown may already be at 1: check only the start of "Reenviar código em N s".
        val waiting = text(R.string.confirm_email_resend_wait, 0).substringBefore("0")
        rule.onNodeWithText(waiting, substring = true).performScrollTo().assertIsNotEnabled()

        rule.waitUntil(5_000) { vm.state.value.resendInSeconds == 0 }
        rule.onNodeWithText(text(R.string.confirm_email_resend)).performScrollTo().assertIsEnabled().performClick()
        rule.waitUntil(5_000) { repository.codesResent == 1 }
        assertEquals(1, repository.codesResent)
    }
}
