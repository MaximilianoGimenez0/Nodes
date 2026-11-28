package com.maxigimenez.nodes.feature.nodes.chat

import android.util.Log
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.maxigimenez.nodes.R
import com.maxigimenez.nodes.core.common.UiText
import com.maxigimenez.nodes.core.navigation.NodeChatRoute
import com.maxigimenez.nodes.core.platform.ImageCompressor
import com.maxigimenez.nodes.core.platform.MediaStorageSaver
import com.maxigimenez.nodes.core.platform.ReminderAlarmScheduler
import com.maxigimenez.nodes.domain.model.ChecklistItem
import com.maxigimenez.nodes.domain.model.EntryType
import com.maxigimenez.nodes.domain.model.NodeEntry
import com.maxigimenez.nodes.domain.repository.AuthRepository
import com.maxigimenez.nodes.domain.repository.NodeRepository
import com.maxigimenez.nodes.domain.repository.UserRepository
import com.maxigimenez.nodes.feature.nodes.chat.components.NoteColor
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import javax.inject.Inject
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class NodeChatViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val nodeRepository: NodeRepository,
    private val userRepository: UserRepository,
    private val authRepository: AuthRepository,
    private val imageCompressor: ImageCompressor,
    private val mediaStorageSaver: MediaStorageSaver,
    private val reminderAlarmScheduler: ReminderAlarmScheduler
) : ViewModel() {

    private val nodeId: String = savedStateHandle.toRoute<NodeChatRoute>().nodeId

    private val _uiState = MutableStateFlow(
        NodeChatUiState(
            nodeId = nodeId,
            currentUserId = authRepository.currentUserId
        )
    )
    val uiState: StateFlow<NodeChatUiState> = _uiState.asStateFlow()

    private val _effects = Channel<NodeChatEffect>(Channel.BUFFERED)
    val effects: Flow<NodeChatEffect> = _effects.receiveAsFlow()

    private var lastLoadedMemberIds: List<String> = emptyList()
    private var hasNotifiedNotFound = false

    init {
        viewModelScope.launch {
            nodeRepository.observeNodeDetails(nodeId).collect { node ->
                if (node == null) {
                    _uiState.update { it.copy(node = null, members = emptyList()) }
                    if (!hasNotifiedNotFound) {
                        hasNotifiedNotFound = true
                        _effects.send(
                            NodeChatEffect.ShowMessage(UiText.StringResource(R.string.workspace_load_data_error))
                        )
                        _effects.send(NodeChatEffect.NavigateBack)
                    }
                } else {
                    hasNotifiedNotFound = false
                    _uiState.update { it.copy(node = node) }
                    if (node.members != lastLoadedMemberIds) {
                        lastLoadedMemberIds = node.members
                        val profiles = nodeRepository.getNodeMembers(node.members)
                        _uiState.update { it.copy(members = profiles) }
                    }
                }
            }
        }

        viewModelScope.launch {
            nodeRepository.observeNodeEntries(nodeId).collect { entries ->
                val categories = entries
                    .mapNotNull { it.category }
                    .filter { it.isNotBlank() }
                    .distinct()
                    .sorted()

                _uiState.update { current ->
                    val validFilter = current.selectedCategory?.takeIf { it in categories }
                    current.copy(
                        entries = entries,
                        availableCategories = categories,
                        selectedCategory = validFilter
                    )
                }
                reminderAlarmScheduler.syncReminders(nodeId, entries)
            }
        }

        viewModelScope.launch {
            authRepository.observeAuthState()
                .distinctUntilChanged()
                .flatMapLatest { uid ->
                    _uiState.update { it.copy(currentUserId = uid) }
                    if (uid != null) userRepository.observeUserProfile(uid) else flowOf(null)
                }
                .collect { profile ->
                    _uiState.update { it.copy(currentUserProfile = profile) }
                }
        }
    }

    fun onAction(action: NodeChatAction) {
        when (action) {
            NodeChatAction.ToggleFabMenu -> _uiState.update {
                it.copy(isFabExpanded = !it.isFabExpanded)
            }
            is NodeChatAction.OpenCreateDialog -> _uiState.update {
                it.copy(isFabExpanded = false, activeCreateDialog = action.type)
            }
            NodeChatAction.DismissCreateDialog -> _uiState.update {
                it.copy(activeCreateDialog = EntryType.NONE)
            }
            is NodeChatAction.ToggleCategoryFilter -> _uiState.update { current ->
                current.copy(
                    selectedCategory = if (current.selectedCategory == action.category) null else action.category
                )
            }
            is NodeChatAction.CreateChecklist -> addEntry(
                type = EntryType.CHECK_LIST,
                value = action.title,
                items = action.items
            )
            is NodeChatAction.CreateReminder -> addEntry(
                type = EntryType.REMINDER,
                value = action.title,
                items = action.items
            )
            is NodeChatAction.SendImage -> sendImageEntry(action.uriString, action.fallbackUserName)
            is NodeChatAction.ToggleChecklistItem -> toggleChecklistItem(
                entryId = action.entryId,
                itemIndex = action.itemIndex,
                isChecked = action.isChecked
            )
            is NodeChatAction.EntryLongPressed -> _uiState.update {
                it.copy(
                    selectedEntry = action.entry,
                    entryActionDialog = EntryActionDialog.OPTIONS
                )
            }
            NodeChatAction.OpenEntryColorPicker -> _uiState.update {
                it.copy(entryActionDialog = EntryActionDialog.COLOR_PICKER)
            }
            NodeChatAction.OpenEntryCategoryDialog -> _uiState.update {
                it.copy(entryActionDialog = EntryActionDialog.CATEGORY)
            }
            NodeChatAction.OpenEntryReportDialog -> _uiState.update {
                it.copy(entryActionDialog = EntryActionDialog.REPORT)
            }
            NodeChatAction.DeleteSelectedEntry -> deleteSelectedEntry()
            is NodeChatAction.UpdateSelectedEntryColor -> updateSelectedEntryColor(action.color)
            is NodeChatAction.UpdateSelectedEntryCategory -> updateSelectedEntryCategory(action.category)
            NodeChatAction.ConfirmReportSelectedEntry -> reportSelectedEntry()
            NodeChatAction.DismissEntryDialog -> _uiState.update {
                it.copy(selectedEntry = null, entryActionDialog = EntryActionDialog.NONE)
            }
            is NodeChatAction.OpenFullscreenImage -> _uiState.update {
                it.copy(fullscreenImageUrl = action.imageUrl)
            }
            NodeChatAction.CloseFullscreenImage -> _uiState.update {
                it.copy(fullscreenImageUrl = null)
            }
            is NodeChatAction.DownloadImage -> downloadImage(action.imageUrl)
        }
    }

    private fun addEntry(type: EntryType, value: String, items: List<ChecklistItem>) {
        val currentUserId = authRepository.currentUserId ?: return
        val profile = _uiState.value.currentUserProfile
        _uiState.update { it.copy(activeCreateDialog = EntryType.NONE) }

        val entry = NodeEntry(
            value = value,
            type = type,
            name = profile?.firstName?.takeIf { it.isNotBlank() } ?: "",
            profilePicture = profile?.profilePicture.orEmpty(),
            items = items,
            userId = currentUserId,
            createdAt = null
        )

        viewModelScope.launch {
            try {
                nodeRepository.addNodeEntry(nodeId, entry)
            } catch (e: Exception) {
                Log.e(TAG, "Error agregando entrada", e)
                _effects.send(
                    NodeChatEffect.ShowMessage(UiText.StringResource(R.string.workspace_entry_add_error))
                )
            }
        }
    }

    private fun sendImageEntry(uriString: String, fallbackUserName: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSendingImage = true, activeCreateDialog = EntryType.NONE) }
            var resultMessage: UiText? = null
            try {
                withTimeout(30.seconds) {
                    val compressed = imageCompressor.compressUri(uriString)
                    if (compressed == null) {
                        resultMessage = UiText.StringResource(R.string.workspace_detail_image_process_error)
                        return@withTimeout
                    }
                    val currentUserId = authRepository.currentUserId
                    if (currentUserId == null) {
                        resultMessage = UiText.StringResource(R.string.workspace_unauthenticated_error)
                        return@withTimeout
                    }
                    val downloadUrl = nodeRepository.uploadEntryImage(nodeId, compressed)
                    val profile = _uiState.value.currentUserProfile
                    val newEntry = NodeEntry(
                        value = downloadUrl,
                        type = EntryType.IMAGE,
                        name = profile?.firstName?.takeIf { it.isNotBlank() } ?: fallbackUserName,
                        profilePicture = profile?.profilePicture.orEmpty(),
                        items = emptyList(),
                        userId = currentUserId,
                        createdAt = null
                    )
                    nodeRepository.addNodeEntry(nodeId, newEntry)
                    resultMessage = UiText.StringResource(R.string.chat_image_send_success)
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Timeout subiendo imagen de chat", e)
                resultMessage = UiText.StringResource(R.string.chat_image_upload_timeout)
            } catch (e: Exception) {
                Log.e(TAG, "Error subiendo imagen de chat", e)
                resultMessage = UiText.StringResource(R.string.workspace_entry_add_error)
            } finally {
                _uiState.update { it.copy(isSendingImage = false) }
                resultMessage?.let { _effects.send(NodeChatEffect.ShowMessage(it)) }
            }
        }
    }

    private fun toggleChecklistItem(entryId: String, itemIndex: Int, isChecked: Boolean) {
        val currentEntry = _uiState.value.entries.firstOrNull { it.id == entryId } ?: return
        if (itemIndex !in currentEntry.items.indices) return

        val updatedItems = currentEntry.items.mapIndexed { idx, item ->
            if (idx == itemIndex) item.copy(isChecked = isChecked) else item
        }

        viewModelScope.launch {
            try {
                nodeRepository.updateChecklistItemState(nodeId, entryId, updatedItems)
            } catch (e: Exception) {
                Log.e(TAG, "Error actualizando item de checklist", e)
                _effects.send(
                    NodeChatEffect.ShowMessage(UiText.StringResource(R.string.workspace_checklist_update_error))
                )
            }
        }
    }

    private fun deleteSelectedEntry() {
        val entry = _uiState.value.selectedEntry ?: return
        _uiState.update { it.copy(selectedEntry = null, entryActionDialog = EntryActionDialog.NONE) }

        if (authRepository.currentUserId == null) {
            viewModelScope.launch {
                _effects.send(
                    NodeChatEffect.ShowMessage(UiText.StringResource(R.string.workspace_delete_auth_error))
                )
            }
            return
        }

        viewModelScope.launch {
            try {
                nodeRepository.deleteNodeEntry(nodeId, entry.id)
                if (entry.type == EntryType.REMINDER) {
                    reminderAlarmScheduler.cancel(entry.id)
                }
                _effects.send(
                    NodeChatEffect.ShowMessage(UiText.StringResource(R.string.workspace_delete_entry_success))
                )
            } catch (e: Exception) {
                Log.e(TAG, "Error eliminando entrada", e)
                _effects.send(
                    NodeChatEffect.ShowMessage(UiText.StringResource(R.string.workspace_delete_entry_error))
                )
            }
        }
    }

    private fun updateSelectedEntryColor(color: NoteColor) {
        val entry = _uiState.value.selectedEntry ?: return
        _uiState.update { it.copy(selectedEntry = null, entryActionDialog = EntryActionDialog.NONE) }

        viewModelScope.launch {
            try {
                nodeRepository.updateEntryColor(nodeId, entry.id, color.key)
            } catch (e: Exception) {
                Log.e(TAG, "Error actualizando color de entrada", e)
                _effects.send(
                    NodeChatEffect.ShowMessage(UiText.StringResource(R.string.note_update_error))
                )
            }
        }
    }

    private fun updateSelectedEntryCategory(category: String?) {
        val entry = _uiState.value.selectedEntry ?: return
        val normalized = category.orEmpty()
        _uiState.update { it.copy(selectedEntry = null, entryActionDialog = EntryActionDialog.NONE) }

        viewModelScope.launch {
            try {
                nodeRepository.updateEntryCategory(nodeId, entry.id, normalized)
                if (normalized.isNotBlank()) {
                    _effects.send(
                        NodeChatEffect.ShowMessage(
                            UiText.StringResource(R.string.workspace_category_update_success, normalized)
                        )
                    )
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error actualizando categoría", e)
                _effects.send(
                    NodeChatEffect.ShowMessage(UiText.StringResource(R.string.workspace_category_update_error))
                )
            }
        }
    }

    private fun reportSelectedEntry() {
        val entry = _uiState.value.selectedEntry ?: return
        val currentUserId = authRepository.currentUserId ?: return
        _uiState.update { it.copy(selectedEntry = null, entryActionDialog = EntryActionDialog.NONE) }

        viewModelScope.launch {
            try {
                nodeRepository.reportEntry(nodeId, entry, currentUserId)
                _effects.send(
                    NodeChatEffect.ShowMessage(UiText.StringResource(R.string.report_success))
                )
            } catch (e: Exception) {
                Log.e(TAG, "Error reportando entrada", e)
                _effects.send(
                    NodeChatEffect.ShowMessage(UiText.StringResource(R.string.report_error))
                )
            }
        }
    }

    private fun downloadImage(imageUrl: String) {
        viewModelScope.launch {
            val saved = mediaStorageSaver.downloadAndSaveImage(imageUrl)
            val msgRes = if (saved) R.string.chat_image_save_success else R.string.chat_image_save_error
            _effects.send(NodeChatEffect.ShowMessage(UiText.StringResource(msgRes)))
        }
    }

    private companion object {
        const val TAG = "NodeChatViewModel"
    }
}
