package app.bardo.ui.auth

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import app.bardo.R
import app.bardo.account.CredentialRules
import app.bardo.account.EmailProblem
import app.bardo.account.PasswordProblem
import app.bardo.account.UsernameProblem

// Turns the account problems into the texts in strings.xml.

@Composable
internal fun UsernameProblem.message(): String = when (this) {
    UsernameProblem.EMPTY -> stringResource(R.string.error_username_empty)
    UsernameProblem.TOO_SHORT -> stringResource(R.string.error_username_too_short, CredentialRules.MIN_USERNAME_LENGTH)
    UsernameProblem.INVALID_CHARACTERS -> stringResource(R.string.error_username_invalid)
}

@Composable
internal fun EmailProblem.message(): String = when (this) {
    EmailProblem.EMPTY -> stringResource(R.string.error_email_empty)
    EmailProblem.INVALID -> stringResource(R.string.error_email_invalid)
}

@Composable
internal fun PasswordProblem.message(): String = when (this) {
    PasswordProblem.EMPTY -> stringResource(R.string.error_password_empty)
    PasswordProblem.TOO_SHORT -> stringResource(R.string.error_password_too_short, CredentialRules.MIN_PASSWORD_LENGTH)
    PasswordProblem.DOES_NOT_MATCH -> stringResource(R.string.error_passwords_differ)
}
