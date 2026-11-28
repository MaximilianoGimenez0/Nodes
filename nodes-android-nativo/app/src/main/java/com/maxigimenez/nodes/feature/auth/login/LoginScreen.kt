package com.maxigimenez.nodes.feature.auth.login

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.maxigimenez.nodes.R
import com.maxigimenez.nodes.core.designsystem.component.AuthTextField
import com.maxigimenez.nodes.core.designsystem.component.LoadingButton
import com.maxigimenez.nodes.feature.auth.components.AuthScreenScaffold

@Composable
fun LoginRoute(
    onNavigateToSignUp: () -> Unit,
    onShowSnackbar: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: LoginViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is LoginEffect.ShowMessage -> onShowSnackbar(effect.message.asString(context))
            }
        }
    }

    LoginScreen(
        uiState = uiState,
        onAction = viewModel::onAction,
        onNavigateToSignUp = onNavigateToSignUp,
        modifier = modifier
    )
}

@Composable
fun LoginScreen(
    uiState: LoginUiState,
    onAction: (LoginAction) -> Unit,
    onNavigateToSignUp: () -> Unit,
    modifier: Modifier = Modifier
) {
    AuthScreenScaffold(
        subtitle = stringResource(R.string.login_subtitle),
        cardTitle = stringResource(R.string.login_title),
        footerLinkText = stringResource(R.string.login_navigate_to_signup_link),
        onFooterLinkClick = onNavigateToSignUp,
        modifier = modifier
    ) {
        AuthTextField(
            value = uiState.email,
            onValueChange = { onAction(LoginAction.EmailChanged(it)) },
            placeholder = stringResource(R.string.common_email),
            errorText = uiState.emailError?.asString(),
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.Email,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        )

        Spacer(modifier = Modifier.height(16.dp))

        AuthTextField(
            value = uiState.password,
            onValueChange = { onAction(LoginAction.PasswordChanged(it)) },
            placeholder = stringResource(R.string.common_password),
            isPassword = true,
            isPasswordHidden = uiState.isPasswordHidden,
            onVisibilityClick = { onAction(LoginAction.TogglePasswordVisibility) },
            errorText = uiState.passwordError?.asString(),
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        )

        Spacer(modifier = Modifier.height(32.dp))

        LoadingButton(
            text = stringResource(R.string.login_button_login),
            isLoading = uiState.isLoading,
            onClick = { onAction(LoginAction.SubmitLogin) }
        )

        Spacer(modifier = Modifier.height(8.dp))

        TextButton(onClick = { onAction(LoginAction.OpenResetDialog) }) {
            Text(
                text = stringResource(R.string.login_forgot_password),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }

    if (uiState.showResetDialog) {
        PasswordResetDialog(
            email = uiState.resetEmail,
            errorText = uiState.resetEmailError?.asString(),
            isLoading = uiState.isResetLoading,
            onEmailChange = { onAction(LoginAction.ResetEmailChanged(it)) },
            onConfirm = { onAction(LoginAction.SubmitPasswordReset) },
            onDismiss = { onAction(LoginAction.DismissResetDialog) }
        )
    }
}

@Composable
private fun PasswordResetDialog(
    email: String,
    errorText: String?,
    isLoading: Boolean,
    onEmailChange: (String) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(R.string.reset_password_dialog_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column {
                Text(
                    text = stringResource(R.string.reset_password_dialog_message),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(16.dp))
                AuthTextField(
                    value = email,
                    onValueChange = onEmailChange,
                    placeholder = stringResource(R.string.common_email),
                    errorText = errorText,
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Email,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                enabled = !isLoading
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        color = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp
                    )
                } else {
                    Text(text = stringResource(R.string.reset_password_dialog_send))
                }
            }
        },
        dismissButton = {
            if (!isLoading) {
                TextButton(onClick = onDismiss) {
                    Text(text = stringResource(R.string.common_cancel))
                }
            }
        }
    )
}
