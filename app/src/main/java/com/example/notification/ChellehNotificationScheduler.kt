package com.example.notification

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.DatedProgram
import com.example.data.FreeProgram
import com.example.data.PersistedSettings
import com.example.data.RecurrenceType
import com.example.util.JalaliCalendar
import java.util.Calendar
import java.util.Locale

object ChellehNotificationScheduler {

    const val CHANNEL_DAILY = "chelleh_daily_reminder"
    const val CHANNEL_TASKS = "chelleh_task_reminder"

    const val ACTION_DAILY_REMINDER = "com.example.action.DAILY_REMINDER"
    const val ACTION_TASK_REMINDER = "com.example.action.TASK_REMINDER"

    const val EXTRA_TASK_ID = "extra_task_id"
    const val EXTRA_TASK_TITLE = "extra_task_title"
    const val EXTRA_IS_DATED = "extra_is_dated"
    const val EXTRA_DATE_ISO = "extra_date_iso"
    const val EXTRA_RECURRENCE = "extra_recurrence"
    const val EXTRA_HOUR = "extra_hour"
    const val EXTRA_MINUTE = "extra_minute"

    private const val DAILY_REQUEST_CODE = 10001
    private const val DAILY_NOTIFICATION_ID = 10001

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            val dailyChannel = NotificationChannel(
                CHANNEL_DAILY,
                "یادآوری روزانه چله‌ها",
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = "اعلان روزانه برای یادآوری ثبت چله‌ها و عادت‌ها"
            }
            val taskChannel = NotificationChannel(
                CHANNEL_TASKS,
                "یادآوری کارها",
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = "اعلان‌های زمان‌بندی‌شده برای کارهای ثبت‌شده در تب کارها"
            }
            manager.createNotificationChannel(dailyChannel)
            manager.createNotificationChannel(taskChannel)
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun formatTime(hour: Int, minute: Int): String =
        String.format(Locale.US, "%02d:%02d", hour.coerceIn(0, 23), minute.coerceIn(0, 59))

    fun scheduleDailyReminder(context: Context, hour: Int, minute: Int) {
        ensureChannels(context)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val triggerAt = nextDailyTriggerMillis(hour, minute)

        val intent = Intent(context, ChellehReminderReceiver::class.java).apply {
            action = ACTION_DAILY_REMINDER
            putExtra(EXTRA_HOUR, hour)
            putExtra(EXTRA_MINUTE, minute)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            DAILY_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
    }

    fun cancelDailyReminder(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, ChellehReminderReceiver::class.java).apply {
            action = ACTION_DAILY_REMINDER
        }
        val pi = PendingIntent.getBroadcast(
            context,
            DAILY_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
        )
        if (pi != null) {
            alarmManager.cancel(pi)
            pi.cancel()
        }
    }

    fun scheduleDatedTaskReminder(context: Context, program: DatedProgram) {
        if (!program.notifyEnabled || (program.recurrence == RecurrenceType.NONE && program.done)) {
            cancelTaskReminder(context, program.id)
            return
        }
        val triggerAt = nextDatedTaskTriggerMillis(
            dateIso = program.dateIso,
            recurrence = program.recurrence,
            hour = program.notifyHour,
            minute = program.notifyMinute,
        ) ?: run {
            cancelTaskReminder(context, program.id)
            return
        }
        scheduleTaskAlarmInternal(
            context = context,
            taskId = program.id,
            title = program.title,
            isDated = true,
            dateIso = program.dateIso,
            recurrence = program.recurrence,
            hour = program.notifyHour,
            minute = program.notifyMinute,
            triggerAtMillis = triggerAt,
        )
    }

    fun scheduleFreeTaskReminder(context: Context, program: FreeProgram) {
        if (!program.notifyEnabled || program.done) {
            cancelTaskReminder(context, program.id)
            return
        }
        val triggerAt = nextDailyTriggerMillis(program.notifyHour, program.notifyMinute)
        scheduleTaskAlarmInternal(
            context = context,
            taskId = program.id,
            title = program.title,
            isDated = false,
            dateIso = "",
            recurrence = RecurrenceType.DAILY,
            hour = program.notifyHour,
            minute = program.notifyMinute,
            triggerAtMillis = triggerAt,
        )
    }

