package com.nguyenminhson.yoheoha.notification

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.nguyenminhson.yoheoha.data.model.MainTaskDto
import com.nguyenminhson.yoheoha.data.session.SessionManager
import java.time.ZonedDateTime

interface ReminderScheduler {
    fun syncDailyReminders(
        mainTasks: List<MainTaskDto>,
        miniEvents: List<MainTaskDto>,
        dayBoundaryTime: String = "04:30"
    )

    fun notifyImmediateMiniEventIfNew(miniEvent: MainTaskDto?)

    fun cancelForTask(taskId: String)

    fun cancelAll()
}

class AlarmTaskReminderScheduler(
    private val context: Context,
    private val sessionManager: SessionManager
) : ReminderScheduler {

    private val appContext = context.applicationContext
    private val alarmManager: AlarmManager?
        get() = appContext.getSystemService(Context.ALARM_SERVICE) as? AlarmManager

    override fun syncDailyReminders(
        mainTasks: List<MainTaskDto>,
        miniEvents: List<MainTaskDto>,
        dayBoundaryTime: String
    ) {
        cancelAll()

        if (!sessionManager.isLoggedIn() || !sessionManager.isNotificationsEnabled()) {
            return
        }

        val now = ZonedDateTime.now()
        val combined = mainTasks + miniEvents
        val scheduledKeys = mutableSetOf<String>()

        for (task in combined) {
            val plan = TaskReminderTimeCalculator.computeReminderPlan(
                task = task,
                now = now,
                dayBoundaryTime = dayBoundaryTime
            ) ?: continue

            if (scheduleAlarm(plan)) {
                scheduledKeys.add(encodeKey(plan.taskId, plan.notificationId, plan.kind))
            }
        }

        sessionManager.saveScheduledReminderKeys(scheduledKeys)
    }

    override fun notifyImmediateMiniEventIfNew(miniEvent: MainTaskDto?) {
        if (!sessionManager.isLoggedIn() || !sessionManager.isNotificationsEnabled()) {
            return
        }
        val notifiedIds = sessionManager.getNotifiedMiniEventIds()
        if (!TaskReminderTimeCalculator.shouldNotifyActiveMiniEventNow(miniEvent, notifiedIds)) {
            return
        }

        val event = miniEvent ?: return
        val notifId = TaskReminderTimeCalculator.stableNotificationId(
            event.id,
            ReminderKind.MINI_EVENT
        )
        sessionManager.markMiniEventNotified(event.id)
        TaskNotificationHelper.showMiniEventNotification(
            context = appContext,
            notificationId = notifId,
            title = event.taskName,
            durationMinutes = event.durationMinutes ?: 15,
            basePoints = event.basePoints,
            tip = event.displayTip
        )
    }

    override fun cancelForTask(taskId: String) {
        val manager = alarmManager
        val existingKeys = sessionManager.getScheduledReminderKeys()
        val remaining = mutableSetOf<String>()

        for (key in existingKeys) {
            val parts = key.split("|")
            if (parts.size == 3 && parts[0] == taskId) {
                val notifId = parts[1].toIntOrNull()
                if (notifId != null) {
                    manager?.cancel(buildReceiverPendingIntent(notifId))
                    TaskNotificationHelper.dismissNotification(appContext, notifId)
                }
            } else {
                remaining.add(key)
            }
        }

        // Also dismiss any immediate notification tied to this taskId
        ReminderKind.entries.forEach { kind ->
            TaskNotificationHelper.dismissNotification(
                appContext,
                TaskReminderTimeCalculator.stableNotificationId(taskId, kind)
            )
        }

        sessionManager.saveScheduledReminderKeys(remaining)
    }

    override fun cancelAll() {
        val manager = alarmManager
        val existingKeys = sessionManager.getScheduledReminderKeys()
        for (key in existingKeys) {
            val parts = key.split("|")
            val notifId = parts.getOrNull(1)?.toIntOrNull() ?: continue
            manager?.cancel(buildReceiverPendingIntent(notifId))
            TaskNotificationHelper.dismissNotification(appContext, notifId)
        }
        sessionManager.saveScheduledReminderKeys(emptySet())
    }

    private fun scheduleAlarm(plan: ReminderPlan): Boolean {
        val manager = alarmManager ?: return false
        val intent = Intent(appContext, TaskReminderReceiver::class.java).apply {
            action = ACTION_TASK_REMINDER
            putExtra(EXTRA_TASK_ID, plan.taskId)
            putExtra(EXTRA_NOTIFICATION_ID, plan.notificationId)
            putExtra(EXTRA_KIND, plan.kind.name)
            putExtra(EXTRA_TITLE, plan.title)
            putExtra(EXTRA_START_TIME, plan.startTime)
            putExtra(EXTRA_END_TIME, plan.endTime)
            putExtra(EXTRA_TIP, plan.tip)
            putExtra(EXTRA_BASE_POINTS, plan.basePoints)
            putExtra(EXTRA_DURATION_MINUTES, plan.durationMinutes)
        }

        val pendingIntent = PendingIntent.getBroadcast(
            appContext,
            plan.notificationId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return runCatching {
            val canScheduleExact =
                Build.VERSION.SDK_INT < Build.VERSION_CODES.S || manager.canScheduleExactAlarms()
            if (canScheduleExact) {
                manager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    plan.triggerAtEpochMillis,
                    pendingIntent
                )
            } else {
                manager.setWindow(
                    AlarmManager.RTC_WAKEUP,
                    plan.triggerAtEpochMillis,
                    WINDOW_TOLERANCE_MS,
                    pendingIntent
                )
            }
            true
        }.getOrElse {
            runCatching {
                manager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    plan.triggerAtEpochMillis,
                    pendingIntent
                )
                true
            }.getOrDefault(false)
        }
    }

    private fun buildReceiverPendingIntent(notificationId: Int): PendingIntent {
        val intent = Intent(appContext, TaskReminderReceiver::class.java).apply {
            action = ACTION_TASK_REMINDER
        }
        return PendingIntent.getBroadcast(
            appContext,
            notificationId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun encodeKey(taskId: String, notificationId: Int, kind: ReminderKind): String {
        return "$taskId|$notificationId|${kind.name}"
    }

    companion object {
        const val ACTION_TASK_REMINDER = "com.nguyenminhson.yoheoha.ACTION_TASK_REMINDER"
        const val EXTRA_TASK_ID = "extra_task_id"
        const val EXTRA_NOTIFICATION_ID = "extra_notification_id"
        const val EXTRA_KIND = "extra_kind"
        const val EXTRA_TITLE = "extra_title"
        const val EXTRA_START_TIME = "extra_start_time"
        const val EXTRA_END_TIME = "extra_end_time"
        const val EXTRA_TIP = "extra_tip"
        const val EXTRA_BASE_POINTS = "extra_base_points"
        const val EXTRA_DURATION_MINUTES = "extra_duration_minutes"
        private const val WINDOW_TOLERANCE_MS = 2 * 60_000L
    }
}
