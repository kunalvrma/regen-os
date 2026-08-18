package com.kunalv.regenos.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.kunalv.regenos.lifelog.LifelogScheduler

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            NotificationScheduler.scheduleAllAlarms(context)
            LifelogScheduler.scheduleNextPing(context)
        }
    }
}