    private fun scheduleTaskAlarmInternal(
        context: Context,
        taskId: String,
        title: String,
        isDated: Boolean,
        dateIso: String,
        recurrence: RecurrenceType,
        hour: Int,
        minute: Int,
        triggerAtMillis: Long,
    ) {
        ensureChannels(context)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val reqCode = taskRequestCode(taskId)
        val intent = Intent(context, ChellehReminderReceiver::class.java).apply {
            action = ACTION_TASK_REMINDER
            putExtra(EXTRA_TASK_ID, taskId)
            putExtra(EXTRA_TASK_TITLE, title)
            putExtra(EXTRA_IS_DATED, isDated)
            putExtra(EXTRA_DATE_ISO, dateIso)
            putExtra(EXTRA_RECURRENCE, recurrence.key)
            putExtra(EXTRA_HOUR, hour)
            putExtra(EXTRA_MINUTE, minute)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            reqCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
    }

    fun cancelTaskReminder(context: Context, taskId: String) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, ChellehReminderReceiver::class.java).apply {
            action = ACTION_TASK_REMINDER
        }
        val pi = PendingIntent.getBroadcast(
            context,
            taskRequestCode(taskId),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
        )
        if (pi != null) {
            alarmManager.cancel(pi)
            pi.cancel()
        }
    }

    fun rescheduleAll(context: Context, settings: PersistedSettings) {
        ensureChannels(context)
        if (settings.dailyReminder.enabled) {
            scheduleDailyReminder(context, settings.dailyReminder.hour, settings.dailyReminder.minute)
        } else {
            cancelDailyReminder(context)
        }
        settings.appState.datedPrograms.forEach { scheduleDatedTaskReminder(context, it) }
        settings.appState.freePrograms.forEach { scheduleFreeTaskReminder(context, it) }
    }

    fun showDailyHabitNotification(context: Context): Boolean {
        return showNotification(
            context = context,
            channelId = CHANNEL_DAILY,
            notificationId = DAILY_NOTIFICATION_ID,
            title = "یادآوری چله‌نشین",
            body = "چله‌هایی که داری فراموش نشه! همین الان وضعیت امروزت رو ثبت کن.",
        )
    }

    fun showTaskNotification(context: Context, taskId: String, title: String): Boolean {
        return showNotification(
            context = context,
            channelId = CHANNEL_TASKS,
            notificationId = taskRequestCode(taskId),
            title = "یادآوری کار: $title",
            body = "زمان انجام کار «$title» رسیده است.",
        )
    }

    private fun showNotification(
        context: Context,
        channelId: String,
        notificationId: Int,
        title: String,
        body: String,
    ): Boolean {
        if (!hasNotificationPermission(context)) return false
        ensureChannels(context)

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentIntent = PendingIntent.getActivity(
            context,
            notificationId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .build()

        return try {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
            true
        } catch (_: SecurityException) {
            false
        }
    }

    private fun taskRequestCode(taskId: String): Int = 20000 + (taskId.hashCode() and 0x7FFF)

    private fun nextDailyTriggerMillis(hour: Int, minute: Int): Long {
        val now = System.currentTimeMillis()
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
            set(Calendar.MINUTE, minute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (cal.timeInMillis <= now + 1_000L) {
            cal.add(Calendar.DAY_OF_MONTH, 1)
        }
        return cal.timeInMillis
    }

    private fun nextDatedTaskTriggerMillis(
        dateIso: String,
        recurrence: RecurrenceType,
        hour: Int,
        minute: Int,
    ): Long? {
        val now = System.currentTimeMillis()
        val startGreg = JalaliCalendar.parseIsoDate(dateIso) ?: return null
        val cal = Calendar.getInstance().apply {
            set(startGreg.year, startGreg.month - 1, startGreg.day, hour.coerceIn(0, 23), minute.coerceIn(0, 59), 0)
            set(Calendar.MILLISECOND, 0)
        }

        if (cal.timeInMillis > now + 1_000L) {
            return cal.timeInMillis
        }

        return when (recurrence) {
            RecurrenceType.NONE -> null
            RecurrenceType.DAILY -> nextDailyTriggerMillis(hour, minute)
            RecurrenceType.WEEKLY -> {
                while (cal.timeInMillis <= now + 1_000L) {
                    cal.add(Calendar.DAY_OF_MONTH, 7)
                }
                cal.timeInMillis
            }
            RecurrenceType.MONTHLY -> {
                val startJ = JalaliCalendar.g2j(startGreg.year, startGreg.month, startGreg.day)
                var jy = startJ.year
                var jm = startJ.month
                for (i in 0 until 24) {
                    jm++
                    if (jm > 12) {
                        jm = 1
                        jy++
                    }
                    val maxD = JalaliCalendar.daysInJalaliMonth(jm)
                    val targetDay = startJ.day.coerceAtMost(maxD)
                    val g = JalaliCalendar.j2g(jy, jm, targetDay)
                    val nextCal = Calendar.getInstance().apply {
                        set(g.year, g.month - 1, g.day, hour.coerceIn(0, 23), minute.coerceIn(0, 59), 0)
                        set(Calendar.MILLISECOND, 0)
                    }
                    if (nextCal.timeInMillis > now + 1_000L) return nextCal.timeInMillis
                }
                null
            }
        }
    }
}
