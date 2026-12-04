package app.bardo.account

/**
 * What is wrong with a code from an e-mail ("redefinir senha" or "confirme seu e-mail"): empty, not
 * [CredentialRules.RESET_CODE_LENGTH] digits ([CredentialRules.checkResetCode]), refused by the
 * server because it is wrong ([WRONG]) or, for the sign-up code, because it ran out ([EXPIRED]).
 */
enum class ResetCodeProblem { EMPTY, INVALID_FORMAT, WRONG, EXPIRED }
