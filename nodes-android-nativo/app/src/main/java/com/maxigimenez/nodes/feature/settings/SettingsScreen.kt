package com.maxigimenez.nodes.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.maxigimenez.nodes.R
import com.maxigimenez.nodes.core.designsystem.component.BlockingLoadingDialog
import com.maxigimenez.nodes.core.designsystem.component.CharacterLimitedOutlinedTextField
import com.maxigimenez.nodes.core.designsystem.component.EditableAvatar
import com.maxigimenez.nodes.core.designsystem.component.FullScreenLoadingOverlay
import com.maxigimenez.nodes.core.designsystem.component.ImageSourcePickerDialog
import com.maxigimenez.nodes.core.designsystem.component.rememberImagePickerState
import com.maxigimenez.nodes.core.designsystem.theme.entranceAnimation
import com.maxigimenez.nodes.core.platform.NotificationHelper
import com.maxigimenez.nodes.domain.model.AppLanguage
import com.maxigimenez.nodes.domain.model.AppTheme
import com.maxigimenez.nodes.feature.settings.components.FontSizeSlider
import com.maxigimenez.nodes.feature.settings.components.SectionDescription
import com.maxigimenez.nodes.feature.settings.components.SectionHeader
import com.maxigimenez.nodes.feature.settings.components.SettingSwitchItem

