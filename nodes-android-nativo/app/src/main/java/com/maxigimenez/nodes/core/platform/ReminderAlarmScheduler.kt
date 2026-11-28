package com.maxigimenez.nodes.core.platform

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.util.Log
import com.maxigimenez.nodes.R
import com.maxigimenez.nodes.domain.model.EntryType
import com.maxigimenez.nodes.domain.model.NodeEntry
import com.maxigimenez.nodes.system.ReminderReceiver
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

interface ReminderAlarmScheduler {
    fun schedule(entry: NodeEntry, nodeId: String?): Boolean
    fun cancel(entryId: String)
    fun syncReminders(nodeId: String, entries: List<NodeEntry>)
}

@Singleton
class AndroidReminderAlarmScheduler @Inject constructor(
    @param:ApplicationContext private val context: Context
) : ReminderAlarmScheduler {

    override fun schedule(entry: NodeEntry, nodeId: String?): Boolean {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val entryId = entry.id
        val title = entry.value ?: context.getString(R.string.reminder_default_title)
        val reminderItem = entry.items.firstOrNull() ?: return false
        val timeInMillis = reminderItem.text.toLongOrNull() ?: 0L

        if (!reminderItem.isChecked) {
            cancel(entryId)
            return true
        }

        if (timeInMillis <= System.currentTimeMillis()) return false
        if (!canScheduleExactAlarms(alarmManager)) {
            Log.w(TAG, "Permiso de alarma exacta denegado por el sistema.")
            return false
        }

        val pendingIntent = createPendingIntent(
            entryId = entryId,
            title = title,
            nodeId = nodeId,
            flag = PendingIntent.FLAG_UPDATE_CURRENT
        ) ?: return false

        return try {
            alarmManager.setExactAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                timeInMillis,
                pendingIntent
            )
            true
        } catch (e: SecurityException) {
            Log.e(TAG, "SecurityException al programar alarma exacta", e)
            false
        }
    }

    override fun cancel(entryId: String) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pendingIntent = createPendingIntent(
            entryId = entryId,
            title = "",
            nodeId = null,
            flag = PendingIntent.FLAG_NO_CREATE
        )
        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent)
            pendingIntent.cancel()
        }
    }

    override fun syncReminders(nodeId: String, entries: List<NodeEntry>) {
        entries.filter { it.type == EntryType.REMINDER }.forEach { entry ->
            val isChecked = entry.items.firstOrNull()?.isChecked == true
            if (isChecked) {
                schedule(entry, nodeId)
            } else {
                cancel(entry.id)
            }
        }
    }

    private fun canScheduleExactAlarms(alarmManager: AlarmManager): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }

    private fun createPendingIntent(
        entryId: String,
        title: String,
        nodeId: String?,
        flag: Int
    ): PendingIntent? {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            putExtra(EXTRA_REMINDER_TITLE, title)
            putExtra(EXTRA_ENTRY_ID, entryId)
            putExtra(EXTRA_WORKSPACE_ID, nodeId)
            data = Uri.parse("reminder://$entryId")
        }
        return PendingIntent.getBroadcast(
            context,
            entryId.hashCode(),
            intent,
            flag or PendingIntent.FLAG_IMMUTABLE
        )
    }

    companion object {
        private const val TAG = "ReminderAlarmScheduler"
        const val EXTRA_REMINDER_TITLE = "REMINDER_TITLE"
        const val EXTRA_ENTRY_ID = "ENTRY_ID"
        const val EXTRA_WORKSPACE_ID = "WORKSPACE_ID"
    }
}
