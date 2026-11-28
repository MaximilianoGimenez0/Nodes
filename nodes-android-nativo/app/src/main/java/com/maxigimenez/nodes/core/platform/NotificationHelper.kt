package com.maxigimenez.nodes.core.platform

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.maxigimenez.nodes.R
import com.maxigimenez.nodes.app.MainActivity

object NotificationHelper {
    const val MESSAGES_CHANNEL_ID = "nodes_messages"
    const val REMINDERS_CHANNEL_ID = "nodes_reminders"
    const val EXTRA_NODE_ID = "EXTRA_WORKSPACE_ID"

    fun createNotificationChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val notificationManager =
                context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            val messagesChannel = NotificationChannel(
                MESSAGES_CHANNEL_ID,
                "Mensajes de Nodos",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Notificaciones de nuevos mensajes y actualizaciones en tus Nodos"
                enableLights(true)
                enableVibration(true)
                setShowBadge(true)
            }

            val remindersChannel = NotificationChannel(
                REMINDERS_CHANNEL_ID,
                "Recordatorios",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Alertas de recordatorios programados en tus notas"
                enableLights(true)
                enableVibration(true)
                setShowBadge(true)
            }

            notificationManager.createNotificationChannel(messagesChannel)
            notificationManager.createNotificationChannel(remindersChannel)
        }
    }

    fun isGlobalNotificationsEnabled(context: Context): Boolean =
        NotificationManagerCompat.from(context).areNotificationsEnabled()

    fun isPushNotificationsEnabled(context: Context): Boolean =
        isChannelEnabled(context, MESSAGES_CHANNEL_ID)

    fun isRemindersNotificationsEnabled(context: Context): Boolean =
        isChannelEnabled(context, REMINDERS_CHANNEL_ID)

    private fun isChannelEnabled(context: Context, channelId: String): Boolean {
        if (!isGlobalNotificationsEnabled(context)) return false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val channel = manager.getNotificationChannel(channelId)
            if (channel != null && channel.importance == NotificationManager.IMPORTANCE_NONE) {
                return false
            }
        }
        return true
    }

    fun showMessageNotification(
        context: Context,
        title: String,
        body: String,
        nodeId: String?
    ) {
        val notificationId = if (!nodeId.isNullOrBlank()) nodeId.hashCode() else System.currentTimeMillis().toInt()
        showNotification(
            context = context,
            channelId = MESSAGES_CHANNEL_ID,
            title = title,
            body = body,
            nodeId = nodeId,
            notificationId = notificationId,
            requestCode = nodeId?.hashCode() ?: 0,
            category = NotificationCompat.CATEGORY_MESSAGE
        )
    }

    fun showReminderNotification(
        context: Context,
        title: String,
        nodeId: String?,
        entryId: String
    ) {
        val notificationId = if (entryId.isNotBlank()) entryId.hashCode() else System.currentTimeMillis().toInt()
        showNotification(
            context = context,
            channelId = REMINDERS_CHANNEL_ID,
            title = title,
            body = context.getString(R.string.reminder_notification_text),
            nodeId = nodeId,
            notificationId = notificationId,
            requestCode = notificationId,
            category = NotificationCompat.CATEGORY_REMINDER
        )
    }

    private fun showNotification(
        context: Context,
        channelId: String,
        title: String,
        body: String,
        nodeId: String?,
        notificationId: Int,
        requestCode: Int,
        category: String
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ActivityCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        val intent = Intent(context, MainActivity::class.java).apply {
            putExtra(EXTRA_NODE_ID, nodeId)
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }

        val pendingIntent = PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_notification_nodes)
            .setContentTitle(title)
            .setContentText(body)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setShowWhen(true)
            .setCategory(category)
            .build()

        NotificationManagerCompat.from(context).notify(notificationId, notification)
    }

    fun openNotificationSettings(context: Context) {
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
        } else {
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.parse("package:${context.packageName}")
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
        }
        context.startActivity(intent)
    }
}
