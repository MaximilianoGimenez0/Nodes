package com.maxigimenez.nodes.feature.auth.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.navigation
import com.maxigimenez.nodes.core.designsystem.theme.NodesAnimations
import com.maxigimenez.nodes.core.navigation.AuthGraph
import com.maxigimenez.nodes.core.navigation.LoginRoute
import com.maxigimenez.nodes.core.navigation.SignUpRoute
import com.maxigimenez.nodes.core.navigation.safePopBackStack
import com.maxigimenez.nodes.feature.auth.login.LoginRoute
import com.maxigimenez.nodes.feature.auth.signup.SignUpRoute

fun NavGraphBuilder.authGraph(
    navController: NavController,
    onShowSnackbar: (String) -> Unit
) {
    navigation<AuthGraph>(startDestination = LoginRoute) {
        composable<LoginRoute>(
            enterTransition = { NodesAnimations.topLevelEnter() },
            exitTransition = { NodesAnimations.hierarchicalExit() },
            popEnterTransition = { NodesAnimations.hierarchicalPopEnter() },
            popExitTransition = { NodesAnimations.topLevelExit() }
        ) {
            LoginRoute(
                onNavigateToSignUp = {
                    navController.navigate(SignUpRoute) {
                        launchSingleTop = true
                    }
                },
                onShowSnackbar = onShowSnackbar
            )
        }

        composable<SignUpRoute>(
            enterTransition = { NodesAnimations.hierarchicalEnter() },
            exitTransition = { NodesAnimations.hierarchicalExit() },
            popEnterTransition = { NodesAnimations.hierarchicalPopEnter() },
            popExitTransition = { NodesAnimations.hierarchicalPopExit() }
        ) {
            SignUpRoute(
                onNavigateToLogin = {
                    if (!navController.safePopBackStack()) {
                        navController.navigate(LoginRoute) {
                            launchSingleTop = true
                        }
                    }
                },
                onShowSnackbar = onShowSnackbar
            )
        }
    }
}
