package com.maxigimenez.nodes.feature.nodes.list

import com.maxigimenez.nodes.core.common.UiText
import com.maxigimenez.nodes.domain.model.Node

enum class NodeListDialog {
    NONE,
    CREATE_NODE,
    JOIN_NODE
}

data class NodesListUiState(
    val workspaces: List<Node> = emptyList(),
    val isLoading: Boolean = true,
    val activeDialog: NodeListDialog = NodeListDialog.NONE,
    val nodeNameInput: String = "",
    val inviteCodeInput: String = "",
    val isFabExpanded: Boolean = false
)

sealed interface NodesListAction {
    data object ToggleFabMenu : NodesListAction
    data object OpenCreateDialog : NodesListAction
    data object OpenJoinDialog : NodesListAction
    data object DismissDialog : NodesListAction
    data class NodeNameChanged(val value: String) : NodesListAction
    data class InviteCodeChanged(val value: String) : NodesListAction
    data object ConfirmCreateNode : NodesListAction
    data object ConfirmJoinNode : NodesListAction
}

sealed interface NodesListEffect {
    data class ShowMessage(val message: UiText) : NodesListEffect
}
