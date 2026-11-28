package com.maxigimenez.nodes.core.common

import com.maxigimenez.nodes.R

class AppException(
    val error: AppError,
    cause: Throwable? = null
) : Exception(error.toString(), cause)

sealed interface AppError {
    sealed interface Auth : AppError {
        data object Network : Auth
        data object InvalidUser : Auth
        data object InvalidCredentials : Auth
        data object InvalidEmail : Auth
        data object UserDisabled : Auth
        data object TooManyRequests : Auth
        data object OperationNotAllowed : Auth
        data object WeakPassword : Auth
        data object UserCollision : Auth
        data class SaveProfileFailed(val detail: String) : Auth
        data class Unknown(val message: String? = null) : Auth
    }

    data object Unauthenticated : AppError
    data object Timeout : AppError
    data class Unknown(val message: String? = null) : AppError
}

fun AppError.toUiText(): UiText = when (this) {
    AppError.Auth.Network -> UiText.StringResource(R.string.auth_error_network)
    AppError.Auth.InvalidUser -> UiText.StringResource(R.string.auth_error_invalid_user)
    AppError.Auth.InvalidCredentials -> UiText.StringResource(R.string.auth_error_invalid_credentials)
    AppError.Auth.InvalidEmail -> UiText.StringResource(R.string.auth_error_invalid_email)
    AppError.Auth.UserDisabled -> UiText.StringResource(R.string.auth_error_user_disabled)
    AppError.Auth.TooManyRequests -> UiText.StringResource(R.string.auth_error_too_many_requests)
    AppError.Auth.OperationNotAllowed -> UiText.StringResource(R.string.auth_error_operation_not_allowed)
    AppError.Auth.WeakPassword -> UiText.StringResource(R.string.auth_error_weak_password)
    AppError.Auth.UserCollision -> UiText.StringResource(R.string.auth_error_user_collision)
    is AppError.Auth.SaveProfileFailed -> UiText.StringResource(R.string.auth_error_save_profile, detail)
    is AppError.Auth.Unknown -> message?.takeIf { it.isNotBlank() }
        ?.let { UiText.DynamicString(it) }
        ?: UiText.StringResource(R.string.auth_error_unknown)
    AppError.Unauthenticated -> UiText.StringResource(R.string.workspace_unauthenticated_error)
    AppError.Timeout -> UiText.StringResource(R.string.chat_image_upload_timeout)
    is AppError.Unknown -> message?.takeIf { it.isNotBlank() }
        ?.let { UiText.DynamicString(it) }
        ?: UiText.StringResource(R.string.auth_error_unknown)
}

fun Throwable.toAppError(): AppError = when (this) {
    is AppException -> error
    else -> AppError.Unknown(localizedMessage)
}
