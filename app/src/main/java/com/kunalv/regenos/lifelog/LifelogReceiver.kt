package com.kunalv.regenos.lifelog

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import com.kunalv.regenos.MainActivity
import com.kunalv.regenos.R

class LifelogReceiver : BroadcastReceiver() {

    companion object {
        private const val CHANNEL_ID = "lifelog_channel"
        private const val NOTIFICATION_ID = 2001
    }

    override fun onReceive(context: Context, intent: Intent) {
        // Log missed ping to repository
        val repository = LifelogRepository(context)
        repository.addMissedPing(System.currentTimeMillis())

        // Show notification
        showNotification(context)

        // Schedule next ping
        LifelogScheduler.scheduleNextPing(context)
    }

    private fun showNotification(context: Context) {
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        // Create channel
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Lifelog Prompts",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "30-minute prompts to log your activity"
            }
            notificationManager.createNotificationChannel(channel)
        }

        // Get custom tone from prefs
        val prefs = context.getSharedPreferences("lifelog_prefs", Context.MODE_PRIVATE)
        val toneUriString = prefs.getString("lifelog_tone", null)
        val toneUri: Uri = if (!toneUriString.isNullOrEmpty()) {
            Uri.parse(toneUriString)
        } else {
            RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        }

        // Intent to open app
        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            putExtra("open_lifelog", true)
        }
        val launchPendingIntent = PendingIntent.getActivity(
            context,
            0,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("What did you just do?")
            .setContentText("Tap to log your activity")
            .setSound(toneUri)
            .setContentIntent(launchPendingIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()

        notificationManager.notify(NOTIFICATION_ID, notification)
    }
}
