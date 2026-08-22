package com.kunalv.regenos.lifelog.alarm

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.RemoteInput
import com.kunalv.regenos.MainActivity
import com.kunalv.regenos.R
import com.kunalv.regenos.lifelog.data.local.AppDatabase
import kotlinx.coroutines.DelicateCoroutinesApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.launch

class LifelogAlarmReceiver : BroadcastReceiver() {
    companion object {
        const val ACTION_LIFELOG_PING = "com.kunalv.regenos.ACTION_LIFELOG_PING"
        const val ACTION_REPLY = "com.kunalv.regenos.ACTION_LIFELOG_REPLY"
        const val EXTRA_REPLY_TEXT = "extra_reply_text"
        const val CHANNEL_ID = "lifelog_pings"
    }

    @OptIn(DelicateCoroutinesApi::class)
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_LIFELOG_PING) return

        val dao = AppDatabase.getDatabase(context).lifelogDao()
        val repository = com.kunalv.regenos.lifelog.data.repository.LifelogRepository(dao)
        val pendingResult = goAsync()
        
        GlobalScope.launch(Dispatchers.IO) {
            try {
                val isActive = repository.getActiveDay() != null 

                executeAlarmLogic(
                    isActive = isActive,
                    scheduleNextPing = { LifelogAlarmScheduler.scheduleNextPing(context) },
                    postNotification = { postNotification(context) }
                )
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun postNotification(context: Context) {
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Lifelog Pings",
                NotificationManager.IMPORTANCE_HIGH
            )
            notificationManager.createNotificationChannel(channel)
        }

        val remoteInput = RemoteInput.Builder(EXTRA_REPLY_TEXT)
            .setLabel("What did you do?")
            .build()

        val replyIntent = Intent(context, LifelogReplyReceiver::class.java).apply {
            action = ACTION_REPLY
        }
        val replyPendingIntent = PendingIntent.getBroadcast(
            context,
            1002,
            replyIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
        )

        val replyAction = NotificationCompat.Action.Builder(
            android.R.drawable.ic_menu_send,
            "Log",
            replyPendingIntent
        ).addRemoteInput(remoteInput).build()

        val mainIntent = Intent(context, MainActivity::class.java).apply {
            putExtra("open_lifelog", true)
        }
        val mainPendingIntent = PendingIntent.getActivity(
            context,
            0,
            mainIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Lifelog Checkpoint")
            .setContentText("What did you do in the last hour?")
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(mainPendingIntent)
            .addAction(replyAction)
            .build()

        notificationManager.notify(2001, notification)
    }
}



fun executeAlarmLogic(isActive: Boolean, scheduleNextPing: () -> Unit, postNotification: () -> Unit) {
    if (isActive) {
        scheduleNextPing()
        postNotification()
    }
}
