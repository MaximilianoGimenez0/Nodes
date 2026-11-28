package com.maxigimenez.nodes.feature.nodes.chat

import com.maxigimenez.nodes.core.common.UiText
import com.maxigimenez.nodes.domain.model.ChecklistItem
import com.maxigimenez.nodes.domain.model.EntryType
import com.maxigimenez.nodes.domain.model.Node
import com.maxigimenez.nodes.domain.model.NodeEntry
import com.maxigimenez.nodes.domain.model.UserProfile
import com.maxigimenez.nodes.feature.nodes.chat.components.NoteColor

enum class EntryActionDialog {
    NONE,
    OPTIONS,
    COLOR_PICKER,
    CATEGORY,
    REPORT
}

data class NodeChatUiState(
    val nodeId: String = "",
    val node: Node? = null,
    val entries: List<NodeEntry> = emptyList(),
    val members: List<UserProfile> = emptyList(),
    val availableCategories: List<String> = emptyList(),
    val selectedCategory: String? = null,
    val currentUserId: String? = null,
    val currentUserProfile: UserProfile? = null,
    val isFabExpanded: Boolean = false,
    val activeCreateDialog: EntryType = EntryType.NONE,
    val selectedEntry: NodeEntry? = null,
    val entryActionDialog: EntryActionDialog = EntryActionDialog.NONE,
    val fullscreenImageUrl: String? = null,
    val isSendingImage: Boolean = false
) {
    val filteredEntries: List<NodeEntry>
        get() = if (selectedCategory == null) {
            entries
        } else {
            entries.filter { it.category == selectedCategory }
        }

    val blockedUsers: List<String>
        get() = currentUserProfile?.blockedUsers.orEmpty()

    val isCurrentUserAdmin: Boolean
        get() = node?.isAdmin(currentUserId) == true
}

sealed interface NodeChatAction {
    data object ToggleFabMenu : NodeChatAction
    data class OpenCreateDialog(val type: EntryType) : NodeChatAction
    data object DismissCreateDialog : NodeChatAction
    data class ToggleCategoryFilter(val category: String) : NodeChatAction
    data class CreateChecklist(val title: String, val items: List<ChecklistItem>) : NodeChatAction
    data class CreateReminder(val title: String, val items: List<ChecklistItem>) : NodeChatAction
    data class SendImage(val uriString: String, val fallbackUserName: String) : NodeChatAction
    data class ToggleChecklistItem(val entryId: String, val itemIndex: Int, val isChecked: Boolean) : NodeChatAction
    data class EntryLongPressed(val entry: NodeEntry) : NodeChatAction
    data object OpenEntryColorPicker : NodeChatAction
    data object OpenEntryCategoryDialog : NodeChatAction
    data object OpenEntryReportDialog : NodeChatAction
    data object DeleteSelectedEntry : NodeChatAction
    data class UpdateSelectedEntryColor(val color: NoteColor) : NodeChatAction
    data class UpdateSelectedEntryCategory(val category: String?) : NodeChatAction
    data object ConfirmReportSelectedEntry : NodeChatAction
    data object DismissEntryDialog : NodeChatAction
    data class OpenFullscreenImage(val imageUrl: String) : NodeChatAction
    data object CloseFullscreenImage : NodeChatAction
    data class DownloadImage(val imageUrl: String) : NodeChatAction
}

sealed interface NodeChatEffect {
    data class ShowMessage(val message: UiText) : NodeChatEffect
    data object NavigateBack : NodeChatEffect
}
