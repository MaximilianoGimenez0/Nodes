package com.maxigimenez.nodes.feature.nodes.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.navigation
import com.maxigimenez.nodes.core.designsystem.theme.NodesAnimations
import com.maxigimenez.nodes.core.navigation.NodeChatRoute
import com.maxigimenez.nodes.core.navigation.NodeInfoRoute
import com.maxigimenez.nodes.core.navigation.NodesGraph
import com.maxigimenez.nodes.core.navigation.NodesListRoute
import com.maxigimenez.nodes.core.navigation.NoteEditorRoute
import com.maxigimenez.nodes.core.navigation.safePopBackStack
import com.maxigimenez.nodes.feature.nodes.chat.NodeChatRoute
import com.maxigimenez.nodes.feature.nodes.editor.NoteEditorRoute
import com.maxigimenez.nodes.feature.nodes.info.NodeInfoRoute
import com.maxigimenez.nodes.feature.nodes.list.NodesListRoute

fun NavGraphBuilder.nodesGraph(
    navController: NavController,
    onNavigateToNodesRoot: () -> Unit,
    onShowSnackbar: (String) -> Unit
) {
    navigation<NodesGraph>(startDestination = NodesListRoute()) {
        composable<NodesListRoute>(
            enterTransition = { NodesAnimations.topLevelEnter() },
            exitTransition = { NodesAnimations.topLevelExit() },
            popEnterTransition = { NodesAnimations.topLevelEnter() },
            popExitTransition = { NodesAnimations.topLevelExit() }
        ) {
            NodesListRoute(
                onNodeClick = { nodeId ->
                    navController.navigate(NodeChatRoute(nodeId = nodeId)) {
                        launchSingleTop = true
                    }
                },
                onShowSnackbar = onShowSnackbar
            )
        }

        composable<NodeChatRoute>(
            enterTransition = { NodesAnimations.hierarchicalEnter() },
            exitTransition = { NodesAnimations.hierarchicalExit() },
            popEnterTransition = { NodesAnimations.hierarchicalPopEnter() },
            popExitTransition = { NodesAnimations.hierarchicalPopExit() }
        ) {
            NodeChatRoute(
                onNavigateBack = {
                    if (!navController.safePopBackStack()) {
                        onNavigateToNodesRoot()
                    }
                },
                onOpenNodeInfo = { nodeId ->
                    navController.navigate(NodeInfoRoute(nodeId = nodeId)) {
                        launchSingleTop = true
                    }
                },
                onOpenNoteEditor = { nodeId, entryId ->
                    navController.navigate(NoteEditorRoute(nodeId = nodeId, entryId = entryId)) {
                        launchSingleTop = true
                    }
                },
                onShowSnackbar = onShowSnackbar
            )
        }

        composable<NodeInfoRoute>(
            enterTransition = { NodesAnimations.hierarchicalEnter() },
            exitTransition = { NodesAnimations.hierarchicalExit() },
            popEnterTransition = { NodesAnimations.hierarchicalPopEnter() },
            popExitTransition = { NodesAnimations.hierarchicalPopExit() }
        ) {
            NodeInfoRoute(
                onNavigateBack = {
                    if (!navController.safePopBackStack()) {
                        onNavigateToNodesRoot()
                    }
                },
                onNavigateToNodesList = {
                    val popped = navController.popBackStack<NodesListRoute>(inclusive = false)
                    if (!popped) {
                        onNavigateToNodesRoot()
                    }
                },
                onShowSnackbar = onShowSnackbar
            )
        }

        composable<NoteEditorRoute>(
            enterTransition = { NodesAnimations.hierarchicalEnter() },
            exitTransition = { NodesAnimations.hierarchicalExit() },
            popEnterTransition = { NodesAnimations.hierarchicalPopEnter() },
            popExitTransition = { NodesAnimations.hierarchicalPopExit() }
        ) {
            NoteEditorRoute(
                onNavigateBack = {
                    if (!navController.safePopBackStack()) {
                        onNavigateToNodesRoot()
                    }
                },
                onShowSnackbar = onShowSnackbar
            )
        }
    }
}
