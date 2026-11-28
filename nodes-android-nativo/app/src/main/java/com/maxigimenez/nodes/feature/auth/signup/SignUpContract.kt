package com.maxigimenez.nodes.feature.auth.signup

import com.maxigimenez.nodes.core.common.UiText

data class SignUpUiState(
    val email: String = "",
    val password: String = "",
    val isPasswordHidden: Boolean = true,
    val firstName: String = "",
    val lastName: String = "",
    val termsAccepted: Boolean = false,
    val emailError: UiText? = null,
    val passwordError: UiText? = null,
    val firstNameError: UiText? = null,
    val lastNameError: UiText? = null,
    val isLoading: Boolean = false
) {
    val canSubmit: Boolean
        get() = email.isNotBlank() &&
            password.isNotBlank() &&
            firstName.isNotBlank() &&
            lastName.isNotBlank() &&
            termsAccepted &&
            !isLoading
}

sealed interface SignUpAction {
    data class EmailChanged(val value: String) : SignUpAction
    data class PasswordChanged(val value: String) : SignUpAction
    data object TogglePasswordVisibility : SignUpAction
    data class FirstNameChanged(val value: String) : SignUpAction
    data class LastNameChanged(val value: String) : SignUpAction
    data class TermsAcceptedChanged(val accepted: Boolean) : SignUpAction
    data object SubmitSignUp : SignUpAction
}

sealed interface SignUpEffect {
    data class ShowMessage(val message: UiText) : SignUpEffect
}
