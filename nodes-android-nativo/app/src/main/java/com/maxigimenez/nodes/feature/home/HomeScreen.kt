package com.maxigimenez.nodes.feature.home

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Notes
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.maxigimenez.nodes.R
import com.maxigimenez.nodes.core.designsystem.component.NodesBackground
import com.maxigimenez.nodes.core.designsystem.theme.entranceAnimation
import com.maxigimenez.nodes.core.platform.NotificationPermissionEffect
import com.maxigimenez.nodes.feature.home.components.AppVersionFooter
import com.maxigimenez.nodes.feature.home.components.FeatureCard
import com.maxigimenez.nodes.feature.home.components.QuickActionCard

private data class HomeFeatureHighlight(
    val icon: ImageVector,
    @param:StringRes val titleRes: Int,
    @param:StringRes val descRes: Int
)

private val HomeFeatureHighlights = listOf(
    HomeFeatureHighlight(
        icon = Icons.Filled.RocketLaunch,
        titleRes = R.string.home_feature_collab_title,
        descRes = R.string.home_feature_collab_desc
    ),
    HomeFeatureHighlight(
        icon = Icons.Filled.Checklist,
        titleRes = R.string.home_feature_notes_title,
        descRes = R.string.home_feature_notes_desc
    ),
    HomeFeatureHighlight(
        icon = Icons.Filled.NotificationsActive,
        titleRes = R.string.home_feature_reminders_title,
        descRes = R.string.home_feature_reminders_desc
    ),
    HomeFeatureHighlight(
        icon = Icons.Filled.PhotoCamera,
        titleRes = R.string.home_feature_multimedia_title,
        descRes = R.string.home_feature_multimedia_desc
    )
)

@Composable
fun HomeRoute(
    onCreateNodeClick: () -> Unit,
    onJoinNodeClick: () -> Unit,
    onOpenNodesClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    NotificationPermissionEffect()

    HomeScreen(
        uiState = uiState,
        onCreateNodeClick = onCreateNodeClick,
        onJoinNodeClick = onJoinNodeClick,
        onOpenNodesClick = onOpenNodesClick,
        modifier = modifier
    )
}

@Composable
fun HomeScreen(
    uiState: HomeUiState,
    onCreateNodeClick: () -> Unit,
    onJoinNodeClick: () -> Unit,
    onOpenNodesClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val displayName = uiState.userFirstName ?: stringResource(R.string.home_default_user_name)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                        MaterialTheme.colorScheme.background,
                        MaterialTheme.colorScheme.background,
                        MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.3f)
                    )
                )
            )
    ) {
        NodesBackground(speedMultiplier = 0.7f, nodeCount = 30)

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .entranceAnimation(),
            contentPadding = PaddingValues(bottom = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            item {
                Spacer(modifier = Modifier.height(24.dp))
                Text(
                    text = "NODES",
                    style = MaterialTheme.typography.displaySmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.primary,
                    letterSpacing = 6.sp,
                    modifier = Modifier.padding(vertical = 16.dp)
                )
            }

            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.Start
                ) {
                    Text(
                        text = stringResource(R.string.home_welcome_message, displayName),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = stringResource(R.string.home_subtitle),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 24.dp, vertical = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    QuickActionCard(
                        icon = Icons.Filled.Add,
                        title = stringResource(R.string.home_quick_action_create),
                        onClick = onCreateNodeClick
                    )
                    QuickActionCard(
                        icon = Icons.Filled.GroupAdd,
                        title = stringResource(R.string.home_quick_action_join),
                        onClick = onJoinNodeClick
                    )
                    QuickActionCard(
                        icon = Icons.AutoMirrored.Filled.Notes,
                        title = stringResource(R.string.home_quick_action_private),
                        onClick = onOpenNodesClick
                    )
                }
            }

            item {
                Text(
                    text = stringResource(R.string.home_tips_header),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 16.dp)
                )
            }

            items(HomeFeatureHighlights) { feature ->
                FeatureCard(
                    icon = feature.icon,
                    title = stringResource(feature.titleRes),
                    description = stringResource(feature.descRes),
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp)
                )
            }

            item {
                AppVersionFooter(
                    appVersion = uiState.appVersion,
                    modifier = Modifier.padding(top = 40.dp)
                )
            }
        }
    }
}
