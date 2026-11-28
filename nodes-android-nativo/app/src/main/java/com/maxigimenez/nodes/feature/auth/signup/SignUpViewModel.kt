package com.maxigimenez.nodes.feature.auth.signup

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
class SignUpViewModel @Inject constructor(
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(SignUpUiState())
    val uiState: StateFlow<SignUpUiState> = _uiState.asStateFlow()

    private val _effects = Channel<SignUpEffect>(Channel.BUFFERED)
    val effects: Flow<SignUpEffect> = _effects.receiveAsFlow()

    fun onAction(action: SignUpAction) {
        when (action) {
            is SignUpAction.EmailChanged -> _uiState.update {
                it.copy(email = action.value, emailError = null)
            }
            is SignUpAction.PasswordChanged -> _uiState.update {
                it.copy(password = action.value, passwordError = null)
            }
            SignUpAction.TogglePasswordVisibility -> _uiState.update {
                it.copy(isPasswordHidden = !it.isPasswordHidden)
            }
            is SignUpAction.FirstNameChanged -> _uiState.update {
                it.copy(firstName = action.value, firstNameError = null)
            }
            is SignUpAction.LastNameChanged -> _uiState.update {
                it.copy(lastName = action.value, lastNameError = null)
            }
            is SignUpAction.TermsAcceptedChanged -> _uiState.update {
                it.copy(termsAccepted = action.accepted)
            }
            SignUpAction.SubmitSignUp -> submitSignUp()
        }
    }

    private fun submitSignUp() {
        val current = _uiState.value
        if (current.isLoading) return

        val cleanEmail = current.email.trim()
        val cleanFirstName = current.firstName.trim()
        val cleanLastName = current.lastName.trim()

        val isEmailValid = AuthValidator.isValidEmail(cleanEmail)
        val isPasswordValid = AuthValidator.isValidPassword(current.password)
        val isFirstNameValid = AuthValidator.isNotBlank(cleanFirstName)
        val isLastNameValid = AuthValidator.isNotBlank(cleanLastName)

        _uiState.update {
            it.copy(
                email = cleanEmail,
                firstName = cleanFirstName,
                lastName = cleanLastName,
                emailError = if (isEmailValid) null else UiText.StringResource(R.string.validation_email_invalid),
                passwordError = if (isPasswordValid) null else UiText.StringResource(R.string.validation_password_too_short),
                firstNameError = if (isFirstNameValid) null else UiText.StringResource(R.string.validation_field_required),
                lastNameError = if (isLastNameValid) null else UiText.StringResource(R.string.validation_field_required)
            )
        }

        if (!isEmailValid || !isPasswordValid || !isFirstNameValid || !isLastNameValid) return

        if (!current.termsAccepted) {
            viewModelScope.launch {
                _effects.send(SignUpEffect.ShowMessage(UiText.StringResource(R.string.auth_terms_error)))
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            try {
                withTimeout(AUTH_TIMEOUT_MS) {
                    authRepository.signUp(
                        email = cleanEmail,
                        password = current.password,
                        firstName = cleanFirstName,
                        lastName = cleanLastName
                    )
                }
                _uiState.update { it.copy(isLoading = false) }
            } catch (e: TimeoutCancellationException) {
                _uiState.update { it.copy(isLoading = false) }
                _effects.send(SignUpEffect.ShowMessage(UiText.StringResource(R.string.auth_error_network)))
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false) }
                _effects.send(SignUpEffect.ShowMessage(e.toAppError().toUiText()))
            }
        }
    }

    private companion object {
        const val AUTH_TIMEOUT_MS = 30_000L
    }
}
