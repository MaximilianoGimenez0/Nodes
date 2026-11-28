package com.maxigimenez.nodes.feature.nodes.info

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.maxigimenez.nodes.R
import com.maxigimenez.nodes.core.common.DateFormatters
import com.maxigimenez.nodes.core.designsystem.component.BlockingLoadingDialog
import com.maxigimenez.nodes.core.designsystem.component.EditableAvatar
import com.maxigimenez.nodes.core.designsystem.component.ImageSourcePickerDialog
import com.maxigimenez.nodes.core.designsystem.component.TextInputDialog
import com.maxigimenez.nodes.core.designsystem.component.rememberImagePickerState
import com.maxigimenez.nodes.core.designsystem.theme.entranceAnimation
import com.maxigimenez.nodes.feature.nodes.info.components.ConfirmBlockDialog
import com.maxigimenez.nodes.feature.nodes.info.components.ConfirmLeaveNodeDialog
import com.maxigimenez.nodes.feature.nodes.info.components.MemberListItem
import com.maxigimenez.nodes.feature.nodes.info.components.MemberOptionsDialog

@Composable
fun NodeInfoRoute(
    onNavigateBack: () -> Unit,
    onNavigateToNodesList: () -> Unit,
    onShowSnackbar: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: NodeInfoViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is NodeInfoEffect.ShowMessage -> onShowSnackbar(effect.message.asString(context))
                NodeInfoEffect.NavigateToNodesList -> onNavigateToNodesList()
            }
        }
    }

    val cameraDeniedMsg = stringResource(R.string.workspace_detail_camera_permission_denied)
    val imagePicker = rememberImagePickerState(
        onImageSelected = { uriString ->
            viewModel.onAction(NodeInfoAction.UploadNodePicture(uriString))
        },
        onCameraPermissionDenied = { onShowSnackbar(cameraDeniedMsg) },
        onDismissPicker = { viewModel.onAction(NodeInfoAction.DismissImagePicker) }
    )

    NodeInfoScreen(
        uiState = uiState,
        onAction = viewModel::onAction,
        onNavigateBack = onNavigateBack,
        onPickFromGallery = imagePicker::pickFromGallery,
        onTakePhoto = imagePicker::takePhoto,
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NodeInfoScreen(
    uiState: NodeInfoUiState,
    onAction: (NodeInfoAction) -> Unit,
    onNavigateBack: () -> Unit,
    onPickFromGallery: () -> Unit,
    onTakePhoto: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val node = uiState.node

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.workspace_detail_info_title)) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.workspace_detail_back_to_chat_description)
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { onAction(NodeInfoAction.OpenLeaveDialog) }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                            contentDescription = stringResource(R.string.leave_node),
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f)
                )
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .navigationBarsPadding()
                .entranceAnimation(),
            contentPadding = PaddingValues(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                EditableAvatar(
                    imageUrl = node?.workspacePicture,
                    contentDescription = stringResource(R.string.workspace_detail_picture_description),
                    emptyDescription = stringResource(R.string.workspace_detail_no_image_description),
                    editDescription = stringResource(R.string.workspace_detail_change_picture_title),
                    fallbackIcon = Icons.Default.Apartment,
                    onEditClick = { onAction(NodeInfoAction.OpenImagePicker) },
                    modifier = Modifier.size(120.dp)
                )
            }

            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = node?.name.orEmpty(),
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = { onAction(NodeInfoAction.OpenRenameDialog) }) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = stringResource(R.string.workspace_detail_change_name_description)
                        )
                    }
                }
            }

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Text(
                            text = stringResource(R.string.workspace_detail_invite_code_label),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        SelectionContainer {
                            Text(
                                text = node?.inviteCode ?: stringResource(R.string.common_not_available),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            item {
                Text(
                    text = DateFormatters.formatLongDate(node?.createdAt, context),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            item {
                Text(
                    text = stringResource(R.string.workspace_detail_members_label, uiState.members.size),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            items(uiState.members, key = { it.id }) { member ->
                MemberListItem(
                    user = member,
                    isAdmin = node?.isAdmin(member.id) == true,
                    onLongClick = { onAction(NodeInfoAction.MemberLongPressed(member)) }
                )
                HorizontalDivider(Modifier.padding(horizontal = 8.dp))
            }
        }
    }

    val selectedMember = uiState.selectedMember
    if (selectedMember != null) {
        val isBlocked = uiState.currentUserProfile?.isUserBlocked(selectedMember.id) == true
        when (uiState.memberDialogMode) {
            MemberDialogMode.OPTIONS -> {
                MemberOptionsDialog(
                    isBlocked = isBlocked,
                    canManageRoles = uiState.isCurrentUserAdmin && node?.isOwner(selectedMember.id) != true,
                    isTargetAdmin = node?.isAdmin(selectedMember.id) == true,
                    onToggleBlockClick = {
                        onAction(
                            if (isBlocked) NodeInfoAction.OpenUnblockConfirm
                            else NodeInfoAction.OpenBlockConfirm
                        )
                    },
                    onToggleAdminClick = { onAction(NodeInfoAction.ToggleSelectedMemberAdminRole) },
                    onDismiss = { onAction(NodeInfoAction.DismissMemberDialog) }
                )
            }
            MemberDialogMode.CONFIRM_BLOCK -> {
                ConfirmBlockDialog(
                    isUnblock = false,
                    onConfirm = { onAction(NodeInfoAction.ConfirmBlockMember) },
                    onDismiss = { onAction(NodeInfoAction.DismissMemberDialog) }
                )
            }
            MemberDialogMode.CONFIRM_UNBLOCK -> {
                ConfirmBlockDialog(
                    isUnblock = true,
                    onConfirm = { onAction(NodeInfoAction.ConfirmUnblockMember) },
                    onDismiss = { onAction(NodeInfoAction.DismissMemberDialog) }
                )
            }
            MemberDialogMode.NONE -> Unit
        }
    }

    if (uiState.showRenameDialog) {
        TextInputDialog(
            initialValue = node?.name.orEmpty(),
            title = stringResource(R.string.dialog_change_name_title),
            label = stringResource(R.string.common_name),
            onConfirm = { onAction(NodeInfoAction.ConfirmRename(it)) },
            onDismiss = { onAction(NodeInfoAction.DismissRenameDialog) }
        )
    }

    if (uiState.showImagePickerDialog) {
        ImageSourcePickerDialog(
            title = stringResource(R.string.workspace_detail_change_picture_title),
            message = stringResource(R.string.workspace_detail_change_picture_prompt),
            onGalleryClick = onPickFromGallery,
            onCameraClick = onTakePhoto,
            onDismiss = { onAction(NodeInfoAction.DismissImagePicker) }
        )
    }

    if (uiState.showLeaveDialog) {
        ConfirmLeaveNodeDialog(
            isAdmin = uiState.isCurrentUserAdmin,
            onConfirm = { onAction(NodeInfoAction.ConfirmLeaveNode) },
            onDismiss = { onAction(NodeInfoAction.DismissLeaveDialog) }
        )
    }

    if (uiState.isUploadingImage) {
        BlockingLoadingDialog(message = stringResource(R.string.chat_image_uploading_status))
    }
}
