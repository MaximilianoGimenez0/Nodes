package com.maxigimenez.nodes.feature.settings

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.maxigimenez.nodes.R
import com.maxigimenez.nodes.core.common.UiText
import com.maxigimenez.nodes.core.common.toAppError
import com.maxigimenez.nodes.core.common.toUiText
import com.maxigimenez.nodes.core.platform.ImageCompressor
import com.maxigimenez.nodes.domain.model.AppLanguage
import com.maxigimenez.nodes.domain.model.AppSettings
import com.maxigimenez.nodes.domain.model.AppTheme
import com.maxigimenez.nodes.domain.model.FontScaleOption
import com.maxigimenez.nodes.domain.repository.AuthRepository
import com.maxigimenez.nodes.domain.repository.SettingsRepository
import com.maxigimenez.nodes.domain.repository.UserRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import javax.inject.Inject
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val authRepository: AuthRepository,
    private val userRepository: UserRepository,
    private val imageCompressor: ImageCompressor
) : ViewModel() {

    val appSettings: StateFlow<AppSettings> = settingsRepository.appSettings
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = AppSettings()
        )

    val persistedLanguage: Flow<AppLanguage> = settingsRepository.appSettings
        .map { it.language }
        .distinctUntilChanged()

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    private val _effects = Channel<SettingsEffect>(Channel.BUFFERED)
    val effects: Flow<SettingsEffect> = _effects.receiveAsFlow()

    init {
        viewModelScope.launch {
            settingsRepository.appSettings.collect { settings ->
                _uiState.update { it.copy(settings = settings) }
            }
        }

        viewModelScope.launch {
            authRepository.observeAuthState()
                .distinctUntilChanged()
                .flatMapLatest { uid ->
                    if (uid != null) userRepository.observeUserProfile(uid) else flowOf(null)
                }
                .collect { profile ->
                    _uiState.update { current ->
                        val shouldSyncInputs = current.userProfile?.id != profile?.id || !current.isProfileDirty
                        current.copy(
                            userProfile = profile,
                            firstNameInput = if (shouldSyncInputs) profile?.firstName.orEmpty() else current.firstNameInput,
                            lastNameInput = if (shouldSyncInputs) profile?.lastName.orEmpty() else current.lastNameInput
                        )
                    }
                }
        }
    }

    fun onAction(action: SettingsAction) {
        when (action) {
            is SettingsAction.FirstNameChanged -> _uiState.update { it.copy(firstNameInput = action.value) }
            is SettingsAction.LastNameChanged -> _uiState.update { it.copy(lastNameInput = action.value) }
            SettingsAction.ResetProfileEdits -> _uiState.update {
                it.copy(
                    firstNameInput = it.userProfile?.firstName.orEmpty(),
                    lastNameInput = it.userProfile?.lastName.orEmpty()
                )
            }
            SettingsAction.SaveProfileEdits -> saveProfileEdits()
            SettingsAction.OpenImagePicker -> _uiState.update { it.copy(showImagePickerDialog = true) }
            SettingsAction.DismissImagePicker -> _uiState.update { it.copy(showImagePickerDialog = false) }
            is SettingsAction.UploadProfilePicture -> uploadProfilePicture(action.uriString)
            is SettingsAction.LanguageSelected -> viewModelScope.launch {
                settingsRepository.setLanguage(action.language)
            }
            is SettingsAction.ThemeSelected -> viewModelScope.launch {
                settingsRepository.setTheme(action.theme)
            }
            is SettingsAction.FontSizeSelected -> viewModelScope.launch {
                settingsRepository.setFontSize(action.option)
            }
            SettingsAction.SignOut -> signOut()
            SettingsAction.OpenDeleteAccountDialog -> _uiState.update { it.copy(showDeleteAccountDialog = true) }
            SettingsAction.DismissDeleteAccountDialog -> _uiState.update { it.copy(showDeleteAccountDialog = false) }
            SettingsAction.ConfirmDeleteAccount -> deleteAccount()
        }
    }

    private fun saveProfileEdits() {
        val uid = authRepository.currentUserId ?: return
        val current = _uiState.value
        val firstName = current.firstNameInput.trim()
        val lastName = current.lastNameInput.trim()

        viewModelScope.launch {
            try {
                userRepository.updateUserInfo(
                    uid = uid,
                    firstName = firstName,
                    lastName = lastName,
                    email = current.userProfile?.email
                )
                _uiState.update {
                    it.copy(
                        firstNameInput = firstName,
                        lastNameInput = lastName
                    )
                }
                _effects.send(
                    SettingsEffect.ShowMessage(UiText.StringResource(R.string.profile_data_update_success))
                )
            } catch (e: Exception) {
                Log.e(TAG, "Error actualizando perfil", e)
                _effects.send(
                    SettingsEffect.ShowMessage(
                        UiText.StringResource(
                            R.string.workspace_generic_save_error,
                            e.message ?: "Error"
                        )
                    )
                )
            }
        }
    }

    private fun uploadProfilePicture(uriString: String) {
        val uid = authRepository.currentUserId ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isUploadingImage = true, showImagePickerDialog = false) }
            var resultMessage: UiText? = null
            try {
                withTimeout(30.seconds) {
                    val compressed = imageCompressor.compressUri(uriString)
                    if (compressed == null) {
                        resultMessage = UiText.StringResource(R.string.workspace_detail_image_process_error)
                        return@withTimeout
                    }
                    userRepository.uploadProfilePicture(uid, compressed)
                    resultMessage = UiText.StringResource(R.string.profile_picture_update_success)
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Timeout al subir foto de perfil", e)
                resultMessage = UiText.StringResource(R.string.chat_image_upload_timeout)
            } catch (e: Exception) {
                Log.e(TAG, "Error al subir foto de perfil", e)
                resultMessage = UiText.StringResource(R.string.error_image)
            } finally {
                _uiState.update { it.copy(isUploadingImage = false) }
                resultMessage?.let { _effects.send(SettingsEffect.ShowMessage(it)) }
            }
        }
    }

    private fun signOut() {
        viewModelScope.launch {
            _uiState.update { it.copy(isAuthLoading = true) }
            try {
                authRepository.signOut()
            } catch (e: Exception) {
                Log.w(TAG, "Error al cerrar sesión", e)
            } finally {
                _uiState.update { it.copy(isAuthLoading = false) }
            }
        }
    }

    private fun deleteAccount() {
        viewModelScope.launch {
            _uiState.update { it.copy(showDeleteAccountDialog = false, isAuthLoading = true) }
            try {
                authRepository.deleteAccount()
                _effects.send(
                    SettingsEffect.ShowMessage(UiText.StringResource(R.string.delete_account_success))
                )
            } catch (e: Exception) {
                Log.e(TAG, "Error al eliminar cuenta", e)
                _effects.send(SettingsEffect.ShowMessage(e.toAppError().toUiText()))
            } finally {
                _uiState.update { it.copy(isAuthLoading = false) }
            }
        }
    }

    private companion object {
        const val TAG = "SettingsViewModel"
    }
}
