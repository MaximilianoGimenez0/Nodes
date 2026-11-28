package com.maxigimenez.nodes.core.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navigation
import com.maxigimenez.nodes.core.designsystem.theme.NodesAnimations
import com.maxigimenez.nodes.feature.auth.navigation.authGraph
import com.maxigimenez.nodes.feature.auth.session.SessionState
import com.maxigimenez.nodes.feature.home.navigation.homeScreen
import com.maxigimenez.nodes.feature.nodes.navigation.nodesGraph
import com.maxigimenez.nodes.feature.settings.navigation.settingsScreen

@Composable
fun NodesApp(
    sessionState: SessionState,
    pendingDeepLink: AppDeepLink?,
    onDeepLinkConsumed: () -> Unit,
    modifier: Modifier = Modifier,
    appState: NodesAppState = rememberNodesAppState()
) {
    val startDestination: Any = remember {
        when (sessionState) {
            is SessionState.Authenticated -> MainGraph
            SessionState.Unauthenticated -> AuthGraph
            SessionState.Loading -> SplashRoute
        }
    }

    LaunchedEffect(sessionState) {
        when (sessionState) {
            is SessionState.Authenticated -> appState.navigateToMainGraph()
            SessionState.Unauthenticated -> appState.navigateToAuthGraph()
            SessionState.Loading -> Unit
        }
    }

    LaunchedEffect(sessionState, pendingDeepLink) {
        if (sessionState is SessionState.Authenticated && pendingDeepLink != null) {
            when (pendingDeepLink) {
                is AppDeepLink.OpenNode -> appState.navigateToNodeFromDeepLink(pendingDeepLink.nodeId)
            }
            onDeepLinkConsumed()
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(hostState = appState.snackbarHostState) },
        bottomBar = {
            if (appState.shouldShowBottomBar) {
                NodesBottomBar(
                    destinations = TopLevelDestination.entries,
                    isSelected = { destination -> appState.isTopLevelSelected(destination) },
                    onNavigateToDestination = appState::navigateToTopLevelDestination
                )
            }
        }
    ) { innerPadding ->
        NodesNavHost(
            appState = appState,
            startDestination = startDestination,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
        )
    }
}

@Composable
fun NodesNavHost(
    appState: NodesAppState,
    startDestination: Any,
    modifier: Modifier = Modifier
) {
    NavHost(
        navController = appState.navController,
        startDestination = startDestination,
        modifier = modifier,
        enterTransition = { NodesAnimations.topLevelEnter() },
        exitTransition = { NodesAnimations.topLevelExit() },
        popEnterTransition = { NodesAnimations.topLevelEnter() },
        popExitTransition = { NodesAnimations.topLevelExit() }
    ) {
        composable<SplashRoute> {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        }

        authGraph(
            navController = appState.navController,
            onShowSnackbar = appState::showSnackbar
        )

        navigation<MainGraph>(startDestination = HomeRoute) {
            homeScreen(
                onNavigateToNodes = { action -> appState.navigateToNodesRoot(action) }
            )

            nodesGraph(
                navController = appState.navController,
                onNavigateToNodesRoot = { appState.navigateToNodesRoot(NodeQuickAction.NONE) },
                onShowSnackbar = appState::showSnackbar
            )

            settingsScreen(
                onShowSnackbar = appState::showSnackbar
            )
        }
    }
}
