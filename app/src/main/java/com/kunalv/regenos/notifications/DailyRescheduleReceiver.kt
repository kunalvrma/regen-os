package com.kunalv.regenos.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * Fires daily at 11:55 AM (just before the noon day-boundary).
 * Re-arms all checkpoint alarms for the coming day so notifications
 * work even if the user never opens the app.
 */
class DailyRescheduleReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        NotificationScheduler.scheduleAllAlarms(context)
    }
}
