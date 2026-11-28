package com.maxigimenez.nodes.core.navigation

import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

@Stable
class NodesAppState(
    val navController: NavHostController,
    val snackbarHostState: SnackbarHostState,
    private val coroutineScope: CoroutineScope
) {
    val currentDestination: NavDestination?
        @Composable get() = navController.currentBackStackEntryAsState().value?.destination

    val shouldShowBottomBar: Boolean
        @Composable get() = currentDestination?.let { dest ->
            dest.hasRoute<HomeRoute>() ||
                dest.hasRoute<NodesListRoute>() ||
                dest.hasRoute<SettingsRoute>()
        } == true

    @Composable
    fun isTopLevelSelected(destination: TopLevelDestination): Boolean {
        val dest = currentDestination ?: return false
        return when (destination) {
            TopLevelDestination.HOME -> dest.hierarchy.any { it.hasRoute<HomeRoute>() }
            TopLevelDestination.NODES -> dest.hierarchy.any { it.hasRoute<NodesGraph>() }
            TopLevelDestination.SETTINGS -> dest.hierarchy.any { it.hasRoute<SettingsRoute>() }
        }
    }

    fun navigateToTopLevelDestination(destination: TopLevelDestination) {
        val current = navController.currentDestination
        val alreadySelected = when (destination) {
            TopLevelDestination.HOME -> current?.hierarchy?.any { it.hasRoute<HomeRoute>() } == true
            TopLevelDestination.NODES -> current?.hierarchy?.any { it.hasRoute<NodesGraph>() } == true
            TopLevelDestination.SETTINGS -> current?.hierarchy?.any { it.hasRoute<SettingsRoute>() } == true
        }

        if (alreadySelected) {
            if (destination == TopLevelDestination.NODES && current?.hasRoute<NodesListRoute>() != true) {
                val popped = navController.popBackStack<NodesListRoute>(inclusive = false)
                if (!popped) {
                    navigateToNodesRoot(NodeQuickAction.NONE)
                }
            }
            return
        }

        navController.navigate(destination.route) {
            popUpTo<HomeRoute> {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun navigateToNodesRoot(action: NodeQuickAction = NodeQuickAction.NONE) {
        navController.navigate(NodesListRoute(initialAction = action)) {
            popUpTo<HomeRoute> {
                saveState = true
            }
            launchSingleTop = true
            restoreState = false
        }
    }

    fun navigateToNodeFromDeepLink(nodeId: String) {
        navController.navigate(NodesListRoute()) {
            popUpTo<HomeRoute> {
                saveState = true
            }
            launchSingleTop = true
            restoreState = false
        }
        navController.navigate(NodeChatRoute(nodeId = nodeId)) {
            launchSingleTop = true
        }
    }

    fun navigateToMainGraph() {
        val inMainGraph = navController.currentDestination?.hierarchy?.any {
            it.hasRoute<MainGraph>()
        } == true
        if (!inMainGraph) {
            navController.navigate(MainGraph) {
                popUpTo(0) { inclusive = true }
                launchSingleTop = true
            }
        }
    }

    fun navigateToAuthGraph() {
        val inAuthGraph = navController.currentDestination?.hierarchy?.any {
            it.hasRoute<AuthGraph>()
        } == true
        if (!inAuthGraph) {
            navController.navigate(AuthGraph) {
                popUpTo(0) { inclusive = true }
                launchSingleTop = true
            }
        }
    }

    fun showSnackbar(
        message: String,
        duration: SnackbarDuration = SnackbarDuration.Short
    ) {
        coroutineScope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(
                message = message,
                duration = duration
            )
        }
    }
}

@Composable
fun rememberNodesAppState(
    navController: NavHostController = rememberNavController(),
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    coroutineScope: CoroutineScope = rememberCoroutineScope()
): NodesAppState = remember(navController, snackbarHostState, coroutineScope) {
    NodesAppState(
        navController = navController,
        snackbarHostState = snackbarHostState,
        coroutineScope = coroutineScope
    )
}
