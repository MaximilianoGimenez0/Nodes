package com.maxigimenez.nodes.feature.nodes.editor

import android.util.Log
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.maxigimenez.nodes.R
import com.maxigimenez.nodes.core.common.UiText
import com.maxigimenez.nodes.core.navigation.NoteEditorRoute
import com.maxigimenez.nodes.domain.model.EntryType
import com.maxigimenez.nodes.domain.model.NodeEntry
import com.maxigimenez.nodes.domain.model.UserProfile
import com.maxigimenez.nodes.domain.repository.AuthRepository
import com.maxigimenez.nodes.domain.repository.NodeRepository
import com.maxigimenez.nodes.domain.repository.UserRepository
import com.maxigimenez.nodes.feature.nodes.chat.components.NoteColor
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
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
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class NoteEditorViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val nodeRepository: NodeRepository,
    private val userRepository: UserRepository,
    private val authRepository: AuthRepository
) : ViewModel() {

    private val route = savedStateHandle.toRoute<NoteEditorRoute>()
    private val nodeId: String = route.nodeId
    private val entryId: String? = route.entryId

    private val _uiState = MutableStateFlow(NoteEditorUiState(isNewNote = entryId == null))
    val uiState: StateFlow<NoteEditorUiState> = _uiState.asStateFlow()

    private val _effects = Channel<NoteEditorEffect>(Channel.BUFFERED)
    val effects: Flow<NoteEditorEffect> = _effects.receiveAsFlow()

    private var initialTitle = ""
    private var initialBody = ""
    private var initialColor = NoteColor.DEFAULT
    private var initialCategory: String? = null
    private var history = NoteEditHistory(NoteTextSnapshot("", ""))
    private var currentUserProfile: UserProfile? = null
    private var hasExited = false

    init {
        if (entryId == null) {
            _uiState.update { it.copy(isInitialized = true) }
            viewModelScope.launch { _effects.send(NoteEditorEffect.FocusBody) }
        } else {
            viewModelScope.launch {
                val entry = nodeRepository.getNodeEntry(nodeId, entryId)
                if (entry != null) {
                    initializeFromEntry(entry)
                } else {
                    _uiState.update { it.copy(isInitialized = true) }
                }
            }
        }

        viewModelScope.launch {
            nodeRepository.observeNodeDetails(nodeId).collect { node ->
                val uid = authRepository.currentUserId
                _uiState.update { it.copy(isCurrentUserAdmin = node?.isAdmin(uid) == true) }
            }
        }

        viewModelScope.launch {
            nodeRepository.observeNodeEntries(nodeId).collect { entries ->
                val categories = entries
                    .mapNotNull { it.category }
                    .filter { it.isNotBlank() }
                    .distinct()
                    .sorted()
                _uiState.update { it.copy(availableCategories = categories) }
            }
        }

        viewModelScope.launch {
            authRepository.observeAuthState()
                .distinctUntilChanged()
                .flatMapLatest { uid ->
                    if (uid != null) userRepository.observeUserProfile(uid) else flowOf(null)
                }
                .collect { profile ->
                    currentUserProfile = profile
                }
        }
    }

    private fun initializeFromEntry(entry: NodeEntry) {
        val loadedTitle = entry.title.orEmpty()
        val loadedBody = entry.value.orEmpty()
        val loadedColor = NoteColor.fromKey(entry.colorKey)
        val loadedCategory = entry.category?.takeIf { it.isNotBlank() }

        initialTitle = loadedTitle
        initialBody = loadedBody
        initialColor = loadedColor
        initialCategory = loadedCategory
        history = NoteEditHistory(NoteTextSnapshot(loadedTitle, loadedBody))

        val currentUid = authRepository.currentUserId
        _uiState.update {
            it.copy(
                existingEntry = entry,
                title = loadedTitle,
                body = loadedBody,
                selectedColor = loadedColor,
                selectedCategory = loadedCategory,
                canUndo = false,
                canRedo = false,
                isFromCurrentUser = entry.userId == currentUid,
                hasChanges = false,
                isInitialized = true
            )
        }
        viewModelScope.launch {
            _effects.send(NoteEditorEffect.MoveBodyCursor(loadedBody.length))
        }
    }

    fun onAction(action: NoteEditorAction) {
        when (action) {
            is NoteEditorAction.TitleChanged -> {
                if (action.value.length > MAX_TITLE_LENGTH) return
                history.record(NoteTextSnapshot(action.value, _uiState.value.body))
                updateEditorState { it.copy(title = action.value) }
            }
            is NoteEditorAction.BodyChanged -> {
                if (action.value.length > MAX_BODY_LENGTH) return
                if (action.value != _uiState.value.body) {
                    history.record(NoteTextSnapshot(_uiState.value.title, action.value))
                }
                updateEditorState { it.copy(body = action.value) }
            }
            is NoteEditorAction.InsertBullet -> {
                val (newText, newCursor) = insertBulletAtPosition(_uiState.value.body, action.cursorPosition)
                if (newText.length > MAX_BODY_LENGTH) return
                history.record(NoteTextSnapshot(_uiState.value.title, newText))
                updateEditorState { it.copy(body = newText) }
                viewModelScope.launch { _effects.send(NoteEditorEffect.MoveBodyCursor(newCursor)) }
            }
            NoteEditorAction.Undo -> {
                history.undo()?.let { restored ->
                    updateEditorState { it.copy(title = restored.title, body = restored.body) }
                    viewModelScope.launch { _effects.send(NoteEditorEffect.MoveBodyCursor(restored.body.length)) }
                }
            }
            NoteEditorAction.Redo -> {
                history.redo()?.let { restored ->
                    updateEditorState { it.copy(title = restored.title, body = restored.body) }
                    viewModelScope.launch { _effects.send(NoteEditorEffect.MoveBodyCursor(restored.body.length)) }
                }
            }
            NoteEditorAction.ToggleColorPalette -> _uiState.update {
                it.copy(showColorPalette = !it.showColorPalette)
            }
            NoteEditorAction.HideColorPalette -> _uiState.update {
                it.copy(showColorPalette = false)
            }
            is NoteEditorAction.ColorSelected -> updateEditorState {
                it.copy(selectedColor = action.color)
            }
            NoteEditorAction.OpenCategoryDialog -> _uiState.update {
                it.copy(showCategoryDialog = true)
            }
            NoteEditorAction.DismissCategoryDialog -> _uiState.update {
                it.copy(showCategoryDialog = false)
            }
            is NoteEditorAction.CategorySelected -> updateEditorState {
                it.copy(
                    selectedCategory = action.category?.trim()?.takeIf { cat -> cat.isNotBlank() },
                    showCategoryDialog = false
                )
            }
            NoteEditorAction.OpenDeleteConfirm -> _uiState.update { it.copy(showDeleteConfirm = true) }
            NoteEditorAction.DismissDeleteConfirm -> _uiState.update { it.copy(showDeleteConfirm = false) }
            NoteEditorAction.ConfirmDelete -> deleteNote()
            NoteEditorAction.OpenReportConfirm -> _uiState.update { it.copy(showReportConfirm = true) }
            NoteEditorAction.DismissReportConfirm -> _uiState.update { it.copy(showReportConfirm = false) }
            NoteEditorAction.ConfirmReport -> reportNote()
            is NoteEditorAction.SaveAndExit -> saveAndExit(action.fallbackAuthorName)
        }
    }

    private fun updateEditorState(transform: (NoteEditorUiState) -> NoteEditorUiState) {
        _uiState.update { current ->
            val updated = transform(current)
            val hasChanges = updated.title.trim() != initialTitle.trim() ||
                updated.body.trimEnd() != initialBody.trimEnd() ||
                updated.selectedColor != initialColor ||
                updated.selectedCategory?.trim().orEmpty() != initialCategory?.trim().orEmpty()
            updated.copy(
                canUndo = history.canUndo,
                canRedo = history.canRedo,
                hasChanges = hasChanges
            )
        }
    }

    private fun saveAndExit(fallbackAuthorName: String) {
        if (hasExited) return
        hasExited = true

        val state = _uiState.value
        val editorName = currentUserProfile?.firstName?.takeIf { it.isNotBlank() } ?: fallbackAuthorName
        val editorPicture = currentUserProfile?.profilePicture.orEmpty()

        viewModelScope.launch {
            if (entryId == null) {
                val cleanTitle = state.title.trim().takeIf { it.isNotBlank() }
                val cleanBody = state.body.trimEnd()
                val uid = authRepository.currentUserId
                if (uid != null && (cleanTitle != null || cleanBody.isNotBlank())) {
                    try {
                        nodeRepository.addNodeEntry(
                            nodeId = nodeId,
                            entry = NodeEntry(
                                title = cleanTitle,
                                value = cleanBody,
                                colorKey = state.selectedColor.key.takeIf { it != NoteColor.DEFAULT.key },
                                category = state.selectedCategory,
                                type = EntryType.MESSAGE,
                                name = editorName,
                                profilePicture = editorPicture,
                                userId = uid
                            )
                        )
                    } catch (e: Exception) {
                        Log.e(TAG, "Error creando nota", e)
                        _effects.send(
                            NoteEditorEffect.ShowMessage(UiText.StringResource(R.string.workspace_entry_add_error))
                        )
                    }
                }
            } else if (state.existingEntry != null && state.hasChanges && state.hasContent) {
                try {
                    nodeRepository.updateTextNote(
                        nodeId = nodeId,
                        entryId = state.existingEntry.id,
                        title = state.title,
                        value = state.body,
                        colorKey = state.selectedColor.key,
                        category = state.selectedCategory,
                        lastEditedBy = editorName
                    )
                } catch (e: Exception) {
                    Log.e(TAG, "Error actualizando nota", e)
                    _effects.send(
                        NoteEditorEffect.ShowMessage(UiText.StringResource(R.string.note_update_error))
                    )
                }
            }
            _effects.send(NoteEditorEffect.NavigateBack)
        }
    }

    private fun deleteNote() {
        val entry = _uiState.value.existingEntry ?: return
        _uiState.update { it.copy(showDeleteConfirm = false) }
        hasExited = true

        viewModelScope.launch {
            try {
                nodeRepository.deleteNodeEntry(nodeId, entry.id)
                _effects.send(
                    NoteEditorEffect.ShowMessage(UiText.StringResource(R.string.workspace_delete_entry_success))
                )
                _effects.send(NoteEditorEffect.NavigateBack)
            } catch (e: Exception) {
                hasExited = false
                Log.e(TAG, "Error eliminando nota", e)
                _effects.send(
                    NoteEditorEffect.ShowMessage(UiText.StringResource(R.string.workspace_delete_entry_error))
                )
            }
        }
    }

    private fun reportNote() {
        val entry = _uiState.value.existingEntry ?: return
        val uid = authRepository.currentUserId ?: return
        _uiState.update { it.copy(showReportConfirm = false) }

        viewModelScope.launch {
            try {
                nodeRepository.reportEntry(nodeId, entry, uid)
                _effects.send(
                    NoteEditorEffect.ShowMessage(UiText.StringResource(R.string.report_success))
                )
            } catch (e: Exception) {
                Log.e(TAG, "Error reportando nota", e)
                _effects.send(
                    NoteEditorEffect.ShowMessage(UiText.StringResource(R.string.report_error))
                )
            }
        }
    }

    companion object {
        private const val TAG = "NoteEditorViewModel"
        const val MAX_TITLE_LENGTH = 120
        const val MAX_BODY_LENGTH = 5000
    }
}
