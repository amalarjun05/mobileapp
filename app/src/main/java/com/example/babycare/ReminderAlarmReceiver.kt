package com.example.babycare

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat

class ReminderAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val title = intent.getStringExtra(EXTRA_REMINDER_TITLE) ?: "Baby care reminder"
        val type = intent.getStringExtra(EXTRA_REMINDER_TYPE) ?: "Reminder"
        val intervalHours = intent.getIntExtra(EXTRA_REMINDER_INTERVAL_HOURS, 0)
        val reminderId = intent.getStringExtra(EXTRA_REMINDER_ID) ?: return

        createChannel(context)

        val fullScreenIntent = Intent(context, AlarmAlertActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_REMINDER_TITLE, title)
            putExtra(EXTRA_REMINDER_TYPE, type)
        }

        val fullScreenPendingIntent = PendingIntent.getActivity(
            context,
            reminderId.hashCode(),
            fullScreenIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("$type time")
            .setContentText(title)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setFullScreenIntent(fullScreenPendingIntent, true)
            .setAutoCancel(true)
            .build()

        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        ) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.notify(reminderId.hashCode(), notification)
        }

        context.startActivity(fullScreenIntent)

        if (intervalHours > 0) {
            val storage = ReminderStorage(context)
            val reminders = storage.load()
            val reminder = reminders.find { it.id == reminderId }
            if (reminder != null && reminder.enabled) {
                val nextReminder = reminder.copy(startAtMillis = System.currentTimeMillis() + intervalHours * 60L * 60L * 1000L)
                storage.save(reminders.map { if (it.id == reminderId) nextReminder else it })
                ReminderScheduler(context).schedule(nextReminder, nextReminder.startAtMillis)
            }
        }
    }

    private fun createChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Baby reminders",
                NotificationManager.IMPORTANCE_HIGH
            )
            channel.description = "Alarm reminders for feeding, diaper changes, and more"
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }

    companion object {
        const val CHANNEL_ID = "baby_reminders"
        const val EXTRA_REMINDER_ID = "extra_reminder_id"
        const val EXTRA_REMINDER_TITLE = "extra_reminder_title"
        const val EXTRA_REMINDER_TYPE = "extra_reminder_type"
        const val EXTRA_REMINDER_INTERVAL_HOURS = "extra_reminder_interval_hours"
    }
}
