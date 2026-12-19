package com.nguyenminhson.yoheoha.data.repository

import com.nguyenminhson.yoheoha.data.local.AppDatabase
import com.nguyenminhson.yoheoha.data.local.entity.DailyProgressEntity
import com.nguyenminhson.yoheoha.data.local.entity.QuantitativeEntity
import com.nguyenminhson.yoheoha.data.local.entity.TaskEntity
import com.nguyenminhson.yoheoha.data.model.*
import com.nguyenminhson.yoheoha.data.remote.ApiErrorParser
import com.nguyenminhson.yoheoha.data.remote.YoheOhaApiService
import com.nguyenminhson.yoheoha.data.session.SessionManager
import com.nguyenminhson.yoheoha.util.TimeUtils
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.withContext
import java.util.UUID

class YoheOhaRepository(
    private val apiService: YoheOhaApiService,
    private val db: AppDatabase,
    private val sessionManager: SessionManager,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : AuthRepository, ProfileRepository, DashboardRepository, SettingsRepository {

    private val taskDao = db.taskDao()
    private val quantDao = db.quantitativeDao()
    private val progressDao = db.dailyProgressDao()

    override val sessionExpiredEvents: SharedFlow<Unit>
        get() = SessionManager.sessionExpiredEvents

    override fun getTodayString(): String = TimeUtils.getEffectiveDate()
    private fun getIsoTimestampNow(): String = TimeUtils.getIsoUtcNow()

    override fun isLoggedIn(): Boolean = sessionManager.isLoggedIn()
    override fun getUserNickname(): String = sessionManager.getUserNickname() ?: "Bạn"
    override fun getUserEmail(): String = sessionManager.getUserEmail().orEmpty()

    override fun isOnboardingCompleted(): Boolean = sessionManager.isOnboardingCompleted()
    override fun setOnboardingCompleted(completed: Boolean) = sessionManager.setOnboardingCompleted(completed)

    override fun isNotificationsEnabled(): Boolean = sessionManager.isNotificationsEnabled()
    override fun setNotificationsEnabled(enabled: Boolean) = sessionManager.setNotificationsEnabled(enabled)

    // --- Local DB Flows (Offline-First) ---
    override fun getLocalTasks(date: String): Flow<List<TaskEntity>> =
        taskDao.getTasksForDate(date)

    override fun getLocalMiniEvents(date: String): Flow<List<TaskEntity>> =
        taskDao.getMiniEventsForDate(date)

    override fun getLocalQuantitative(date: String): Flow<List<QuantitativeEntity>> =
        quantDao.getQuantitativeTasksForDate(date)

    override fun getLocalProgress(date: String): Flow<DailyProgressEntity?> =
        progressDao.getProgressForDate(date)

    // --- Authentication ---
    override suspend fun register(request: RegisterRequest): Result<AuthResponse> = withContext(ioDispatcher) {
        try {
            val response = apiService.register(request)
            if (response.isSuccessful && response.body() != null) {
                val body = response.body()!!
                sessionManager.saveAuthToken(body.accessToken)
                sessionManager.saveUser(body.user.id, body.user.email, body.user.nickname)
                Result.success(body)
            } else {
                Result.failure(Exception(ApiErrorParser.parse(response, "Đăng ký không thành công")))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun login(request: LoginRequest): Result<AuthResponse> = withContext(ioDispatcher) {
        try {
            val response = apiService.login(request)
            if (response.isSuccessful && response.body() != null) {
                val body = response.body()!!
                sessionManager.saveAuthToken(body.accessToken)
                sessionManager.saveUser(body.user.id, body.user.email, body.user.nickname)
                Result.success(body)
            } else {
                Result.failure(Exception(ApiErrorParser.parse(response, "Đăng nhập thất bại")))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun logout() = withContext(ioDispatcher) {
        sessionManager.clearSession()
        db.clearAllTables()
    }

    // --- Profile & Onboarding ---
    override suspend fun getProfile(): Result<ProfileDto?> = withContext(ioDispatcher) {
        try {
            val response = apiService.getProfile()
            if (response.isSuccessful) {
                val profile = response.body()?.getResolvedProfile()
                if (profile != null) {
                    sessionManager.setOnboardingCompleted(true)
                }
                Result.success(profile)
            } else {
                Result.failure(Exception(ApiErrorParser.parse(response, "Không lấy được hồ sơ cá nhân")))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun saveProfile(request: ProfileRequest): Result<ProfileDto> = withContext(ioDispatcher) {
        try {
            val response = apiService.upsertProfile(request)
            val profile = response.body()?.getResolvedProfile()
            if (response.isSuccessful && profile != null) {
                sessionManager.setOnboardingCompleted(true)
                Result.success(profile)
            } else {
                Result.failure(Exception(ApiErrorParser.parse(response, "Lưu hồ sơ thất bại")))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // --- Dashboard & Sync ---
    override suspend fun fetchTodayDashboard(): Result<DashboardResponse> = withContext(ioDispatcher) {
        try {
            val response = apiService.getTodayDashboard()
            if (response.isSuccessful && response.body() != null) {
                val data = response.body()!!
                val today = data.date

                // Cache to Room DB
                val mainTaskEntities = data.mainTasks.map { TaskEntity.fromDto(it) }
                val miniEventEntities = data.miniEvents.map { TaskEntity.fromDto(it) }
                taskDao.insertOrUpdateTasks(mainTaskEntities + miniEventEntities)

                val quantEntities = data.quantitativeTasks.map { QuantitativeEntity.fromDto(it) }
                quantDao.insertOrUpdateTasks(quantEntities)

                val progressEntity = DailyProgressEntity.fromDto(today, data.progress)
                progressDao.insertOrUpdateProgress(progressEntity)

                pruneLocalCacheOlderThan(today)

                Result.success(data)
            } else {
                Result.failure(Exception(ApiErrorParser.parse(response, "Không tải được dữ liệu hôm nay")))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getWeeklyPlan(): Result<WeeklyPlanResponse> = withContext(ioDispatcher) {
        try {
            val response = apiService.getWeeklyPlan()
            if (response.isSuccessful && response.body() != null) {
                Result.success(response.body()!!)
            } else {
                Result.failure(Exception(ApiErrorParser.parse(response, "Không tải được lịch trình 7 ngày")))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getWeeklyStats(): Result<WeeklyStatsResponse> = withContext(ioDispatcher) {
        try {
            val response = apiService.getWeeklyStats()
            if (response.isSuccessful && response.body() != null) {
                Result.success(response.body()!!)
            } else {
                Result.failure(Exception(ApiErrorParser.parse(response, "Không tải được thống kê kỷ luật tuần")))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun checkMainTask(taskId: String): Result<CheckTaskResponse> = withContext(ioDispatcher) {
        try {
            val req = CheckTaskRequest(
                clientTime = getIsoTimestampNow(),
                clientEventId = UUID.randomUUID().toString()
            )
            val response = apiService.checkTask(taskId, req)
            if (response.isSuccessful && response.body() != null) {
                val data = response.body()!!
                taskDao.insertOrUpdateTask(TaskEntity.fromDto(data.task))
                data.spawnedMiniEvent?.let { spawned ->
                    taskDao.insertOrUpdateTask(TaskEntity.fromDto(spawned))
                }
                data.updatedProgress?.let { progress ->
                    val progressDate = data.task.taskDate.ifBlank { getTodayString() }
                    progressDao.insertOrUpdateProgress(DailyProgressEntity.fromDto(progressDate, progress))
                }
                Result.success(data)
            } else {
                Result.failure(Exception(ApiErrorParser.parse(response, "Check nhiệm vụ thất bại")))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun incrementQuantitative(taskId: String, amount: Int?): Result<IncrementQuantitativeResponse> = withContext(ioDispatcher) {
        try {
            val req = IncrementQuantitativeRequest(
                amount = amount,
                clientEventId = UUID.randomUUID().toString()
            )
            val response = apiService.incrementQuantitative(taskId, req)
            if (response.isSuccessful && response.body() != null) {
                val data = response.body()!!
                quantDao.insertOrUpdateTask(QuantitativeEntity.fromDto(data.task))
                data.updatedProgress?.let { progress ->
                    val progressDate = data.task.taskDate.ifBlank { getTodayString() }
                    progressDao.insertOrUpdateProgress(DailyProgressEntity.fromDto(progressDate, progress))
                }
                Result.success(data)
            } else {
                Result.failure(Exception(ApiErrorParser.parse(response, "Cập nhật định lượng thất bại")))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun completeMiniEvent(eventId: String): Result<CompleteMiniEventResponse> = withContext(ioDispatcher) {
        try {
            val req = CompleteMiniEventRequest(
                clientTime = getIsoTimestampNow(),
                clientEventId = UUID.randomUUID().toString()
            )
            val response = apiService.completeMiniEvent(eventId, req)
            if (response.isSuccessful && response.body() != null) {
                val data = response.body()!!
                taskDao.insertOrUpdateTask(TaskEntity.fromDto(data.task))
                data.spawnedMiniEvent?.let { spawned ->
                    taskDao.insertOrUpdateTask(TaskEntity.fromDto(spawned))
                }
                data.updatedProgress?.let { progress ->
                    val progressDate = data.task.taskDate.ifBlank { getTodayString() }
                    progressDao.insertOrUpdateProgress(DailyProgressEntity.fromDto(progressDate, progress))
                }
                Result.success(data)
            } else {
                Result.failure(Exception(ApiErrorParser.parse(response, "Hoàn thành mini event thất bại")))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private suspend fun pruneLocalCacheOlderThan(referenceDateStr: String, retentionDays: Int = 14) {
        try {
            val cutoffDate = TimeUtils.minusDays(referenceDateStr, retentionDays.toLong()) ?: return
            taskDao.pruneOldTasks(cutoffDate)
            quantDao.pruneOldTasks(cutoffDate)
            progressDao.pruneOldProgress(cutoffDate)
        } catch (_: Exception) {
            // Non-fatal cache pruning failure should not break dashboard sync
        }
    }
}
