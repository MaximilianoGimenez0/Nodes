package com.maxigimenez.nodes.feature.settings

import com.maxigimenez.nodes.core.common.UiText
import com.maxigimenez.nodes.domain.model.AppLanguage
import com.maxigimenez.nodes.domain.model.AppSettings
import com.maxigimenez.nodes.domain.model.AppTheme
import com.maxigimenez.nodes.domain.model.FontScaleOption
import com.maxigimenez.nodes.domain.model.UserProfile

data class SettingsUiState(
    val settings: AppSettings = AppSettings(),
    val userProfile: UserProfile? = null,
    val firstNameInput: String = "",
    val lastNameInput: String = "",
    val isUploadingImage: Boolean = false,
    val isAuthLoading: Boolean = false,
    val showImagePickerDialog: Boolean = false,
    val showDeleteAccountDialog: Boolean = false
) {
    val email: String
        get() = userProfile?.email.orEmpty()

    val isProfileDirty: Boolean
        get() = firstNameInput != (userProfile?.firstName ?: "") ||
            lastNameInput != (userProfile?.lastName ?: "")
}

sealed interface SettingsAction {
    data class FirstNameChanged(val value: String) : SettingsAction
    data class LastNameChanged(val value: String) : SettingsAction
    data object ResetProfileEdits : SettingsAction
    data object SaveProfileEdits : SettingsAction
    data object OpenImagePicker : SettingsAction
    data object DismissImagePicker : SettingsAction
    data class UploadProfilePicture(val uriString: String) : SettingsAction
    data class LanguageSelected(val language: AppLanguage) : SettingsAction
    data class ThemeSelected(val theme: AppTheme) : SettingsAction
    data class FontSizeSelected(val option: FontScaleOption) : SettingsAction
    data object SignOut : SettingsAction
    data object OpenDeleteAccountDialog : SettingsAction
    data object DismissDeleteAccountDialog : SettingsAction
    data object ConfirmDeleteAccount : SettingsAction
}

sealed interface SettingsEffect {
    data class ShowMessage(val message: UiText) : SettingsEffect
}
