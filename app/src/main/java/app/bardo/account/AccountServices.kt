package app.bardo.account

/**
 * Where the app gets its [AuthRepository]. Today it is the fake one; when the real server exists,
 * only this line changes.
 */
object AccountServices {
    val authRepository: AuthRepository by lazy { FakeAuthRepository() }
}
