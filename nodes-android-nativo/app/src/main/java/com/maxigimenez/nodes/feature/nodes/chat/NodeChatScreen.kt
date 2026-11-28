package com.maxigimenez.nodes.feature.nodes.chat

import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Message
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.maxigimenez.nodes.R
import com.maxigimenez.nodes.core.designsystem.component.BlockingLoadingDialog
import com.maxigimenez.nodes.core.designsystem.component.ExpandableFabMenu
import com.maxigimenez.nodes.core.designsystem.component.FabMenuItem
import com.maxigimenez.nodes.core.designsystem.component.ImageSourcePickerDialog
import com.maxigimenez.nodes.core.designsystem.component.NodesBackground
import com.maxigimenez.nodes.core.designsystem.component.rememberImagePickerState
import com.maxigimenez.nodes.core.designsystem.theme.entranceAnimation
import com.maxigimenez.nodes.core.designsystem.theme.staggeredDelay
import com.maxigimenez.nodes.domain.model.EntryType
import com.maxigimenez.nodes.feature.nodes.chat.components.BlockedEntryItem
import com.maxigimenez.nodes.feature.nodes.chat.components.CategoryFilterRow
import com.maxigimenez.nodes.feature.nodes.chat.components.CategoryPickerDialog
import com.maxigimenez.nodes.feature.nodes.chat.components.ChecklistBubble
import com.maxigimenez.nodes.feature.nodes.chat.components.CreateChecklistDialog
import com.maxigimenez.nodes.feature.nodes.chat.components.CreateReminderDialog
import com.maxigimenez.nodes.feature.nodes.chat.components.FullScreenImageViewer
import com.maxigimenez.nodes.feature.nodes.chat.components.ImageBubble
import com.maxigimenez.nodes.feature.nodes.chat.components.MessageNoteBubble
import com.maxigimenez.nodes.feature.nodes.chat.components.NoteColor
import com.maxigimenez.nodes.feature.nodes.chat.components.NoteColorPickerRow
import com.maxigimenez.nodes.feature.nodes.chat.components.ReminderBubble
import com.maxigimenez.nodes.feature.nodes.chat.components.ReportEntryDialog

