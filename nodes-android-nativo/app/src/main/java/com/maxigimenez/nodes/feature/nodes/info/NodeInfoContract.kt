package com.maxigimenez.nodes.feature.nodes.info

import com.maxigimenez.nodes.core.common.UiText
import com.maxigimenez.nodes.domain.model.Node
import com.maxigimenez.nodes.domain.model.UserProfile

enum class MemberDialogMode {
    NONE,
    OPTIONS,
    CONFIRM_BLOCK,
    CONFIRM_UNBLOCK
}

data class NodeInfoUiState(
    val node: Node? = null,
    val members: List<UserProfile> = emptyList(),
    val currentUserProfile: UserProfile? = null,
    val isUploadingImage: Boolean = false,
    val showImagePickerDialog: Boolean = false,
    val showRenameDialog: Boolean = false,
    val showLeaveDialog: Boolean = false,
    val selectedMember: UserProfile? = null,
    val memberDialogMode: MemberDialogMode = MemberDialogMode.NONE
) {
    val currentUserId: String?
        get() = currentUserProfile?.id

    val isCurrentUserAdmin: Boolean
        get() = node?.isAdmin(currentUserId) == true
}

sealed interface NodeInfoAction {
    data object OpenImagePicker : NodeInfoAction
    data object DismissImagePicker : NodeInfoAction
    data class UploadNodePicture(val uriString: String) : NodeInfoAction
    data object OpenRenameDialog : NodeInfoAction
    data object DismissRenameDialog : NodeInfoAction
    data class ConfirmRename(val newName: String) : NodeInfoAction
    data object OpenLeaveDialog : NodeInfoAction
    data object DismissLeaveDialog : NodeInfoAction
    data object ConfirmLeaveNode : NodeInfoAction
    data class MemberLongPressed(val member: UserProfile) : NodeInfoAction
    data object OpenBlockConfirm : NodeInfoAction
    data object OpenUnblockConfirm : NodeInfoAction
    data object ConfirmBlockMember : NodeInfoAction
    data object ConfirmUnblockMember : NodeInfoAction
    data object ToggleSelectedMemberAdminRole : NodeInfoAction
    data object DismissMemberDialog : NodeInfoAction
}

sealed interface NodeInfoEffect {
    data class ShowMessage(val message: UiText) : NodeInfoEffect
    data object NavigateToNodesList : NodeInfoEffect
}
