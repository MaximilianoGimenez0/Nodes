package com.maxigimenez.nodes.core.navigation

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.ui.graphics.vector.ImageVector
import com.maxigimenez.nodes.R
import kotlinx.serialization.Serializable

@Serializable
data object SplashRoute

@Serializable
data object AuthGraph

@Serializable
data object LoginRoute

@Serializable
data object SignUpRoute

@Serializable
data object MainGraph

@Serializable
data object HomeRoute

@Serializable
data object NodesGraph

enum class NodeQuickAction {
    NONE,
    CREATE,
    JOIN
}

@Serializable
data class NodesListRoute(
    val initialAction: NodeQuickAction = NodeQuickAction.NONE
)

@Serializable
data class NodeChatRoute(
    val nodeId: String
)

@Serializable
data class NodeInfoRoute(
    val nodeId: String
)

@Serializable
data class NoteEditorRoute(
    val nodeId: String,
    val entryId: String? = null
)

@Serializable
data object SettingsRoute

enum class TopLevelDestination(
    val icon: ImageVector,
    @param:StringRes val labelResId: Int,
    @param:StringRes val contentDescResId: Int,
    val route: Any
) {
    HOME(
        icon = Icons.Default.Home,
        labelResId = R.string.bottom_nav_home,
        contentDescResId = R.string.bottom_nav_home_desc,
        route = HomeRoute
    ),
    NODES(
        icon = Icons.AutoMirrored.Filled.List,
        labelResId = R.string.bottom_nav_workspaces,
        contentDescResId = R.string.bottom_nav_workspaces_desc,
        route = NodesGraph
    ),
    SETTINGS(
        icon = Icons.Default.Settings,
        labelResId = R.string.bottom_nav_profile,
        contentDescResId = R.string.bottom_nav_profile_desc,
        route = SettingsRoute
    )
}

sealed interface AppDeepLink {
    data class OpenNode(val nodeId: String) : AppDeepLink
}
