package ir.farshad.daftar.kotlin

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

object ReminderScheduler {
    const val CHANNEL = "daftar_reminders"

    fun scheduleAll(
        context: Context,
        data: AppData = DaftarStore.load(context),
    ) {
        ensureChannel(context)
        val manager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        data.reminders.forEach { reminder ->
            for (index in 0 until reminder.repeatCount.coerceAtLeast(1)) {
                val pending = pendingIntent(context, reminder, index)
                manager.cancel(pending)
                val trigger = triggerMillis(reminder, index)
                if (!reminder.enabled || trigger == null || trigger <= System.currentTimeMillis()) {
                    continue
                }
                runCatching {
                    if (Build.VERSION.SDK_INT >= 31 && manager.canScheduleExactAlarms()) {
                        manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, pending)
                    } else {
                        manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, pending)
                    }
                }.recoverCatching {
                    manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, pending)
                }
            }
        }
    }

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL,
                "یادآورهای دفتر هوشمند فرشاد",
                NotificationManager.IMPORTANCE_DEFAULT,
            ),
        )
    }

    fun notify(
        context: Context,
        reminder: ReminderRecord,
        index: Int,
    ) {
        ensureChannel(context)
        val open =
            PendingIntent.getActivity(
                context,
                reminder.id.hashCode(),
                Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        val notification =
            NotificationCompat
                .Builder(context, CHANNEL)
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle("دفتر هوشمند فرشاد · یادآور")
                .setContentText(reminder.text.ifBlank { "یادآور" })
                .setStyle(NotificationCompat.BigTextStyle().bigText(reminder.text.ifBlank { "یادآور" }))
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setAutoCancel(true)
                .setContentIntent(open)
                .build()
        runCatching {
            NotificationManagerCompat.from(context).notify(reminder.id.hashCode() + index, notification)
        }
    }

    private fun triggerMillis(
        reminder: ReminderRecord,
        index: Int,
    ): Long? =
        runCatching {
            val date = LocalDate.parse(reminder.date)
            val time = LocalTime.parse(reminder.time.padStart(5, '0'))
            LocalDateTime
                .of(date, time)
                .plusMinutes(reminder.repeatMinutes.toLong() * index)
                .atZone(ZoneId.systemDefault())
                .toInstant()
                .toEpochMilli()
        }.getOrNull()

    private fun pendingIntent(
        context: Context,
        reminder: ReminderRecord,
        index: Int,
    ): PendingIntent {
        val intent =
            Intent(context, ReminderReceiver::class.java)
                .setAction("ir.farshad.daftar.kotlin.REMINDER")
                .putExtra("reminder_id", reminder.id)
                .putExtra("index", index)
        return PendingIntent.getBroadcast(
            context,
            reminder.id.hashCode() * 31 + index,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(
        context: Context,
        intent: Intent,
    ) {
        val id = intent.getStringExtra("reminder_id") ?: return
        val index = intent.getIntExtra("index", 0)
        val data = DaftarStore.load(context)
        val reminder = data.reminders.firstOrNull { it.id == id && it.enabled } ?: return
        ReminderScheduler.notify(context, reminder, index)
        ReminderScheduler.scheduleAll(context, data)
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(
        context: Context,
        intent: Intent,
    ) {
        if (
            intent.action == Intent.ACTION_BOOT_COMPLETED ||
            intent.action == Intent.ACTION_MY_PACKAGE_REPLACED
        ) {
            ReminderScheduler.scheduleAll(context)
            DaftarWidgetProvider.refreshAll(context)
        }
    }
}
