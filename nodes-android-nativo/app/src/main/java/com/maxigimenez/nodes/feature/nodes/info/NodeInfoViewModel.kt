package com.maxigimenez.nodes.feature.nodes.info

import android.util.Log
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.maxigimenez.nodes.R
import com.maxigimenez.nodes.core.common.UiText
import com.maxigimenez.nodes.core.navigation.NodeInfoRoute
import com.maxigimenez.nodes.core.platform.ImageCompressor
import com.maxigimenez.nodes.domain.repository.AuthRepository
import com.maxigimenez.nodes.domain.repository.NodeRepository
import com.maxigimenez.nodes.domain.repository.UserRepository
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
class NodeInfoViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val nodeRepository: NodeRepository,
    private val userRepository: UserRepository,
    private val authRepository: AuthRepository,
    private val imageCompressor: ImageCompressor
) : ViewModel() {

    private val nodeId: String = savedStateHandle.toRoute<NodeInfoRoute>().nodeId

    private val _uiState = MutableStateFlow(NodeInfoUiState())
    val uiState: StateFlow<NodeInfoUiState> = _uiState.asStateFlow()

    private val _effects = Channel<NodeInfoEffect>(Channel.BUFFERED)
    val effects: Flow<NodeInfoEffect> = _effects.receiveAsFlow()

    private var lastLoadedMemberIds: List<String> = emptyList()

    init {
        viewModelScope.launch {
            nodeRepository.observeNodeDetails(nodeId).collect { node ->
                _uiState.update { it.copy(node = node) }
                if (node != null && node.members != lastLoadedMemberIds) {
                    lastLoadedMemberIds = node.members
                    val profiles = nodeRepository.getNodeMembers(node.members)
                    _uiState.update { it.copy(members = profiles) }
                } else if (node == null) {
                    lastLoadedMemberIds = emptyList()
                    _uiState.update { it.copy(members = emptyList()) }
                }
            }
        }

        viewModelScope.launch {
            authRepository.observeAuthState()
                .distinctUntilChanged()
                .flatMapLatest { uid ->
                    if (uid != null) userRepository.observeUserProfile(uid) else flowOf(null)
                }
                .collect { profile ->
                    _uiState.update { it.copy(currentUserProfile = profile) }
                }
        }
    }

    fun onAction(action: NodeInfoAction) {
        when (action) {
            NodeInfoAction.OpenImagePicker -> _uiState.update { it.copy(showImagePickerDialog = true) }
            NodeInfoAction.DismissImagePicker -> _uiState.update { it.copy(showImagePickerDialog = false) }
            is NodeInfoAction.UploadNodePicture -> uploadNodePicture(action.uriString)
            NodeInfoAction.OpenRenameDialog -> _uiState.update { it.copy(showRenameDialog = true) }
            NodeInfoAction.DismissRenameDialog -> _uiState.update { it.copy(showRenameDialog = false) }
            is NodeInfoAction.ConfirmRename -> renameNode(action.newName)
            NodeInfoAction.OpenLeaveDialog -> _uiState.update { it.copy(showLeaveDialog = true) }
            NodeInfoAction.DismissLeaveDialog -> _uiState.update { it.copy(showLeaveDialog = false) }
            NodeInfoAction.ConfirmLeaveNode -> leaveNode()
            is NodeInfoAction.MemberLongPressed -> {
                if (action.member.id != _uiState.value.currentUserId) {
                    _uiState.update {
                        it.copy(
                            selectedMember = action.member,
                            memberDialogMode = MemberDialogMode.OPTIONS
                        )
                    }
                }
            }
            NodeInfoAction.OpenBlockConfirm -> _uiState.update {
                it.copy(memberDialogMode = MemberDialogMode.CONFIRM_BLOCK)
            }
            NodeInfoAction.OpenUnblockConfirm -> _uiState.update {
                it.copy(memberDialogMode = MemberDialogMode.CONFIRM_UNBLOCK)
            }
            NodeInfoAction.ConfirmBlockMember -> blockSelectedMember()
            NodeInfoAction.ConfirmUnblockMember -> unblockSelectedMember()
            NodeInfoAction.ToggleSelectedMemberAdminRole -> toggleSelectedMemberAdmin()
            NodeInfoAction.DismissMemberDialog -> _uiState.update {
                it.copy(selectedMember = null, memberDialogMode = MemberDialogMode.NONE)
            }
        }
    }

    private fun renameNode(newName: String) {
        val cleanName = newName.trim()
        if (cleanName.isBlank()) return
        _uiState.update { it.copy(showRenameDialog = false) }
        viewModelScope.launch {
            try {
                nodeRepository.updateNodeName(nodeId, cleanName)
                _effects.send(
                    NodeInfoEffect.ShowMessage(UiText.StringResource(R.string.workspace_name_update_success))
                )
            } catch (e: Exception) {
                Log.e(TAG, "Error actualizando nombre del nodo", e)
                _effects.send(
                    NodeInfoEffect.ShowMessage(
                        UiText.StringResource(R.string.workspace_generic_save_error, e.message ?: "Error")
                    )
                )
            }
        }
    }

    private fun uploadNodePicture(uriString: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isUploadingImage = true, showImagePickerDialog = false) }
            var resultMsg: UiText? = null
            try {
                withTimeout(30.seconds) {
                    val compressed = imageCompressor.compressUri(uriString)
                    if (compressed == null) {
                        resultMsg = UiText.StringResource(R.string.workspace_detail_image_process_error)
                        return@withTimeout
                    }
                    nodeRepository.uploadNodePicture(nodeId, compressed)
                    resultMsg = UiText.StringResource(R.string.workspace_picture_update_success)
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Timeout al subir imagen del nodo", e)
                resultMsg = UiText.StringResource(R.string.chat_image_upload_timeout)
            } catch (e: Exception) {
                Log.e(TAG, "Error al subir imagen del nodo", e)
                resultMsg = UiText.StringResource(R.string.workspace_detail_image_process_error)
            } finally {
                _uiState.update { it.copy(isUploadingImage = false) }
                resultMsg?.let { _effects.send(NodeInfoEffect.ShowMessage(it)) }
            }
        }
    }

    private fun toggleSelectedMemberAdmin() {
        val target = _uiState.value.selectedMember ?: return
        val node = _uiState.value.node ?: return
        val isTargetAdmin = node.isAdmin(target.id)
        _uiState.update { it.copy(selectedMember = null, memberDialogMode = MemberDialogMode.NONE) }

        viewModelScope.launch {
            try {
                nodeRepository.toggleAdminRole(nodeId, target.id, makeAdmin = !isTargetAdmin)
            } catch (e: Exception) {
                Log.e(TAG, "Error actualizando rol de admin", e)
                _effects.send(
                    NodeInfoEffect.ShowMessage(UiText.StringResource(R.string.error_update_permissions))
                )
            }
        }
    }

    private fun blockSelectedMember() {
        val currentUid = authRepository.currentUserId ?: return
        val target = _uiState.value.selectedMember ?: return
        _uiState.update { it.copy(selectedMember = null, memberDialogMode = MemberDialogMode.NONE) }

        viewModelScope.launch {
            try {
                userRepository.blockUser(currentUid, target.id)
                _effects.send(
                    NodeInfoEffect.ShowMessage(UiText.StringResource(R.string.block_user_success))
                )
            } catch (e: Exception) {
                Log.e(TAG, "Error bloqueando usuario", e)
                _effects.send(
                    NodeInfoEffect.ShowMessage(UiText.StringResource(R.string.block_user_error))
                )
            }
        }
    }

    private fun unblockSelectedMember() {
        val currentUid = authRepository.currentUserId ?: return
        val target = _uiState.value.selectedMember ?: return
        _uiState.update { it.copy(selectedMember = null, memberDialogMode = MemberDialogMode.NONE) }

        viewModelScope.launch {
            try {
                userRepository.unblockUser(currentUid, target.id)
                _effects.send(
                    NodeInfoEffect.ShowMessage(UiText.StringResource(R.string.unblock_user_success))
                )
            } catch (e: Exception) {
                Log.e(TAG, "Error desbloqueando usuario", e)
                _effects.send(
                    NodeInfoEffect.ShowMessage(UiText.StringResource(R.string.unblock_user_error))
                )
            }
        }
    }

    private fun leaveNode() {
        val userId = authRepository.currentUserId ?: return
        val node = _uiState.value.node ?: return
        _uiState.update { it.copy(showLeaveDialog = false) }

        viewModelScope.launch {
            try {
                nodeRepository.leaveNode(node, userId)
                _effects.send(
                    NodeInfoEffect.ShowMessage(UiText.StringResource(R.string.leave_node_success))
                )
                _effects.send(NodeInfoEffect.NavigateToNodesList)
            } catch (e: Exception) {
                Log.e(TAG, "Error saliendo del nodo", e)
                _effects.send(
                    NodeInfoEffect.ShowMessage(UiText.StringResource(R.string.leave_node_error))
                )
            }
        }
    }

    private companion object {
        const val TAG = "NodeInfoViewModel"
    }
}
