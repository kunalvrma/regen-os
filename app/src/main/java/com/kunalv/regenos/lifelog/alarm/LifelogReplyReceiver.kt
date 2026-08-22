package com.kunalv.regenos.lifelog.alarm

import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.core.app.RemoteInput
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.kunalv.regenos.lifelog.data.local.AppDatabase
import com.kunalv.regenos.lifelog.data.repository.LifelogRepository
import com.kunalv.regenos.lifelog.data.sync.SyncWorker
import kotlinx.coroutines.DelicateCoroutinesApi
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.launch

class LifelogReplyReceiver : BroadcastReceiver() {
    
    @OptIn(DelicateCoroutinesApi::class)
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == LifelogAlarmReceiver.ACTION_REPLY) {
            val replyText = getMessageText(intent)
            if (!replyText.isNullOrBlank()) {
                val dao = AppDatabase.getDatabase(context).lifelogDao()
                val repository = LifelogRepository(dao)
                val pendingResult = goAsync()
                
                GlobalScope.launch {
                    try {
                        repository.logPing(replyText.toString(), isManual = false)
                        
                        // Trigger sync
                        val syncRequest = OneTimeWorkRequestBuilder<SyncWorker>().build()
                        WorkManager.getInstance(context).enqueue(syncRequest)

                        // Clear the notification
                        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                        notificationManager.cancel(2001)
                    } finally {
                        pendingResult.finish()
                    }
                }
            }
        }
    }

    private fun getMessageText(intent: Intent): CharSequence? {
        val remoteInput: Bundle? = RemoteInput.getResultsFromIntent(intent)
        return remoteInput?.getCharSequence(LifelogAlarmReceiver.EXTRA_REPLY_TEXT)
    }
}
