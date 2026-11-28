package com.maxigimenez.nodes.feature.nodes.editor

import com.maxigimenez.nodes.core.common.UiText
import com.maxigimenez.nodes.domain.model.NodeEntry
import com.maxigimenez.nodes.feature.nodes.chat.components.NoteColor

data class NoteEditorUiState(
    val isNewNote: Boolean = true,
    val existingEntry: NodeEntry? = null,
    val title: String = "",
    val body: String = "",
    val selectedColor: NoteColor = NoteColor.DEFAULT,
    val selectedCategory: String? = null,
    val availableCategories: List<String> = emptyList(),
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val isFromCurrentUser: Boolean = true,
    val isCurrentUserAdmin: Boolean = false,
    val showColorPalette: Boolean = false,
    val showCategoryDialog: Boolean = false,
    val showDeleteConfirm: Boolean = false,
    val showReportConfirm: Boolean = false,
    val hasChanges: Boolean = false,
    val isInitialized: Boolean = false
) {
    val hasContent: Boolean
        get() = title.isNotBlank() || body.isNotBlank()

    val canDelete: Boolean
        get() = existingEntry != null && (isFromCurrentUser || isCurrentUserAdmin)

    val canReport: Boolean
        get() = existingEntry != null && !isFromCurrentUser
}

sealed interface NoteEditorAction {
    data class TitleChanged(val value: String) : NoteEditorAction
    data class BodyChanged(val value: String) : NoteEditorAction
    data class InsertBullet(val cursorPosition: Int) : NoteEditorAction
    data object Undo : NoteEditorAction
    data object Redo : NoteEditorAction
    data object ToggleColorPalette : NoteEditorAction
    data object HideColorPalette : NoteEditorAction
    data class ColorSelected(val color: NoteColor) : NoteEditorAction
    data object OpenCategoryDialog : NoteEditorAction
    data object DismissCategoryDialog : NoteEditorAction
    data class CategorySelected(val category: String?) : NoteEditorAction
    data object OpenDeleteConfirm : NoteEditorAction
    data object DismissDeleteConfirm : NoteEditorAction
    data object ConfirmDelete : NoteEditorAction
    data object OpenReportConfirm : NoteEditorAction
    data object DismissReportConfirm : NoteEditorAction
    data object ConfirmReport : NoteEditorAction
    data class SaveAndExit(val fallbackAuthorName: String) : NoteEditorAction
}

sealed interface NoteEditorEffect {
    data class ShowMessage(val message: UiText) : NoteEditorEffect
    data class MoveBodyCursor(val index: Int) : NoteEditorEffect
    data object FocusBody : NoteEditorEffect
    data object NavigateBack : NoteEditorEffect
}
