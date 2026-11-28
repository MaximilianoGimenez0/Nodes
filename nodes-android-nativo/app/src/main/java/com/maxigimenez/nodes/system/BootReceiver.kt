package com.maxigimenez.nodes.system

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.maxigimenez.nodes.core.platform.ReminderAlarmScheduler
import com.maxigimenez.nodes.di.IoDispatcher
import com.maxigimenez.nodes.domain.repository.AuthRepository
import com.maxigimenez.nodes.domain.repository.NodeRepository
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class BootReceiver : BroadcastReceiver() {

    @Inject
    lateinit var authRepository: AuthRepository

    @Inject
    lateinit var nodeRepository: NodeRepository

    @Inject
    lateinit var reminderAlarmScheduler: ReminderAlarmScheduler

    @Inject
    @IoDispatcher
    lateinit var ioDispatcher: CoroutineDispatcher

    override fun onReceive(context: Context, intent: Intent) {
        val isBootEvent = intent.action == Intent.ACTION_BOOT_COMPLETED ||
            intent.action == "android.intent.action.QUICKBOOT_POWERON"
        if (!isBootEvent) return

        val userId = authRepository.currentUserId ?: return
        val pendingResult = goAsync()

        CoroutineScope(SupervisorJob() + ioDispatcher).launch {
            try {
                val reminders = nodeRepository.getReminderEntriesForUser(userId)
                reminders.forEach { (nodeId, entry) ->
                    reminderAlarmScheduler.schedule(entry, nodeId)
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error reprogramando recordatorios tras reinicio", e)
            } finally {
                pendingResult.finish()
            }
        }
    }

    private companion object {
        const val TAG = "BootReceiver"
    }
}
