package com.kunalv.regenos.lifelog.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.kunalv.regenos.lifelog.data.local.AppDatabase
import kotlinx.coroutines.DelicateCoroutinesApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {
    @OptIn(DelicateCoroutinesApi::class)
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            val dao = AppDatabase.getDatabase(context).lifelogDao()
            val pendingResult = goAsync()
            
            GlobalScope.launch(Dispatchers.IO) {
                try {
                    val activeDay = dao.getActiveDay()
                    if (activeDay != null) {
                        LifelogAlarmScheduler.scheduleNextPing(context)
                    }
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }
}
