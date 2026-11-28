package com.maxigimenez.nodes.feature.home.navigation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.maxigimenez.nodes.core.designsystem.theme.NodesAnimations
import com.maxigimenez.nodes.core.navigation.HomeRoute
import com.maxigimenez.nodes.core.navigation.NodeQuickAction
import com.maxigimenez.nodes.feature.home.HomeRoute

fun NavGraphBuilder.homeScreen(
    onNavigateToNodes: (NodeQuickAction) -> Unit
) {
    composable<HomeRoute>(
        enterTransition = { NodesAnimations.topLevelEnter() },
        exitTransition = { NodesAnimations.topLevelExit() },
        popEnterTransition = { NodesAnimations.topLevelEnter() },
        popExitTransition = { NodesAnimations.topLevelExit() }
    ) {
        HomeRoute(
            onCreateNodeClick = { onNavigateToNodes(NodeQuickAction.CREATE) },
            onJoinNodeClick = { onNavigateToNodes(NodeQuickAction.JOIN) },
            onOpenNodesClick = { onNavigateToNodes(NodeQuickAction.NONE) }
        )
    }
}
