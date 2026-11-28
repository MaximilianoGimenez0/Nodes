package com.maxigimenez.nodes.feature.auth.login

import com.maxigimenez.nodes.core.common.UiText

data class LoginUiState(
    val email: String = "",
    val password: String = "",
    val isPasswordHidden: Boolean = true,
    val emailError: UiText? = null,
    val passwordError: UiText? = null,
    val isLoading: Boolean = false,
    val showResetDialog: Boolean = false,
    val resetEmail: String = "",
    val resetEmailError: UiText? = null,
    val isResetLoading: Boolean = false
)

sealed interface LoginAction {
    data class EmailChanged(val value: String) : LoginAction
    data class PasswordChanged(val value: String) : LoginAction
    data object TogglePasswordVisibility : LoginAction
    data object SubmitLogin : LoginAction
    data object OpenResetDialog : LoginAction
    data object DismissResetDialog : LoginAction
    data class ResetEmailChanged(val value: String) : LoginAction
    data object SubmitPasswordReset : LoginAction
}

sealed interface LoginEffect {
    data class ShowMessage(val message: UiText) : LoginEffect
}
