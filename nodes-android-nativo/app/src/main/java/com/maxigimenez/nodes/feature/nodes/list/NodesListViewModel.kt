package com.maxigimenez.nodes.feature.nodes.list

import android.util.Log
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.maxigimenez.nodes.R
import com.maxigimenez.nodes.core.common.UiText
import com.maxigimenez.nodes.core.navigation.NodeQuickAction
import com.maxigimenez.nodes.core.navigation.NodesListRoute
import com.maxigimenez.nodes.domain.repository.AuthRepository
import com.maxigimenez.nodes.domain.repository.NodeRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class NodesListViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val nodeRepository: NodeRepository,
    private val authRepository: AuthRepository
) : ViewModel() {

    private val initialDialog: NodeListDialog = runCatching {
        when (savedStateHandle.toRoute<NodesListRoute>().initialAction) {
            NodeQuickAction.CREATE -> NodeListDialog.CREATE_NODE
            NodeQuickAction.JOIN -> NodeListDialog.JOIN_NODE
            NodeQuickAction.NONE -> NodeListDialog.NONE
        }
    }.getOrDefault(NodeListDialog.NONE)

    private val _uiState = MutableStateFlow(
        NodesListUiState(activeDialog = initialDialog)
    )
    val uiState: StateFlow<NodesListUiState> = _uiState.asStateFlow()

    private val _effects = Channel<NodesListEffect>(Channel.BUFFERED)
    val effects: Flow<NodesListEffect> = _effects.receiveAsFlow()

    init {
        viewModelScope.launch {
            authRepository.observeAuthState()
                .distinctUntilChanged()
                .flatMapLatest { userId ->
                    if (userId == null) {
                        _uiState.update { it.copy(workspaces = emptyList(), isLoading = false) }
                        flowOf(emptyList())
                    } else {
                        _uiState.update { it.copy(isLoading = true) }
                        nodeRepository.observeNodesForUser(userId)
                            .catch { e ->
                                Log.e(TAG, "Error observando nodos", e)
                                _uiState.update { it.copy(isLoading = false) }
                                _effects.send(
                                    NodesListEffect.ShowMessage(
                                        UiText.StringResource(R.string.workspace_load_data_error)
                                    )
                                )
                            }
                    }
                }
                .collect { nodes ->
                    _uiState.update { it.copy(workspaces = nodes, isLoading = false) }
                }
        }
    }

    fun onAction(action: NodesListAction) {
        when (action) {
            NodesListAction.ToggleFabMenu -> _uiState.update {
                it.copy(isFabExpanded = !it.isFabExpanded)
            }
            NodesListAction.OpenCreateDialog -> _uiState.update {
                it.copy(
                    isFabExpanded = false,
                    activeDialog = NodeListDialog.CREATE_NODE,
                    nodeNameInput = ""
                )
            }
            NodesListAction.OpenJoinDialog -> _uiState.update {
                it.copy(
                    isFabExpanded = false,
                    activeDialog = NodeListDialog.JOIN_NODE,
                    inviteCodeInput = ""
                )
            }
            NodesListAction.DismissDialog -> _uiState.update {
                it.copy(
                    activeDialog = NodeListDialog.NONE,
                    nodeNameInput = "",
                    inviteCodeInput = ""
                )
            }
            is NodesListAction.NodeNameChanged -> _uiState.update {
                it.copy(nodeNameInput = action.value)
            }
            is NodesListAction.InviteCodeChanged -> _uiState.update {
                it.copy(inviteCodeInput = action.value.uppercase())
            }
            NodesListAction.ConfirmCreateNode -> createNode()
            NodesListAction.ConfirmJoinNode -> joinNode()
        }
    }

    private fun createNode() {
        val name = _uiState.value.nodeNameInput.trim()
        val userId = authRepository.currentUserId ?: return
        if (name.isBlank()) return

        _uiState.update { it.copy(activeDialog = NodeListDialog.NONE, nodeNameInput = "") }
        viewModelScope.launch {
            try {
                val created = nodeRepository.createNode(name, userId)
                _effects.send(
                    NodesListEffect.ShowMessage(
                        UiText.StringResource(R.string.workspace_create_success, created.name)
                    )
                )
            } catch (e: Exception) {
                Log.e(TAG, "Error creando nodo", e)
                _effects.send(
                    NodesListEffect.ShowMessage(UiText.StringResource(R.string.workspace_create_error))
                )
            }
        }
    }

    private fun joinNode() {
        val code = _uiState.value.inviteCodeInput.trim().uppercase()
        val userId = authRepository.currentUserId ?: return
        if (code.isBlank()) return

        _uiState.update { it.copy(activeDialog = NodeListDialog.NONE, inviteCodeInput = "") }
        viewModelScope.launch {
            try {
                nodeRepository.joinNode(code, userId)
                _effects.send(
                    NodesListEffect.ShowMessage(UiText.StringResource(R.string.workspace_join_success))
                )
            } catch (e: Exception) {
                Log.e(TAG, "Error al unirse al nodo", e)
                _effects.send(
                    NodesListEffect.ShowMessage(UiText.StringResource(R.string.workspace_join_error))
                )
            }
        }
    }

    private companion object {
        const val TAG = "NodesListViewModel"
    }
}
