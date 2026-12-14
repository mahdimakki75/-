package com.example.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.ChellehStorageRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class ChellehReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val repo = ChellehStorageRepository(context.applicationContext)
                val settings = repo.settingsFlow.first()

                when (action) {
                    ChellehNotificationScheduler.ACTION_DAILY_REMINDER -> {
                        if (settings.dailyReminder.enabled) {
                            ChellehNotificationScheduler.showDailyHabitNotification(context.applicationContext)
                            ChellehNotificationScheduler.scheduleDailyReminder(
                                context.applicationContext,
                                settings.dailyReminder.hour,
                                settings.dailyReminder.minute,
                            )
                        }
                    }

                    ChellehNotificationScheduler.ACTION_TASK_REMINDER -> {
                        val taskId = intent.getStringExtra(ChellehNotificationScheduler.EXTRA_TASK_ID) ?: return@launch
                        val isDated = intent.getBooleanExtra(ChellehNotificationScheduler.EXTRA_IS_DATED, false)
                        if (isDated) {
                            val prog = settings.appState.datedPrograms.find { it.id == taskId }
                            if (prog != null && prog.notifyEnabled) {
                                ChellehNotificationScheduler.showTaskNotification(
                                    context.applicationContext,
                                    prog.id,
                                    prog.title,
                                )
                                ChellehNotificationScheduler.scheduleDatedTaskReminder(context.applicationContext, prog)
                            }
                        } else {
                            val prog = settings.appState.freePrograms.find { it.id == taskId }
                            if (prog != null && prog.notifyEnabled && !prog.done) {
                                ChellehNotificationScheduler.showTaskNotification(
                                    context.applicationContext,
                                    prog.id,
                                    prog.title,
                                )
                                ChellehNotificationScheduler.scheduleFreeTaskReminder(context.applicationContext, prog)
                            }
                        }
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}

class BootRescheduleReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val repo = ChellehStorageRepository(context.applicationContext)
                val settings = repo.settingsFlow.first()
                ChellehNotificationScheduler.rescheduleAll(context.applicationContext, settings)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
