package com.kunalv.regenos.notifications

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.kunalv.regenos.engine.RegenEngine
import com.kunalv.regenos.engine.SegmentType
import java.util.Calendar

/**
 * Schedules exact alarms for checkpoint notifications using AlarmManager.
 * Each checkpoint gets two alarms: 15 minutes before and at start time.
 */
object NotificationScheduler {
    const val CHANNEL_ID = "regen_checkpoints"

    /** Create the notification channel (required for Android 8+). */
    fun initChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Regen Checkpoints",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Notifications for schedule checkpoints"
                // Custom sound can be set here later:
                // setSound(soundUri, audioAttributes)
            }
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.createNotificationChannel(channel)
        }
    }

    /** Schedule alarms for all remaining checkpoints today, plus a daily reschedule. */
    fun scheduleAllAlarms(context: Context) {
        initChannel(context)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (!alarmManager.canScheduleExactAlarms()) return
        }

        cancelAllAlarms(context)

        val nowMillis = System.currentTimeMillis()

        RegenEngine.SEGMENTS.forEachIndexed { index, segment ->
            if (segment.type != SegmentType.CHECKPOINT) return@forEachIndexed

            val content = RegenEngine.CARD_CONTENT[segment.id]
            val checkpointName = content?.name ?: segment.label
            val redSummary = RegenEngine.getRedTierSummary(segment.id)
            val blurb = content?.blurb ?: ""

            // Convert segment start minutes to a real Calendar time
            val startCal = minutesToCalendar(segment.start)

            // Schedule "at start" notification
            if (startCal.timeInMillis > nowMillis) {
                val intent = Intent(context, NotificationReceiver::class.java).apply {
                    putExtra("isStart", true)
                    putExtra("checkpointId", segment.id)
                    putExtra("checkpointName", checkpointName)
                    putExtra("window", segment.window)
                    putExtra("redTierSummary", redSummary)
                    putExtra("blurb", blurb)
                }
                val pi = PendingIntent.getBroadcast(
                    context, index * 2, intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, startCal.timeInMillis, pi)
            }

            // Schedule "15 min before" notification
            val preCal = (startCal.clone() as Calendar).apply { add(Calendar.MINUTE, -15) }
            if (preCal.timeInMillis > nowMillis) {
                val preIntent = Intent(context, NotificationReceiver::class.java).apply {
                    putExtra("isStart", false)
                    putExtra("checkpointId", segment.id)
                    putExtra("checkpointName", checkpointName)
                    putExtra("window", segment.window)
                }
                val prePi = PendingIntent.getBroadcast(
                    context, index * 2 + 1, preIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, preCal.timeInMillis, prePi)
            }
        }

        // Schedule daily reschedule at 11:55 AM (5 min before noon day-boundary)
        scheduleDailyReschedule(context)
    }

    /** Cancel all pending checkpoint alarms and the daily reschedule. */
    fun cancelAllAlarms(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        RegenEngine.SEGMENTS.forEachIndexed { index, segment ->
            if (segment.type != SegmentType.CHECKPOINT) return@forEachIndexed
            for (offset in 0..1) {
                val intent = Intent(context, NotificationReceiver::class.java)
                val pi = PendingIntent.getBroadcast(
                    context, index * 2 + offset, intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                alarmManager.cancel(pi)
            }
        }
    }

    /**
     * Schedule a daily alarm at 11:55 AM that triggers a full reschedule.
     * This ensures tomorrow's checkpoint alarms are always set, even if
     * the user never opens the app.
     */
    private fun scheduleDailyReschedule(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, DailyRescheduleReceiver::class.java)
        val pi = PendingIntent.getBroadcast(
            context, DAILY_RESCHEDULE_REQUEST_CODE, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Next 11:55 AM
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 11)
            set(Calendar.MINUTE, 55)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }

        alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cal.timeInMillis, pi)
    }

    /**
     * Convert segment minutes (noon-shifted, 720–2160 range) to a real Calendar.
     * If minutes >= 1440, it's "tomorrow" in wall-clock terms.
     */
    private fun minutesToCalendar(segmentMinutes: Int): Calendar {
        val cal = Calendar.getInstance()
        var mins = segmentMinutes
        if (mins >= 1440) {
            mins -= 1440
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
        cal.set(Calendar.HOUR_OF_DAY, mins / 60)
        cal.set(Calendar.MINUTE, mins % 60)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal
    }

    private const val DAILY_RESCHEDULE_REQUEST_CODE = 9999
}

