package com.netguardx.app.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.netguardx.app.R
import com.netguardx.app.data.model.SecuritySeverity
import com.netguardx.app.data.model.ThreatItem
import com.netguardx.app.ui.MainActivity

class NotificationHelper(private val context: Context) {

    private val notificationManager =
        context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    companion object {
        const val CHANNEL_MONITORING_ID = "netguard_x_monitor_channel"
        const val CHANNEL_ALERTS_ID = "netguard_x_alerts_channel"
        const val NOTIFICATION_MONITORING_ID = 1001
    }

    init {
        createNotificationChannels()
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val monitorChannel = NotificationChannel(
                CHANNEL_MONITORING_ID,
                context.getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = context.getString(R.string.notification_channel_desc)
                setShowBadge(false)
            }

            val alertsChannel = NotificationChannel(
                CHANNEL_ALERTS_ID,
                context.getString(R.string.alerts_channel_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.alerts_channel_desc)
                enableVibration(true)
                setShowBadge(true)
            }

            notificationManager.createNotificationChannel(monitorChannel)
            notificationManager.createNotificationChannel(alertsChannel)
        }
    }

    fun buildForegroundNotification(
        networkType: String,
        securityScore: Int,
        statusText: String
    ): Notification {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val contentText = "Network: $networkType | Security Score: $securityScore/100 | $statusText"

        return NotificationCompat.Builder(context, CHANNEL_MONITORING_ID)
            .setSmallIcon(R.drawable.ic_stat_netguard)
            .setContentTitle("NetGuard-X Monitoring")
            .setContentText(contentText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(contentText))
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setOngoing(true)
            .setContentIntent(pendingIntent)
            .build()
    }

    fun showSecurityThreatAlert(threat: ThreatItem) {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra("OPEN_SCREEN", "EVENTS")
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            threat.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val priority = when (threat.severity) {
            SecuritySeverity.CRITICAL, SecuritySeverity.HIGH -> NotificationCompat.PRIORITY_HIGH
            SecuritySeverity.MEDIUM -> NotificationCompat.PRIORITY_DEFAULT
            else -> NotificationCompat.PRIORITY_LOW
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_ALERTS_ID)
            .setSmallIcon(R.drawable.ic_stat_netguard)
            .setContentTitle("⚠️ ${threat.severity.name}: ${threat.title}")
            .setContentText(threat.description)
            .setStyle(NotificationCompat.BigTextStyle().bigText("${threat.description}\n\nEvidence: ${threat.evidence}\nAction: ${threat.recommendation}"))
            .setPriority(priority)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        notificationManager.notify(threat.hashCode(), notification)
    }

    fun updateForegroundNotification(
        networkType: String,
        securityScore: Int,
        statusText: String
    ) {
        val notification = buildForegroundNotification(networkType, securityScore, statusText)
        notificationManager.notify(NOTIFICATION_MONITORING_ID, notification)
    }
}
