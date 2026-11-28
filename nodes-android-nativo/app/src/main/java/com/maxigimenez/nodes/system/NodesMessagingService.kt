package com.maxigimenez.nodes.system

import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.maxigimenez.nodes.app.NodesApplication
import com.maxigimenez.nodes.core.platform.NotificationHelper
import com.maxigimenez.nodes.di.IoDispatcher
import com.maxigimenez.nodes.domain.repository.AuthRepository
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class NodesMessagingService : FirebaseMessagingService() {

    @Inject
    lateinit var authRepository: AuthRepository

    @Inject
    @IoDispatcher
    lateinit var ioDispatcher: CoroutineDispatcher

    private val serviceScope by lazy { CoroutineScope(SupervisorJob() + ioDispatcher) }

    override fun onMessageReceived(remoteMessage: RemoteMessage) {
        super.onMessageReceived(remoteMessage)

        val data = remoteMessage.data
        val title = data["title"] ?: return
        val body = data["body"] ?: return
        val workspaceId = data["workspaceId"]

        if (!NodesApplication.isAppInForeground &&
            NotificationHelper.isPushNotificationsEnabled(applicationContext)
        ) {
            NotificationHelper.showMessageNotification(
                context = applicationContext,
                title = title,
                body = body,
                nodeId = workspaceId
            )
        }
    }

    override fun onNewToken(token: String) {
        val uid = authRepository.currentUserId ?: return
        serviceScope.launch {
            authRepository.saveFcmToken(uid, token)
        }
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }
}