@Composable
fun SettingsRoute(
    onShowSnackbar: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var isPushEnabled by remember {
        mutableStateOf(NotificationHelper.isPushNotificationsEnabled(context))
    }
    var isRemindersEnabled by remember {
        mutableStateOf(NotificationHelper.isRemindersNotificationsEnabled(context))
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                isPushEnabled = NotificationHelper.isPushNotificationsEnabled(context)
                isRemindersEnabled = NotificationHelper.isRemindersNotificationsEnabled(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is SettingsEffect.ShowMessage -> onShowSnackbar(effect.message.asString(context))
            }
        }
    }

    val cameraDeniedMsg = stringResource(R.string.permission_camera_denied)
    val imagePicker = rememberImagePickerState(
        onImageSelected = { uriString ->
            viewModel.onAction(SettingsAction.UploadProfilePicture(uriString))
        },
        onCameraPermissionDenied = { onShowSnackbar(cameraDeniedMsg) },
        onDismissPicker = { viewModel.onAction(SettingsAction.DismissImagePicker) }
    )

    SettingsScreen(
        uiState = uiState,
        isPushNotificationsEnabled = isPushEnabled,
        isRemindersNotificationsEnabled = isRemindersEnabled,
        onAction = viewModel::onAction,
        onPickFromGallery = imagePicker::pickFromGallery,
        onTakePhoto = imagePicker::takePhoto,
        onOpenNotificationSettings = { NotificationHelper.openNotificationSettings(context) },
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    uiState: SettingsUiState,
    isPushNotificationsEnabled: Boolean,
    isRemindersNotificationsEnabled: Boolean,
    onAction: (SettingsAction) -> Unit,
    onPickFromGallery: () -> Unit,
    onTakePhoto: () -> Unit,
    onOpenNotificationSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    var isLanguageMenuExpanded by remember { mutableStateOf(false) }
    var isThemeMenuExpanded by remember { mutableStateOf(false) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.settings),
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.SemiBold
                        )
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .entranceAnimation(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Top
        ) {
            Spacer(modifier = Modifier.height(16.dp))

            EditableAvatar(
                imageUrl = uiState.userProfile?.profilePicture,
                contentDescription = stringResource(R.string.profile_pic_desc),
                emptyDescription = stringResource(R.string.profile_pic_empty_desc),
                editDescription = stringResource(R.string.profile_pic_change_desc),
                onEditClick = { onAction(SettingsAction.OpenImagePicker) },
                modifier = Modifier.size(100.dp)
            )

            Spacer(modifier = Modifier.height(24.dp))
            SectionHeader(stringResource(R.string.profile_section))
            SectionDescription(stringResource(R.string.profile_description))
            Spacer(modifier = Modifier.height(16.dp))

            CharacterLimitedOutlinedTextField(
                value = uiState.firstNameInput,
                onValueChange = { onAction(SettingsAction.FirstNameChanged(it)) },
                maxLength = 40,
                label = { Text(stringResource(R.string.common_firstname)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(16.dp))

            CharacterLimitedOutlinedTextField(
                value = uiState.lastNameInput,
                onValueChange = { onAction(SettingsAction.LastNameChanged(it)) },
                maxLength = 40,
                label = { Text(stringResource(R.string.common_lastname)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(16.dp))

            OutlinedTextField(
                value = uiState.email,
                onValueChange = {},
                label = { Text(stringResource(R.string.common_email)) },
                readOnly = true,
                modifier = Modifier.fillMaxWidth()
            )

            if (uiState.isProfileDirty) {
                Spacer(modifier = Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.End)
                ) {
                    OutlinedButton(onClick = { onAction(SettingsAction.ResetProfileEdits) }) {
                        Text(stringResource(R.string.common_cancel))
                    }
                    Button(onClick = { onAction(SettingsAction.SaveProfileEdits) }) {
                        Text(stringResource(R.string.confirm))
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
            HorizontalDivider()
            Spacer(modifier = Modifier.height(16.dp))

            SectionHeader(stringResource(R.string.application_section))
            SectionDescription(stringResource(R.string.application_description))
            Spacer(modifier = Modifier.height(16.dp))

            ExposedDropdownMenuBox(
                expanded = isLanguageMenuExpanded,
                onExpandedChange = { isLanguageMenuExpanded = !isLanguageMenuExpanded },
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = languageLabel(uiState.settings.language),
                    onValueChange = {},
                    readOnly = true,
                    label = { Text(stringResource(R.string.language)) },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = isLanguageMenuExpanded) },
                    modifier = Modifier
                        .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                        .fillMaxWidth()
                )
                ExposedDropdownMenu(
                    expanded = isLanguageMenuExpanded,
                    onDismissRequest = { isLanguageMenuExpanded = false }
                ) {
                    AppLanguage.entries.forEach { language ->
                        DropdownMenuItem(
                            text = { Text(languageLabel(language)) },
                            onClick = {
                                isLanguageMenuExpanded = false
                                onAction(SettingsAction.LanguageSelected(language))
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            ExposedDropdownMenuBox(
                expanded = isThemeMenuExpanded,
                onExpandedChange = { isThemeMenuExpanded = !isThemeMenuExpanded },
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = themeLabel(uiState.settings.theme),
                    onValueChange = {},
                    readOnly = true,
                    label = { Text(stringResource(R.string.theme)) },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = isThemeMenuExpanded) },
                    modifier = Modifier
                        .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                        .fillMaxWidth()
                )
                ExposedDropdownMenu(
                    expanded = isThemeMenuExpanded,
                    onDismissRequest = { isThemeMenuExpanded = false }
                ) {
                    AppTheme.entries.forEach { theme ->
                        DropdownMenuItem(
                            text = { Text(themeLabel(theme)) },
                            onClick = {
                                isThemeMenuExpanded = false
                                onAction(SettingsAction.ThemeSelected(theme))
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            FontSizeSlider(
                currentOption = uiState.settings.fontSize,
                onOptionChange = { onAction(SettingsAction.FontSizeSelected(it)) }
            )

            Spacer(modifier = Modifier.height(24.dp))
            HorizontalDivider()
            Spacer(modifier = Modifier.height(16.dp))

            SectionHeader(stringResource(R.string.notifications_section))
            SectionDescription(stringResource(R.string.notifications_description))
            Spacer(modifier = Modifier.height(16.dp))

            SettingSwitchItem(
                text = stringResource(R.string.allow_push_notifications),
                checked = isPushNotificationsEnabled,
                onCheckedChange = { onOpenNotificationSettings() }
            )

            Spacer(modifier = Modifier.height(16.dp))

            SettingSwitchItem(
                text = stringResource(R.string.allow_reminders_notifications),
                checked = isRemindersNotificationsEnabled,
                onCheckedChange = { onOpenNotificationSettings() }
            )

            Spacer(modifier = Modifier.height(32.dp))
            HorizontalDivider()
            Spacer(modifier = Modifier.height(16.dp))

            Button(
                modifier = Modifier.fillMaxWidth(),
                shape = RectangleShape,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                enabled = !uiState.isAuthLoading,
                onClick = { onAction(SettingsAction.SignOut) }
            ) {
                Text(stringResource(R.string.logout))
            }

            Spacer(modifier = Modifier.height(16.dp))

            OutlinedButton(
                modifier = Modifier.fillMaxWidth(),
                shape = RectangleShape,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                onClick = { onAction(SettingsAction.OpenDeleteAccountDialog) }
            ) {
                Text(stringResource(R.string.delete_account))
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    if (uiState.showDeleteAccountDialog) {
        AlertDialog(
            onDismissRequest = { onAction(SettingsAction.DismissDeleteAccountDialog) },
            title = { Text(stringResource(R.string.delete_account_dialog_title)) },
            text = { Text(stringResource(R.string.delete_account_dialog_message)) },
            confirmButton = {
                TextButton(
                    onClick = { onAction(SettingsAction.ConfirmDeleteAccount) },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Text(stringResource(R.string.confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { onAction(SettingsAction.DismissDeleteAccountDialog) }) {
                    Text(stringResource(R.string.common_cancel))
                }
            }
        )
    }

    if (uiState.showImagePickerDialog) {
        ImageSourcePickerDialog(
            title = stringResource(R.string.profile_pic_change_title),
            message = stringResource(R.string.profile_pic_change_prompt),
            onGalleryClick = onPickFromGallery,
            onCameraClick = onTakePhoto,
            onDismiss = { onAction(SettingsAction.DismissImagePicker) }
        )
    }

    if (uiState.isAuthLoading) {
        FullScreenLoadingOverlay(message = stringResource(R.string.common_loading))
    }

    if (uiState.isUploadingImage) {
        BlockingLoadingDialog(message = stringResource(R.string.chat_image_uploading_status))
    }
}

@Composable
private fun languageLabel(language: AppLanguage): String = when (language) {
    AppLanguage.SPANISH -> stringResource(R.string.language_spanish)
    AppLanguage.ENGLISH -> stringResource(R.string.language_english)
    AppLanguage.PORTUGUESE -> stringResource(R.string.language_portuguese)
}

@Composable
private fun themeLabel(theme: AppTheme): String = when (theme) {
    AppTheme.SYSTEM -> stringResource(R.string.theme_system)
    AppTheme.LIGHT -> stringResource(R.string.theme_light)
    AppTheme.DARK -> stringResource(R.string.theme_dark)
}