@Composable
fun NodeChatRoute(
    onNavigateBack: () -> Unit,
    onOpenNodeInfo: (nodeId: String) -> Unit,
    onOpenNoteEditor: (nodeId: String, entryId: String?) -> Unit,
    onShowSnackbar: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: NodeChatViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val anonUser = stringResource(R.string.chat_anonymous_user)
    val cameraDeniedMsg = stringResource(R.string.workspace_detail_camera_permission_denied)

    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is NodeChatEffect.ShowMessage -> onShowSnackbar(effect.message.asString(context))
                NodeChatEffect.NavigateBack -> onNavigateBack()
            }
        }
    }

    val imagePicker = rememberImagePickerState(
        onImageSelected = { uriString ->
            viewModel.onAction(NodeChatAction.SendImage(uriString, anonUser))
        },
        onCameraPermissionDenied = { onShowSnackbar(cameraDeniedMsg) },
        onDismissPicker = { viewModel.onAction(NodeChatAction.DismissCreateDialog) }
    )

    NodeChatScreen(
        uiState = uiState,
        onAction = viewModel::onAction,
        onNavigateBack = onNavigateBack,
        onOpenNodeInfo = { onOpenNodeInfo(uiState.nodeId) },
        onOpenNoteEditor = { entryId -> onOpenNoteEditor(uiState.nodeId, entryId) },
        onPickFromGallery = imagePicker::pickFromGallery,
        onTakePhoto = imagePicker::takePhoto,
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NodeChatScreen(
    uiState: NodeChatUiState,
    onAction: (NodeChatAction) -> Unit,
    onNavigateBack: () -> Unit,
    onOpenNodeInfo: () -> Unit,
    onOpenNoteEditor: (entryId: String?) -> Unit,
    onPickFromGallery: () -> Unit,
    onTakePhoto: () -> Unit,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()
    val filteredEntries = uiState.filteredEntries

    LaunchedEffect(filteredEntries.size) {
        if (filteredEntries.isNotEmpty()) {
            listState.animateScrollToItem(filteredEntries.size - 1)
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        NodesBackground(speedMultiplier = 0.2f, nodeCount = 15)

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Color.Transparent,
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = uiState.node?.name ?: stringResource(R.string.common_loading),
                            maxLines = 1,
                            style = MaterialTheme.typography.titleLarge
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = onNavigateBack) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(R.string.common_back)
                            )
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = onOpenNodeInfo,
                            enabled = uiState.node != null
                        ) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = stringResource(R.string.workspace_detail_info_description)
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f)
                    )
                )
            },
            floatingActionButton = {
                ExpandableFabMenu(
                    expanded = uiState.isFabExpanded,
                    onToggle = { onAction(NodeChatAction.ToggleFabMenu) },
                    modifier = Modifier
                        .navigationBarsPadding()
                        .imePadding(),
                    items = listOf(
                        FabMenuItem(
                            icon = Icons.AutoMirrored.Filled.Message,
                            label = stringResource(R.string.chat_fab_message),
                            onClick = {
                                onAction(NodeChatAction.ToggleFabMenu)
                                onOpenNoteEditor(null)
                            }
                        ),
                        FabMenuItem(
                            icon = Icons.Default.Checklist,
                            label = stringResource(R.string.chat_fab_checklist),
                            onClick = { onAction(NodeChatAction.OpenCreateDialog(EntryType.CHECK_LIST)) }
                        ),
                        FabMenuItem(
                            icon = Icons.Default.Image,
                            label = stringResource(R.string.chat_fab_image),
                            onClick = { onAction(NodeChatAction.OpenCreateDialog(EntryType.IMAGE)) }
                        ),
                        FabMenuItem(
                            icon = Icons.Default.NotificationsActive,
                            label = stringResource(R.string.chat_fab_reminder),
                            onClick = { onAction(NodeChatAction.OpenCreateDialog(EntryType.REMINDER)) }
                        )
                    )
                )
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .imePadding()
            ) {
                CategoryFilterRow(
                    categories = uiState.availableCategories,
                    selectedCategory = uiState.selectedCategory,
                    onCategorySelected = { onAction(NodeChatAction.ToggleCategoryFilter(it)) }
                )

                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(top = 16.dp, bottom = 120.dp)
                ) {
                    itemsIndexed(filteredEntries, key = { _, entry -> entry.id }) { index, entry ->
                        val isBlocked = uiState.blockedUsers.contains(entry.userId)
                        val member = uiState.members.find { it.id == entry.userId }
                        val profilePicture = member?.profilePicture.orEmpty()
                        val displayName = entry.name.ifBlank {
                            member?.firstName?.takeIf { it.isNotBlank() }
                                ?: stringResource(R.string.chat_anonymous_user)
                        }
                        val isFromCurrentUser = entry.userId == uiState.currentUserId

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .entranceAnimation(delay = staggeredDelay(index, 30))
                                .pointerInput(entry.id, isBlocked) {
                                    detectTapGestures(
                                        onTap = {
                                            if (!isBlocked && entry.type == EntryType.MESSAGE) {
                                                onOpenNoteEditor(entry.id)
                                            }
                                        },
                                        onLongPress = {
                                            onAction(NodeChatAction.EntryLongPressed(entry))
                                        }
                                    )
                                }
                        ) {
                            if (isBlocked) {
                                BlockedEntryItem(isFromCurrentUser = isFromCurrentUser)
                            } else {
                                when (entry.type) {
                                    EntryType.MESSAGE -> MessageNoteBubble(
                                        entry = entry,
                                        userName = displayName,
                                        isFromCurrentUser = isFromCurrentUser,
                                        profilePicture = profilePicture
                                    )
                                    EntryType.IMAGE -> ImageBubble(
                                        entry = entry,
                                        userName = displayName,
                                        isFromCurrentUser = isFromCurrentUser,
                                        profilePicture = profilePicture,
                                        onImageClick = { onAction(NodeChatAction.OpenFullscreenImage(it)) }
                                    )
                                    EntryType.CHECK_LIST -> ChecklistBubble(
                                        entry = entry,
                                        userName = displayName,
                                        isFromCurrentUser = isFromCurrentUser,
                                        profilePicture = profilePicture,
                                        onItemCheckedChange = { itemIdx, checked ->
                                            onAction(
                                                NodeChatAction.ToggleChecklistItem(
                                                    entryId = entry.id,
                                                    itemIndex = itemIdx,
                                                    isChecked = checked
                                                )
                                            )
                                        }
                                    )
                                    EntryType.REMINDER -> ReminderBubble(
                                        entry = entry,
                                        userName = displayName,
                                        isFromCurrentUser = isFromCurrentUser,
                                        profilePicture = profilePicture,
                                        onItemStateChange = { itemIdx, checked ->
                                            onAction(
                                                NodeChatAction.ToggleChecklistItem(
                                                    entryId = entry.id,
                                                    itemIndex = itemIdx,
                                                    isChecked = checked
                                                )
                                            )
                                        }
                                    )
                                    EntryType.NONE -> Unit
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    when (uiState.activeCreateDialog) {
        EntryType.CHECK_LIST -> {
            CreateChecklistDialog(
                onDismiss = { onAction(NodeChatAction.DismissCreateDialog) },
                onConfirm = { title, items ->
                    onAction(NodeChatAction.CreateChecklist(title, items))
                }
            )
        }
        EntryType.IMAGE -> {
            ImageSourcePickerDialog(
                title = stringResource(R.string.chat_add_image_title),
                message = stringResource(R.string.profile_pic_change_prompt),
                onGalleryClick = onPickFromGallery,
                onCameraClick = onTakePhoto,
                onDismiss = { onAction(NodeChatAction.DismissCreateDialog) }
            )
        }
        EntryType.REMINDER -> {
            CreateReminderDialog(
                onDismiss = { onAction(NodeChatAction.DismissCreateDialog) },
                onConfirm = { title, items ->
                    onAction(NodeChatAction.CreateReminder(title, items))
                }
            )
        }
        EntryType.MESSAGE, EntryType.NONE -> Unit
    }

    val selectedEntry = uiState.selectedEntry
    if (selectedEntry != null) {
        val isFromCurrentUser = selectedEntry.userId == uiState.currentUserId
        val isTextNote = selectedEntry.type == EntryType.MESSAGE

        when (uiState.entryActionDialog) {
            EntryActionDialog.OPTIONS -> {
                AlertDialog(
                    onDismissRequest = { onAction(NodeChatAction.DismissEntryDialog) },
                    title = { Text(stringResource(R.string.chat_entry_options_title)) },
                    text = {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            if (isTextNote) {
                                Text(
                                    text = stringResource(R.string.note_option_edit),
                                    modifier = Modifier
                                        .clickable {
                                            val targetId = selectedEntry.id
                                            onAction(NodeChatAction.DismissEntryDialog)
                                            onOpenNoteEditor(targetId)
                                        }
                                        .padding(vertical = 12.dp)
                                        .fillMaxWidth()
                                )
                                Text(
                                    text = stringResource(R.string.note_option_change_color),
                                    modifier = Modifier
                                        .clickable { onAction(NodeChatAction.OpenEntryColorPicker) }
                                        .padding(vertical = 12.dp)
                                        .fillMaxWidth()
                                )
                            }

                            Text(
                                text = stringResource(R.string.chat_entry_option_add_category),
                                modifier = Modifier
                                    .clickable { onAction(NodeChatAction.OpenEntryCategoryDialog) }
                                    .padding(vertical = 12.dp)
                                    .fillMaxWidth()
                            )

                            if (!isFromCurrentUser) {
                                Text(
                                    text = stringResource(R.string.chat_entry_option_report),
                                    modifier = Modifier
                                        .clickable { onAction(NodeChatAction.OpenEntryReportDialog) }
                                        .padding(vertical = 12.dp)
                                        .fillMaxWidth()
                                )
                            }

                            if (isFromCurrentUser || uiState.isCurrentUserAdmin) {
                                Text(
                                    text = stringResource(R.string.chat_entry_option_delete),
                                    color = MaterialTheme.colorScheme.error,
                                    modifier = Modifier
                                        .clickable { onAction(NodeChatAction.DeleteSelectedEntry) }
                                        .padding(vertical = 12.dp)
                                        .fillMaxWidth()
                                )
                            }
                        }
                    },
                    confirmButton = {
                        TextButton(onClick = { onAction(NodeChatAction.DismissEntryDialog) }) {
                            Text(stringResource(R.string.common_close))
                        }
                    }
                )
            }
            EntryActionDialog.COLOR_PICKER -> {
                AlertDialog(
                    onDismissRequest = { onAction(NodeChatAction.DismissEntryDialog) },
                    title = { Text(stringResource(R.string.note_option_change_color)) },
                    text = {
                        NoteColorPickerRow(
                            selectedColor = NoteColor.fromKey(selectedEntry.colorKey),
                            onColorSelected = { onAction(NodeChatAction.UpdateSelectedEntryColor(it)) }
                        )
                    },
                    confirmButton = {
                        TextButton(onClick = { onAction(NodeChatAction.DismissEntryDialog) }) {
                            Text(stringResource(R.string.common_close))
                        }
                    }
                )
            }
            EntryActionDialog.CATEGORY -> {
                CategoryPickerDialog(
                    initialCategory = selectedEntry.category,
                    availableCategories = uiState.availableCategories,
                    onConfirm = { onAction(NodeChatAction.UpdateSelectedEntryCategory(it)) },
                    onDismiss = { onAction(NodeChatAction.DismissEntryDialog) }
                )
            }
            EntryActionDialog.REPORT -> {
                ReportEntryDialog(
                    onConfirm = { onAction(NodeChatAction.ConfirmReportSelectedEntry) },
                    onDismiss = { onAction(NodeChatAction.DismissEntryDialog) }
                )
            }
            EntryActionDialog.NONE -> Unit
        }
    }

    uiState.fullscreenImageUrl?.let { url ->
        FullScreenImageViewer(
            imageUrl = url,
            onDownloadClick = { onAction(NodeChatAction.DownloadImage(it)) },
            onDismiss = { onAction(NodeChatAction.CloseFullscreenImage) }
        )
    }

    if (uiState.isSendingImage) {
        BlockingLoadingDialog(message = stringResource(R.string.chat_image_uploading_status))
    }
}
