package app.bardo.account

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CredentialRulesTest {

    @Test
    fun `user names follow the Figma example`() {
        assertNull(CredentialRules.checkUsername("bardo_o_pombo67"))
        assertNull(CredentialRules.checkUsername("João.Silva"))
        assertEquals(UsernameProblem.EMPTY, CredentialRules.checkUsername("  "))
        assertEquals(UsernameProblem.TOO_SHORT, CredentialRules.checkUsername("ab"))
        assertEquals(UsernameProblem.INVALID_CHARACTERS, CredentialRules.checkUsername("bardo pombo"))
        assertEquals(UsernameProblem.INVALID_CHARACTERS, CredentialRules.checkUsername("bardo@pombo"))
    }

    @Test
    fun `valid e-mails pass`() {
        assertNull(CredentialRules.checkEmail("bardopombo@gmail.com"))
        assertNull(CredentialRules.checkEmail("  aluno.teste@ufpe.br  "))
    }

    @Test
    fun `empty e-mail is reported as empty`() {
        assertEquals(EmailProblem.EMPTY, CredentialRules.checkEmail(""))
        assertEquals(EmailProblem.EMPTY, CredentialRules.checkEmail("   "))
    }

    @Test
    fun `e-mail without at sign or dot is invalid`() {
        assertEquals(EmailProblem.INVALID, CredentialRules.checkEmail("bardopombo"))
        assertEquals(EmailProblem.INVALID, CredentialRules.checkEmail("bardopombo@gmail"))
        assertEquals(EmailProblem.INVALID, CredentialRules.checkEmail("bardo pombo@gmail.com"))
    }

    @Test
    fun `password needs the minimum length`() {
        assertEquals(PasswordProblem.EMPTY, CredentialRules.checkPassword(""))
        assertEquals(PasswordProblem.TOO_SHORT, CredentialRules.checkPassword("a".repeat(CredentialRules.MIN_PASSWORD_LENGTH - 1)))
        assertNull(CredentialRules.checkPassword("a".repeat(CredentialRules.MIN_PASSWORD_LENGTH)))
    }

    @Test
    fun `new password and confirmation must match`() {
        assertNull(CredentialRules.checkNewPassword("violao123", "violao123"))
        assertEquals(PasswordProblem.DOES_NOT_MATCH, CredentialRules.checkNewPassword("violao123", "violao124"))
    }

    @Test
    fun `a short new password is reported before the mismatch`() {
        assertEquals(PasswordProblem.TOO_SHORT, CredentialRules.checkNewPassword("abc", "abd"))
    }

    @Test
    fun `reset code must have the right number of digits`() {
        assertEquals(ResetCodeProblem.EMPTY, CredentialRules.checkResetCode(""))
        assertEquals(ResetCodeProblem.EMPTY, CredentialRules.checkResetCode("  "))
        assertEquals(ResetCodeProblem.INVALID_FORMAT, CredentialRules.checkResetCode("12345"))
        assertEquals(ResetCodeProblem.INVALID_FORMAT, CredentialRules.checkResetCode("1234567"))
        assertEquals(ResetCodeProblem.INVALID_FORMAT, CredentialRules.checkResetCode("12a456"))
        assertNull(CredentialRules.checkResetCode("123456"))
        assertNull(CredentialRules.checkResetCode(" 123 456 "))
    }
}
