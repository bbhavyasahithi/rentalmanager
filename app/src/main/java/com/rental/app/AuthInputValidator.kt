package com.rental.app

internal object AuthInputValidator {
    private val emailPattern = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")

    fun isValidEmail(email: String): Boolean = email.trim().matches(emailPattern)

    fun isValidPassword(password: String): Boolean = password.length >= 8
}

internal object AuthErrorMessage {
    fun forFailure(cause: Throwable, signingUp: Boolean): String =
        when (cause) {
            is java.io.IOException ->
                "Connection problem. Check your internet connection and try again."
            else -> if (signingUp) {
                "We couldn't create the account. Check the details and try again."
            } else {
                "Sign-in failed. Check your email and password, then try again."
            }
        }
}
