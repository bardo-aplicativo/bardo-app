package app.bardo.ui.auth

import androidx.compose.runtime.Composable
import org.jetbrains.compose.resources.stringResource
import app.bardo.ui.resources.*
import app.bardo.account.CredentialRules
import app.bardo.account.EmailProblem
import app.bardo.account.PasswordProblem
import app.bardo.account.ResetCodeProblem
import app.bardo.account.UsernameProblem

// Turns the account problems into the texts in strings.xml.

@Composable
internal fun UsernameProblem.message(): String = when (this) {
    UsernameProblem.EMPTY -> stringResource(Res.string.error_username_empty)
    UsernameProblem.TOO_SHORT -> stringResource(Res.string.error_username_too_short, CredentialRules.MIN_USERNAME_LENGTH)
    UsernameProblem.INVALID_CHARACTERS -> stringResource(Res.string.error_username_invalid)
    UsernameProblem.TAKEN -> stringResource(Res.string.error_username_taken)
}

@Composable
internal fun EmailProblem.message(): String = when (this) {
    EmailProblem.EMPTY -> stringResource(Res.string.error_email_empty)
    EmailProblem.INVALID -> stringResource(Res.string.error_email_invalid)
}

@Composable
internal fun PasswordProblem.message(): String = when (this) {
    PasswordProblem.EMPTY -> stringResource(Res.string.error_password_empty)
    PasswordProblem.TOO_SHORT -> stringResource(Res.string.error_password_too_short, CredentialRules.MIN_PASSWORD_LENGTH)
    PasswordProblem.DOES_NOT_MATCH -> stringResource(Res.string.error_passwords_differ)
}

@Composable
internal fun ResetCodeProblem.message(): String = when (this) {
    ResetCodeProblem.EMPTY -> stringResource(Res.string.error_code_empty)
    ResetCodeProblem.INVALID_FORMAT -> stringResource(Res.string.error_code_format, CredentialRules.RESET_CODE_LENGTH)
    ResetCodeProblem.WRONG -> stringResource(Res.string.error_code_wrong)
    ResetCodeProblem.EXPIRED -> stringResource(Res.string.confirm_email_code_expired)
}
