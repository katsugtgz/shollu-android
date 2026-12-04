package com.ebsoft.shollu.receiver

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.ebsoft.shollu.R
import com.ebsoft.shollu.data.db.SholluDatabase
import com.ebsoft.shollu.service.VibrationAlarmService
import com.ebsoft.shollu.ui.MainActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ReminderAlarmReceiver : BroadcastReceiver() {

    companion object {
        const val EXTRA_REMINDER_ID = "extra_reminder_id"
        const val EXTRA_REMINDER_TITLE = "extra_reminder_title"
        const val EXTRA_REMINDER_DESC = "extra_reminder_desc"
        const val EXTRA_IS_MAX_VIBRATION = "extra_is_max_vibration"

        // v2: no channel-level vibration (the old id's channel buzz raced the
        // VibrationAlarmService nudge burst; channels are immutable, hence the rename).
        const val CHANNEL_ID = "shollu_scheduler_channel_v2"
        const val ACTION_REMINDER_ALARM = "com.ebsoft.shollu.ACTION_REMINDER_ALARM"
    }

    override fun onReceive(context: Context, intent: Intent) {
        val reminderId = intent.getLongExtra(EXTRA_REMINDER_ID, 0)
        val fallbackTitle = intent.getStringExtra(EXTRA_REMINDER_TITLE) ?: "Agenda Shollu"
        val fallbackDesc = intent.getStringExtra(EXTRA_REMINDER_DESC) ?: "Waktunya menjalankan agenda ibadah sunnah."

        // Verify the reminder still exists and is enabled before notifying/vibrating, then
        // handle ONCE disabling or next-recurrence scheduling in the same goAsync() block.
        val pendingResult = goAsync()
        val scope = CoroutineScope(Dispatchers.IO)
        scope.launch {
            try {
                val db = SholluDatabase.getDatabase(context, scope)
                val reminder = db.reminderDao().getReminderById(reminderId)
                if (!ReminderAlarmScheduler.isReminderActive(reminder)) {
                    if (reminderId > 0L) {
                        ReminderAlarmScheduler.cancelReminder(context, reminderId)
                    }
                    return@launch
                }

                val activeReminder = reminder!!
                val title = activeReminder.title.ifBlank { fallbackTitle }
                val desc = activeReminder.description.ifBlank { fallbackDesc }
                val isMaxVibration = activeReminder.isMaxVibration

                createNotificationChannel(context)

                val mainIntent = Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                }
                val mainPendingIntent = PendingIntent.getActivity(
                    context,
                    activeReminder.id.toInt(),
                    mainIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )

                val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                    .setSmallIcon(R.drawable.ic_notification_prayer)
                    .setContentTitle(title)
                    .setContentText(desc)
                    .setStyle(NotificationCompat.BigTextStyle().bigText(desc))
                    .setPriority(NotificationCompat.PRIORITY_HIGH)
                    .setCategory(NotificationCompat.CATEGORY_REMINDER)
                    .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                    .setContentIntent(mainPendingIntent)
                    .setAutoCancel(true)
                    // The v2 channel is vibration-less and the nudge service always runs (below),
                    // so the notification itself must be silent — one haptic source, never two.
                    .setSilent(true)
                    .build()

                val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                notificationManager.notify((3000 + activeReminder.id).toInt(), notification)

                // Haptic: ALWAYS the nudge service — with the v2 channel vibration-less, this is
                // the only haptic a reminder gets, so it must not be gated behind the intensity
                // preference. isMaxVibration selects the intensity (max pattern vs gentle).
                val serviceIntent = Intent(context, VibrationAlarmService::class.java).apply {
                    action = VibrationAlarmService.ACTION_START_VIBRATION
                    putExtra(VibrationAlarmService.EXTRA_PRAYER_NAME, title)
                    putExtra(VibrationAlarmService.EXTRA_PRAYER_TIME, "")
                    putExtra(VibrationAlarmService.EXTRA_IS_PRE_PRAYER, false)
                    // Reminders are nudges: one short burst, not the 45s adzan-length loop.
                    putExtra(VibrationAlarmService.EXTRA_IS_NUDGE, true)
                    // Per-reminder intensity, not the global preference.
                    putExtra(VibrationAlarmService.EXTRA_INTENSITY_MAX, isMaxVibration)
                }
                try {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        context.startForegroundService(serviceIntent)
                    } else {
                        context.startService(serviceIntent)
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }

                if (activeReminder.daysOfWeek.isOnce) {
                    // Locked (with the batch rescheduler) so a concurrent city-change
                    // reschedule cannot re-arm this one-shot after we disable it.
                    ReminderAlarmScheduler.disableFiredOnceReminder(context, activeReminder)
                } else {
                    // Recur in the CURRENT city's frame: the offset is re-read inside the
                    // scheduler's lock at arm time, so reminders follow city changes — the
                    // same frame the Scheduler screen labels the times with.
                    ReminderAlarmScheduler.scheduleReminder(context, activeReminder)
                }
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun createNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Alarm Agenda Islami (Scheduler)",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Pengingat surat Al-Kahfi, puasa sunnah, dan agenda kustom"
                enableVibration(false)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }
}
