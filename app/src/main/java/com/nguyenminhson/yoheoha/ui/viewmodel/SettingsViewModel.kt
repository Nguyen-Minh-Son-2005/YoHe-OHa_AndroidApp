package com.nguyenminhson.yoheoha.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.nguyenminhson.yoheoha.data.local.dao.TaskDao
import com.nguyenminhson.yoheoha.data.repository.SettingsRepository
import com.nguyenminhson.yoheoha.data.session.SessionManager
import com.nguyenminhson.yoheoha.di.AppContainer
import com.nguyenminhson.yoheoha.notification.ReminderScheduler
import com.nguyenminhson.yoheoha.util.TimeUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val settingsRepository: SettingsRepository,
    private val reminderScheduler: ReminderScheduler? = null,
    private val taskDao: TaskDao? = null,
    private val sessionManager: SessionManager? = null
) : ViewModel() {

    private val _notificationsEnabled = MutableStateFlow(settingsRepository.isNotificationsEnabled())
    val notificationsEnabled: StateFlow<Boolean> = _notificationsEnabled.asStateFlow()

    fun hasAskedNotificationPermission(): Boolean {
        return sessionManager?.hasAskedNotificationPermission() ?: true
    }

    fun markNotificationPermissionAsked() {
        sessionManager?.setAskedNotificationPermission(true)
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        settingsRepository.setNotificationsEnabled(enabled)
        _notificationsEnabled.value = enabled

        if (!enabled) {
            reminderScheduler?.cancelAll()
        } else {
            rescheduleTodayFromCache()
        }
    }

    fun rescheduleTodayFromCache() {
        val scheduler = reminderScheduler ?: return
        val dao = taskDao ?: return
        viewModelScope.launch {
            val today = TimeUtils.getEffectiveDate()
            val cached = dao.getAllTasksForDateOnce(today).map { it.toDto() }
            val mainTasks = cached.filter { it.taskType != "MINI_EVENT" }
            val miniEvents = cached.filter { it.taskType == "MINI_EVENT" }
            scheduler.syncDailyReminders(mainTasks, miniEvents)
        }
    }

    companion object {
        fun provideFactory(container: AppContainer): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return SettingsViewModel(
                        settingsRepository = container.settingsRepository,
                        reminderScheduler = container.reminderScheduler,
                        taskDao = container.database.taskDao(),
                        sessionManager = container.sessionManager
                    ) as T
                }
            }
    }
}
