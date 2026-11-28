package com.maxigimenez.nodes.feature.settings.navigation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.maxigimenez.nodes.core.designsystem.theme.NodesAnimations
import com.maxigimenez.nodes.core.navigation.SettingsRoute
import com.maxigimenez.nodes.feature.settings.SettingsRoute

fun NavGraphBuilder.settingsScreen(
    onShowSnackbar: (String) -> Unit
) {
    composable<SettingsRoute>(
        enterTransition = { NodesAnimations.topLevelEnter() },
        exitTransition = { NodesAnimations.topLevelExit() },
        popEnterTransition = { NodesAnimations.topLevelEnter() },
        popExitTransition = { NodesAnimations.topLevelExit() }
    ) {
        SettingsRoute(onShowSnackbar = onShowSnackbar)
    }
}
