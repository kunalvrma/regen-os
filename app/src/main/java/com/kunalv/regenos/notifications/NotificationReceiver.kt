package com.kunalv.regenos.notifications

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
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

        val prefs = context.getSharedPreferences("lifelog_prefs", Context.MODE_PRIVATE)
        val toneUriString = prefs.getString("checkpoint_tone", null)
        val toneUri: Uri = if (!toneUriString.isNullOrEmpty()) {
            Uri.parse(toneUriString)
        } else {
            RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        }

        val channelId = "${NotificationScheduler.CHANNEL_ID}_${toneUri.hashCode()}"
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            val channel = android.app.NotificationChannel(
                channelId,
                "Regen Checkpoints",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Notifications for schedule checkpoints"
                setSound(toneUri, android.media.AudioAttributes.Builder().setUsage(android.media.AudioAttributes.USAGE_NOTIFICATION).build())
            }
            notificationManager.createNotificationChannel(channel)
        }

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(text)
            .setSound(toneUri)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))

        val notificationId = (checkpointName + isStart.toString()).hashCode()
        notificationManager.notify(notificationId, builder.build())
    }
}
