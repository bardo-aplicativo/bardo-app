package app.bardo.account

/**
 * What is wrong with the code from the "redefinir senha" e-mail: empty, not
 * [CredentialRules.RESET_CODE_LENGTH] digits ([CredentialRules.checkResetCode]), or refused by the
 * server because it is wrong or expired ([WRONG]).
 */
enum class ResetCodeProblem { EMPTY, INVALID_FORMAT, WRONG }
