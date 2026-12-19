package com.nguyenminhson.yoheoha.di

import android.content.Context
import com.nguyenminhson.yoheoha.data.local.AppDatabase
import com.nguyenminhson.yoheoha.data.remote.NetworkModule
import com.nguyenminhson.yoheoha.data.repository.AuthRepository
import com.nguyenminhson.yoheoha.data.repository.DashboardRepository
import com.nguyenminhson.yoheoha.data.repository.ProfileRepository
import com.nguyenminhson.yoheoha.data.repository.SettingsRepository
import com.nguyenminhson.yoheoha.data.repository.YoheOhaRepository
import com.nguyenminhson.yoheoha.data.session.SessionManager
import com.nguyenminhson.yoheoha.notification.AlarmTaskReminderScheduler
import com.nguyenminhson.yoheoha.notification.ReminderScheduler

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val sessionManager: SessionManager by lazy { SessionManager(appContext) }
    val database: AppDatabase by lazy { AppDatabase.getDatabase(appContext) }
    val apiService by lazy { NetworkModule.getApiService(appContext, sessionManager) }

    val repository: YoheOhaRepository by lazy {
        YoheOhaRepository(
            apiService = apiService,
            db = database,
            sessionManager = sessionManager
        )
    }

    val authRepository: AuthRepository get() = repository
    val profileRepository: ProfileRepository get() = repository
    val dashboardRepository: DashboardRepository get() = repository
    val settingsRepository: SettingsRepository get() = repository
    val reminderScheduler: ReminderScheduler by lazy {
        AlarmTaskReminderScheduler(appContext, sessionManager)
    }
}
