package com.nguyenminhson.yoheoha.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.nguyenminhson.yoheoha.data.session.SessionManager

class TaskReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        if (intent == null) return
        val sessionManager = SessionManager(context.applicationContext)
        if (!sessionManager.isLoggedIn() || !sessionManager.isNotificationsEnabled()) {
            return
        }

        val taskId = intent.getStringExtra(AlarmTaskReminderScheduler.EXTRA_TASK_ID) ?: return
        val notificationId = intent.getIntExtra(
            AlarmTaskReminderScheduler.EXTRA_NOTIFICATION_ID,
            taskId.hashCode()
        )
        val kindRaw = intent.getStringExtra(AlarmTaskReminderScheduler.EXTRA_KIND)
        val kind = runCatching { ReminderKind.valueOf(kindRaw ?: "") }
            .getOrDefault(ReminderKind.MAIN_TASK)
        val title = intent.getStringExtra(AlarmTaskReminderScheduler.EXTRA_TITLE) ?: "Nhiệm vụ"
        val startTime = intent.getStringExtra(AlarmTaskReminderScheduler.EXTRA_START_TIME) ?: ""
        val endTime = intent.getStringExtra(AlarmTaskReminderScheduler.EXTRA_END_TIME) ?: ""
        val tip = intent.getStringExtra(AlarmTaskReminderScheduler.EXTRA_TIP)
        val basePoints = intent.getIntExtra(AlarmTaskReminderScheduler.EXTRA_BASE_POINTS, 10)
        val durationMinutes = intent.getIntExtra(AlarmTaskReminderScheduler.EXTRA_DURATION_MINUTES, 15)

        if (kind == ReminderKind.MINI_EVENT) {
            if (sessionManager.hasNotifiedMiniEvent(taskId)) return
            sessionManager.markMiniEventNotified(taskId)
            TaskNotificationHelper.showMiniEventNotification(
                context = context.applicationContext,
                notificationId = notificationId,
                title = title,
                durationMinutes = durationMinutes,
                basePoints = basePoints,
                tip = tip
            )
        } else {
            TaskNotificationHelper.showMainTaskNotification(
                context = context.applicationContext,
                notificationId = notificationId,
                title = title,
                startTime = startTime,
                endTime = endTime,
                tip = tip
            )
        }
    }
}
