package com.maxigimenez.nodes.domain.validator

object AuthValidator {
    private val EMAIL_REGEX = Regex(
        "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$"
    )

    fun isValidEmail(email: String): Boolean {
        val trimmed = email.trim()
        return trimmed.isNotBlank() && EMAIL_REGEX.matches(trimmed)
    }

    fun isValidPassword(password: String): Boolean = password.length >= 6

    fun isNotBlank(value: String): Boolean = value.isNotBlank()
}
