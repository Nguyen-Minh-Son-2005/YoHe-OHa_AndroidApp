package com.nguyenminhson.yoheoha.data.repository

import com.nguyenminhson.yoheoha.data.local.entity.DailyProgressEntity
import com.nguyenminhson.yoheoha.data.local.entity.QuantitativeEntity
import com.nguyenminhson.yoheoha.data.local.entity.TaskEntity
import com.nguyenminhson.yoheoha.data.model.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharedFlow

interface AuthRepository {
    val sessionExpiredEvents: SharedFlow<Unit>

    suspend fun register(request: RegisterRequest): Result<AuthResponse>
    suspend fun login(request: LoginRequest): Result<AuthResponse>
    suspend fun logout()

    fun isLoggedIn(): Boolean
    fun getUserNickname(): String
    fun getUserEmail(): String
}

interface ProfileRepository {
    suspend fun getProfile(): Result<ProfileDto?>
    suspend fun saveProfile(request: ProfileRequest): Result<ProfileDto>

    fun isOnboardingCompleted(): Boolean
    fun setOnboardingCompleted(completed: Boolean)
}

interface DashboardRepository {
    fun getTodayString(): String

    fun getLocalTasks(date: String = getTodayString()): Flow<List<TaskEntity>>
    fun getLocalMiniEvents(date: String = getTodayString()): Flow<List<TaskEntity>>
    fun getLocalQuantitative(date: String = getTodayString()): Flow<List<QuantitativeEntity>>
    fun getLocalProgress(date: String = getTodayString()): Flow<DailyProgressEntity?>

    suspend fun fetchTodayDashboard(): Result<DashboardResponse>
    suspend fun getWeeklyPlan(): Result<WeeklyPlanResponse>
    suspend fun getWeeklyStats(): Result<WeeklyStatsResponse>
    suspend fun checkMainTask(taskId: String): Result<CheckTaskResponse>
    suspend fun incrementQuantitative(taskId: String, amount: Int? = null): Result<IncrementQuantitativeResponse>
    suspend fun completeMiniEvent(eventId: String): Result<CompleteMiniEventResponse>
}

interface SettingsRepository {
    fun isNotificationsEnabled(): Boolean
    fun setNotificationsEnabled(enabled: Boolean)
}
