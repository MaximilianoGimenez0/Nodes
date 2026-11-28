package com.maxigimenez.nodes.feature.auth.login

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.maxigimenez.nodes.R
import com.maxigimenez.nodes.core.common.UiText
import com.maxigimenez.nodes.core.common.toAppError
import com.maxigimenez.nodes.core.common.toUiText
import com.maxigimenez.nodes.domain.repository.AuthRepository
import com.maxigimenez.nodes.domain.validator.AuthValidator
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import javax.inject.Inject

@HiltViewModel
class LoginViewModel @Inject constructor(
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(LoginUiState())
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    private val _effects = Channel<LoginEffect>(Channel.BUFFERED)
    val effects: Flow<LoginEffect> = _effects.receiveAsFlow()

    fun onAction(action: LoginAction) {
        when (action) {
            is LoginAction.EmailChanged -> _uiState.update {
                it.copy(email = action.value, emailError = null)
            }
            is LoginAction.PasswordChanged -> _uiState.update {
                it.copy(password = action.value, passwordError = null)
            }
            LoginAction.TogglePasswordVisibility -> _uiState.update {
                it.copy(isPasswordHidden = !it.isPasswordHidden)
            }
            LoginAction.SubmitLogin -> submitLogin()
            LoginAction.OpenResetDialog -> _uiState.update {
                it.copy(
                    showResetDialog = true,
                    resetEmail = it.email.trim(),
                    resetEmailError = null
                )
            }
            LoginAction.DismissResetDialog -> _uiState.update { state ->
                if (state.isResetLoading) state else state.copy(showResetDialog = false)
            }
            is LoginAction.ResetEmailChanged -> _uiState.update {
                it.copy(resetEmail = action.value, resetEmailError = null)
            }
            LoginAction.SubmitPasswordReset -> submitPasswordReset()
        }
    }

    private fun submitLogin() {
        val current = _uiState.value
        if (current.isLoading) return

        val cleanEmail = current.email.trim()
        val isEmailValid = AuthValidator.isValidEmail(cleanEmail)
        val isPasswordValid = AuthValidator.isValidPassword(current.password)

        _uiState.update {
            it.copy(
                email = cleanEmail,
                emailError = if (isEmailValid) null else UiText.StringResource(R.string.validation_email_invalid),
                passwordError = if (isPasswordValid) null else UiText.StringResource(R.string.validation_password_too_short)
            )
        }

        if (!isEmailValid || !isPasswordValid) return

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            try {
                withTimeout(AUTH_TIMEOUT_MS) {
                    authRepository.login(cleanEmail, current.password)
                }
                _uiState.update { it.copy(isLoading = false) }
            } catch (e: TimeoutCancellationException) {
                _uiState.update { it.copy(isLoading = false) }
                _effects.send(LoginEffect.ShowMessage(UiText.StringResource(R.string.auth_error_network)))
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false) }
                _effects.send(LoginEffect.ShowMessage(e.toAppError().toUiText()))
            }
        }
    }

    private fun submitPasswordReset() {
        val cleanResetEmail = _uiState.value.resetEmail.trim()
        if (!AuthValidator.isValidEmail(cleanResetEmail)) {
            _uiState.update {
                it.copy(
                    resetEmail = cleanResetEmail,
                    resetEmailError = UiText.StringResource(R.string.validation_email_invalid)
                )
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(resetEmail = cleanResetEmail, isResetLoading = true) }
            try {
                withTimeout(AUTH_TIMEOUT_MS) {
                    authRepository.sendPasswordResetEmail(cleanResetEmail)
                }
                _uiState.update { it.copy(isResetLoading = false, showResetDialog = false) }
                _effects.send(
                    LoginEffect.ShowMessage(UiText.StringResource(R.string.reset_password_success_message))
                )
            } catch (e: TimeoutCancellationException) {
                _uiState.update { it.copy(isResetLoading = false) }
                _effects.send(LoginEffect.ShowMessage(UiText.StringResource(R.string.auth_error_network)))
            } catch (e: Exception) {
                _uiState.update { it.copy(isResetLoading = false) }
                _effects.send(LoginEffect.ShowMessage(e.toAppError().toUiText()))
            }
        }
    }

    private companion object {
        const val AUTH_TIMEOUT_MS = 30_000L
    }
}
