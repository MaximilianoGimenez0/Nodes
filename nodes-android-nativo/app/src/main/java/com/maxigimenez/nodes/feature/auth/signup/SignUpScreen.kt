package com.maxigimenez.nodes.feature.auth.signup

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.maxigimenez.nodes.BuildConfig
import com.maxigimenez.nodes.R
import com.maxigimenez.nodes.core.designsystem.component.AuthTextField
import com.maxigimenez.nodes.core.designsystem.component.LoadingButton
import com.maxigimenez.nodes.feature.auth.components.AuthScreenScaffold

@Composable
fun SignUpRoute(
    onNavigateToLogin: () -> Unit,
    onShowSnackbar: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SignUpViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is SignUpEffect.ShowMessage -> onShowSnackbar(effect.message.asString(context))
            }
        }
    }

    SignUpScreen(
        uiState = uiState,
        onAction = viewModel::onAction,
        onNavigateToLogin = onNavigateToLogin,
        modifier = modifier
    )
}

@Composable
fun SignUpScreen(
    uiState: SignUpUiState,
    onAction: (SignUpAction) -> Unit,
    onNavigateToLogin: () -> Unit,
    modifier: Modifier = Modifier
) {
    AuthScreenScaffold(
        subtitle = stringResource(R.string.home_subtitle),
        cardTitle = stringResource(R.string.signup_title),
        footerLinkText = stringResource(R.string.signup_navigate_to_login_link),
        onFooterLinkClick = onNavigateToLogin,
        verticalArrangement = Arrangement.Top,
        modifier = modifier
    ) {
        AuthTextField(
            value = uiState.email,
            onValueChange = { onAction(SignUpAction.EmailChanged(it)) },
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
            onValueChange = { onAction(SignUpAction.PasswordChanged(it)) },
            placeholder = stringResource(R.string.common_password),
            isPassword = true,
            isPasswordHidden = uiState.isPasswordHidden,
            onVisibilityClick = { onAction(SignUpAction.TogglePasswordVisibility) },
            errorText = uiState.passwordError?.asString(),
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        )

        Spacer(modifier = Modifier.height(16.dp))

        AuthTextField(
            value = uiState.firstName,
            onValueChange = { onAction(SignUpAction.FirstNameChanged(it)) },
            placeholder = stringResource(R.string.common_firstname),
            errorText = uiState.firstNameError?.asString(),
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.Person,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        )

        Spacer(modifier = Modifier.height(16.dp))

        AuthTextField(
            value = uiState.lastName,
            onValueChange = { onAction(SignUpAction.LastNameChanged(it)) },
            placeholder = stringResource(R.string.common_lastname),
            errorText = uiState.lastNameError?.asString(),
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.Person,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        )

        Spacer(modifier = Modifier.height(16.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = uiState.termsAccepted,
                onCheckedChange = { onAction(SignUpAction.TermsAcceptedChanged(it)) },
                colors = CheckboxDefaults.colors(
                    checkedColor = MaterialTheme.colorScheme.primary,
                    uncheckedColor = MaterialTheme.colorScheme.outline
                )
            )

            val part1 = stringResource(R.string.signup_terms_accept_part1)
            val linkText = stringResource(R.string.signup_terms_accept_link)
            val part2 = stringResource(R.string.signup_terms_accept_part2)
            val linkColor = MaterialTheme.colorScheme.primary

            val termsText = buildAnnotatedString {
                append(part1)
                append(" ")
                withLink(
                    LinkAnnotation.Url(
                        url = BuildConfig.TERMS_URL,
                        styles = TextLinkStyles(
                            style = SpanStyle(
                                color = linkColor,
                                fontWeight = FontWeight.Bold,
                                textDecoration = TextDecoration.Underline
                            )
                        )
                    )
                ) {
                    append(linkText)
                }
                append(" ")
                append(part2)
            }

            Text(
                text = termsText,
                style = MaterialTheme.typography.bodyMedium.copy(
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            )
        }

        Spacer(modifier = Modifier.height(32.dp))

        LoadingButton(
            text = stringResource(R.string.signup_button_signup),
            isLoading = uiState.isLoading,
            enabled = uiState.canSubmit,
            onClick = { onAction(SignUpAction.SubmitSignUp) }
        )
    }
}
