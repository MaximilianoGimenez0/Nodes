package com.maxigimenez.nodes.feature.nodes.list

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.maxigimenez.nodes.R
import com.maxigimenez.nodes.core.designsystem.component.ExpandableFabMenu
import com.maxigimenez.nodes.core.designsystem.component.FabMenuItem
import com.maxigimenez.nodes.core.designsystem.component.NodesBackground
import com.maxigimenez.nodes.feature.nodes.list.components.CreateNodeDialog
import com.maxigimenez.nodes.feature.nodes.list.components.EmptyNodesState
import com.maxigimenez.nodes.feature.nodes.list.components.JoinNodeDialog
import com.maxigimenez.nodes.feature.nodes.list.components.NodesListContent

@Composable
fun NodesListRoute(
    onNodeClick: (nodeId: String) -> Unit,
    onShowSnackbar: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: NodesListViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is NodesListEffect.ShowMessage -> onShowSnackbar(effect.message.asString(context))
            }
        }
    }

    NodesListScreen(
        uiState = uiState,
        onAction = viewModel::onAction,
        onNodeClick = onNodeClick,
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NodesListScreen(
    uiState: NodesListUiState,
    onAction: (NodesListAction) -> Unit,
    onNodeClick: (nodeId: String) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.fillMaxSize()) {
        NodesBackground(speedMultiplier = 0.5f, nodeCount = 20)

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Color.Transparent,
            topBar = {
                CenterAlignedTopAppBar(
                    title = {
                        Text(
                            text = "NODES",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 4.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background.copy(alpha = 0.9f)
                    )
                )
            },
            floatingActionButton = {
                ExpandableFabMenu(
                    expanded = uiState.isFabExpanded,
                    onToggle = { onAction(NodesListAction.ToggleFabMenu) },
                    items = listOf(
                        FabMenuItem(
                            icon = Icons.Default.GroupAdd,
                            label = stringResource(R.string.workspaces_fab_join_text),
                            contentDescription = stringResource(R.string.workspaces_fab_join_description),
                            onClick = { onAction(NodesListAction.OpenJoinDialog) }
                        ),
                        FabMenuItem(
                            icon = Icons.Default.AddCircle,
                            label = stringResource(R.string.workspaces_fab_create_text),
                            contentDescription = stringResource(R.string.workspaces_fab_create_description),
                            onClick = { onAction(NodesListAction.OpenCreateDialog) }
                        )
                    )
                )
            }
        ) { paddingValues ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            ) {
                when {
                    uiState.isLoading -> {
                        CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                    }
                    uiState.workspaces.isEmpty() -> {
                        EmptyNodesState(modifier = Modifier.align(Alignment.Center))
                    }
                    else -> {
                        NodesListContent(
                            nodes = uiState.workspaces,
                            onNodeClick = onNodeClick,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }
        }
    }

    when (uiState.activeDialog) {
        NodeListDialog.CREATE_NODE -> {
            CreateNodeDialog(
                nodeName = uiState.nodeNameInput,
                onNameChange = { onAction(NodesListAction.NodeNameChanged(it)) },
                onConfirm = { onAction(NodesListAction.ConfirmCreateNode) },
                onDismiss = { onAction(NodesListAction.DismissDialog) }
            )
        }
        NodeListDialog.JOIN_NODE -> {
            JoinNodeDialog(
                nodeCode = uiState.inviteCodeInput,
                onCodeChange = { onAction(NodesListAction.InviteCodeChanged(it)) },
                onConfirm = { onAction(NodesListAction.ConfirmJoinNode) },
                onDismiss = { onAction(NodesListAction.DismissDialog) }
            )
        }
        NodeListDialog.NONE -> Unit
    }
}
