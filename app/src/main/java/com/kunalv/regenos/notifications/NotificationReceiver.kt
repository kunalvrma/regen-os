package com.kunalv.regenos.notifications

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat

class NotificationReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val isStart = intent.getBooleanExtra("isStart", false)
        val checkpointName = intent.getStringExtra("checkpointName") ?: "Checkpoint"
        val window = intent.getStringExtra("window") ?: ""
        val redTierSummary = intent.getStringExtra("redTierSummary") ?: ""
        val blurb = intent.getStringExtra("blurb") ?: ""

        val title: String
        val text: String

        if (isStart) {
            title = "$checkpointName is now"
            text = redTierSummary.ifEmpty { blurb }
        } else {
            title = "$checkpointName starts in 15 min"
            text = window
        }

        val mainActivityIntent = Intent(context, Class.forName("com.kunalv.regenos.MainActivity")).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            0,
            mainActivityIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val builder = NotificationCompat.Builder(context, NotificationScheduler.CHANNEL_ID)
            .setSmallIcon(com.kunalv.regenos.R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(text)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))

        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val notificationId = (checkpointName + isStart.toString()).hashCode()
        notificationManager.notify(notificationId, builder.build())
    }
}
