package com.maxigimenez.nodes.system

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.maxigimenez.nodes.R
import com.maxigimenez.nodes.core.platform.AndroidReminderAlarmScheduler
import com.maxigimenez.nodes.core.platform.NotificationHelper
import com.maxigimenez.nodes.di.IoDispatcher
import com.maxigimenez.nodes.domain.repository.NodeRepository
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class ReminderReceiver : BroadcastReceiver() {

    @Inject
    lateinit var nodeRepository: NodeRepository

    @Inject
    @IoDispatcher
    lateinit var ioDispatcher: CoroutineDispatcher

    override fun onReceive(context: Context, intent: Intent) {
        if (!NotificationHelper.isRemindersNotificationsEnabled(context)) return

        val title = intent.getStringExtra(AndroidReminderAlarmScheduler.EXTRA_REMINDER_TITLE)
            ?: context.getString(R.string.reminder_default_title)
        val nodeId = intent.getStringExtra(AndroidReminderAlarmScheduler.EXTRA_WORKSPACE_ID)
        val entryId = intent.getStringExtra(AndroidReminderAlarmScheduler.EXTRA_ENTRY_ID).orEmpty()

        NotificationHelper.showReminderNotification(
            context = context,
            title = title,
            nodeId = nodeId,
            entryId = entryId
        )

        if (!nodeId.isNullOrBlank() && entryId.isNotBlank()) {
            val pendingResult = goAsync()
            CoroutineScope(SupervisorJob() + ioDispatcher).launch {
                try {
                    nodeRepository.deactivateReminder(nodeId, entryId)
                } catch (e: Exception) {
                    Log.e(TAG, "Error desactivando estado de recordatorio", e)
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }

    private companion object {
        const val TAG = "ReminderReceiver"
    }
}
