package com.nguyenminhson.yoheoha.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.nguyenminhson.yoheoha.data.local.AppDatabase
import com.nguyenminhson.yoheoha.data.session.SessionManager
import com.nguyenminhson.yoheoha.util.TimeUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootCompletedReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED && action != Intent.ACTION_MY_PACKAGE_REPLACED) {
            return
        }

        val appContext = context.applicationContext
        val sessionManager = SessionManager(appContext)
        if (!sessionManager.isLoggedIn() || !sessionManager.isNotificationsEnabled()) {
            return
        }

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val today = TimeUtils.getEffectiveDate()
                val cachedTasks = AppDatabase.getDatabase(appContext)
                    .taskDao()
                    .getAllTasksForDateOnce(today)
                    .map { it.toDto() }

                val mainTasks = cachedTasks.filter { it.taskType != "MINI_EVENT" }
                val miniEvents = cachedTasks.filter { it.taskType == "MINI_EVENT" }
                AlarmTaskReminderScheduler(appContext, sessionManager)
                    .syncDailyReminders(mainTasks, miniEvents)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
