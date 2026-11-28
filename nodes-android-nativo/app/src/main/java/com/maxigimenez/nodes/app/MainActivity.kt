package com.maxigimenez.nodes.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.maxigimenez.nodes.core.designsystem.theme.NodesTheme
import com.maxigimenez.nodes.core.navigation.AppDeepLink
import com.maxigimenez.nodes.core.navigation.NodesApp
import com.maxigimenez.nodes.core.platform.LocaleHelper
import com.maxigimenez.nodes.core.platform.NotificationHelper
import com.maxigimenez.nodes.domain.model.AppTheme
import com.maxigimenez.nodes.feature.auth.session.SessionViewModel
import com.maxigimenez.nodes.feature.settings.SettingsViewModel
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.MutableStateFlow

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {

    private val sessionViewModel: SessionViewModel by viewModels()
    private val settingsViewModel: SettingsViewModel by viewModels()
    private val pendingDeepLink = MutableStateFlow<AppDeepLink?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        parseDeepLink(intent)

        setContent {
            val sessionState by sessionViewModel.sessionState.collectAsStateWithLifecycle()
            val settings by settingsViewModel.appSettings.collectAsStateWithLifecycle()
            val currentDeepLink by pendingDeepLink.collectAsStateWithLifecycle()

            LaunchedEffect(settingsViewModel) {
                settingsViewModel.persistedLanguage.collect { language ->
                    LocaleHelper.applyLanguage(language)
                }
            }

            val systemIsDark = isSystemInDarkTheme()
            val darkTheme = when (settings.theme) {
                AppTheme.LIGHT -> false
                AppTheme.DARK -> true
                AppTheme.SYSTEM -> systemIsDark
            }

            val baseDensity = LocalDensity.current
            val scaledDensity = remember(settings.fontSize, baseDensity) {
                Density(density = baseDensity.density, fontScale = settings.fontSize.scale)
            }

            NodesTheme(darkTheme = darkTheme, dynamicColor = false) {
                CompositionLocalProvider(LocalDensity provides scaledDensity) {
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = MaterialTheme.colorScheme.background
                    ) {
                        NodesApp(
                            sessionState = sessionState,
                            pendingDeepLink = currentDeepLink,
                            onDeepLinkConsumed = { pendingDeepLink.value = null }
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        parseDeepLink(intent)
    }

    private fun parseDeepLink(intent: Intent?) {
        val nodeId = intent?.getStringExtra(NotificationHelper.EXTRA_NODE_ID)
        if (!nodeId.isNullOrBlank()) {
            pendingDeepLink.value = AppDeepLink.OpenNode(nodeId)
        }
    }
}
