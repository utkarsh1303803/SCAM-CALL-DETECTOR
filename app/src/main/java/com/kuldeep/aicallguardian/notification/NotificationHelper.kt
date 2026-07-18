package com.kuldeep.aicallguardian.notification

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.kuldeep.aicallguardian.MainActivity
import com.kuldeep.aicallguardian.R
import com.kuldeep.aicallguardian.model.RiskLevel

object NotificationHelper {

    const val CALL_MONITOR_CHANNEL = "call_monitor_channel"
    const val SCAM_ALERT_CHANNEL = "scam_alert_channel"
    const val MONITOR_NOTIF_ID = 1001
    const val ALERT_NOTIF_ID = 1002

    fun createChannels(context: Context) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val monitorChannel = NotificationChannel(
            CALL_MONITOR_CHANNEL,
            "AI Call Guardian — Active",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Persistent notification while call monitoring is active"
            setShowBadge(false)
        }

        val alertChannel = NotificationChannel(
            SCAM_ALERT_CHANNEL,
            "🚨 Scam Alert",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "High-priority alert when a scam call is detected"
            enableVibration(true)
            enableLights(true)
        }

        nm.createNotificationChannels(listOf(monitorChannel, alertChannel))
    }

    fun buildMonitorNotification(context: Context): Notification {
        val intent = Intent(context, MainActivity::class.java)
        val pi = PendingIntent.getActivity(
            context, 0, intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        return NotificationCompat.Builder(context, CALL_MONITOR_CHANNEL)
            .setContentTitle("🛡 AI Call Guardian")
            .setContentText("धोखाधड़ी से सुरक्षित — सक्रिय")
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setContentIntent(pi)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    fun showScamAlert(context: Context, riskLevel: RiskLevel, score: Int, reason: String) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val intent = Intent(context, MainActivity::class.java)
        val pi = PendingIntent.getActivity(
            context, 1, intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val emoji = riskLevel.emoji
        val riskHindi = riskLevel.hindiLabel

        val notification = NotificationCompat.Builder(context, SCAM_ALERT_CHANNEL)
            .setContentTitle("$emoji धोखाधड़ी कॉल! जोखिम: $riskHindi ($score%)")
            .setContentText(reason)
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setContentIntent(pi)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVibrate(longArrayOf(0, 500, 200, 500, 200, 500))
            .setFullScreenIntent(pi, true)
            .build()

        nm.notify(ALERT_NOTIF_ID, notification)
    }
}
