package com.nguyenminhson.yoheoha.ui.viewmodel

import com.nguyenminhson.yoheoha.data.local.entity.DailyProgressEntity
import com.nguyenminhson.yoheoha.data.local.entity.QuantitativeEntity
import com.nguyenminhson.yoheoha.data.local.entity.TaskEntity
import com.nguyenminhson.yoheoha.data.model.*
import com.nguyenminhson.yoheoha.data.repository.DashboardRepository
import com.nguyenminhson.yoheoha.notification.ReminderScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import org.junit.Assert.*
import org.junit.Test

class DashboardViewModelTest {

    private class FakeReminderScheduler : ReminderScheduler {
        var syncCallCount = 0
        val cancelledTaskIds = mutableListOf<String>()
        val notifiedMiniEventIds = mutableListOf<String>()
        var cancelAllCount = 0

        override fun syncDailyReminders(
            mainTasks: List<MainTaskDto>,
            miniEvents: List<MainTaskDto>,
            dayBoundaryTime: String
        ) {
            syncCallCount++
        }

        override fun notifyImmediateMiniEventIfNew(miniEvent: MainTaskDto?) {
            if (miniEvent != null && miniEvent.id.isNotBlank()) {
                notifiedMiniEventIds.add(miniEvent.id)
            }
        }

        override fun cancelForTask(taskId: String) {
            cancelledTaskIds.add(taskId)
        }

        override fun cancelAll() {
            cancelAllCount++
        }
    }

    private class FakeDashboardRepository(
        var dashboardResult: Result<DashboardResponse> = Result.success(DashboardResponse()),
        var weeklyStatsResult: Result<WeeklyStatsResponse> = Result.success(WeeklyStatsResponse()),
        var incrementHandler: (String, Int?) -> Result<IncrementQuantitativeResponse> = { _, _ ->
            Result.failure(UnsupportedOperationException("Not configured"))
        },
        var checkTaskResult: Result<CheckTaskResponse> = Result.failure(Exception("Check-in error"))
    ) : DashboardRepository {
        var incrementCallCount = 0
        var checkTaskCallCount = 0

        override fun getTodayString(): String = "2026-12-14"
        override fun getLocalTasks(date: String): Flow<List<TaskEntity>> = emptyFlow()
        override fun getLocalMiniEvents(date: String): Flow<List<TaskEntity>> = emptyFlow()
        override fun getLocalQuantitative(date: String): Flow<List<QuantitativeEntity>> = emptyFlow()
        override fun getLocalProgress(date: String): Flow<DailyProgressEntity?> = emptyFlow()

        override suspend fun fetchTodayDashboard(): Result<DashboardResponse> = dashboardResult
        override suspend fun getWeeklyPlan(): Result<WeeklyPlanResponse> =
            Result.failure(UnsupportedOperationException())
        override suspend fun getWeeklyStats(): Result<WeeklyStatsResponse> = weeklyStatsResult

        override suspend fun checkMainTask(taskId: String): Result<CheckTaskResponse> {
            checkTaskCallCount++
            return checkTaskResult
        }

        override suspend fun incrementQuantitative(
            taskId: String,
            amount: Int?
        ): Result<IncrementQuantitativeResponse> {
            incrementCallCount++
            return incrementHandler(taskId, amount)
        }

        override suspend fun completeMiniEvent(eventId: String): Result<CompleteMiniEventResponse> =
            Result.failure(UnsupportedOperationException())
    }

    private fun sampleProfile(): ProfileDto = ProfileDto(
        id = "p1",
        userId = "u1",
        age = 21,
        birthDate = "2005-04-07",
        gender = "MALE",
        heightCm = 172f,
        weightKg = 42f,
        activityLevel = "SEDENTARY",
        wakeTime = "06:30",
        sleepTime = "23:00",
        workStartTime = "08:00",
        workEndTime = "17:00",
        bmi = 14.2f,
        bmiCategory = "UNDERWEIGHT",
        bmr = 1395f,
        tdee = 1674f,
        targetCalories = 2024,
        waterTargetMl = 1500,
        stepTarget = 6000
    )

    private fun buildVm(
        repo: FakeDashboardRepository,
        clock: () -> Long = { 1000L },
        scheduler: ReminderScheduler? = null
    ): DashboardViewModel {
        return DashboardViewModel(
            dashboardRepository = repo,
            elapsedRealtimeProvider = clock,
            customScope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined),
            autoLoadOnInit = false,
            reminderScheduler = scheduler
        )
    }

    @Test
    fun drinkWater_blocksExceedingPersonalizedMaxAndShowsWarningDialog() {
        val waterTask = QuantitativeTaskDto(
            id = "qw-1",
            taskType = "WATER",
            currentValue = 2400,
            targetValue = 1500,
            unit = "ml",
            stepIncrement = 200,
            softWarningThreshold = 2000,
            maxSafeLimit = 2400
        )
        val repo = FakeDashboardRepository(
            dashboardResult = Result.success(
                DashboardResponse(quantitativeTasks = listOf(waterTask))
            )
        )
        val vm = buildVm(repo)
        vm.syncHealthSafetyLimits(sampleProfile())
        vm.loadDashboard()

        vm.drinkWater(200)

        assertEquals(0, repo.incrementCallCount)
        val alert = vm.dashboardUiState.value.alertDialog
        assertNotNull(alert)
        assertEquals(DashboardAlertSeverity.WARNING, alert?.severity)
        assertTrue(alert?.title?.contains("uống quá nhiều nước") == true)
        assertTrue(alert?.message?.contains("2400 ml") == true)
    }

    @Test
    fun addSteps_allowsLooserLimitAndShowsRestWarningDialogWhenTooHigh() {
        val stepsTask = QuantitativeTaskDto(
            id = "qs-1",
            taskType = "STEPS",
            currentValue = 9500,
            targetValue = 6000,
            unit = "steps",
            stepIncrement = 500,
            softWarningThreshold = 10000,
            maxSafeLimit = 16000
        )
        val updatedTask = stepsTask.copy(currentValue = 10000)
        val repo = FakeDashboardRepository(
            dashboardResult = Result.success(
                DashboardResponse(quantitativeTasks = listOf(stepsTask))
            ),
            incrementHandler = { _, _ ->
                Result.success(
                    IncrementQuantitativeResponse(
                        message = "Đã ghi nhận +500 steps",
                        task = updatedTask,
                        warningCode = "STEPS_REST_RECOMMENDED",
                        warningTitle = "Cảnh báo vận động cao — Nên nghỉ ngơi",
                        warningMessage = "Bạn đã đi 10000 bước hôm nay, nên nghỉ ngơi!"
                    )
                )
            }
        )
        val vm = buildVm(repo)
        vm.syncHealthSafetyLimits(sampleProfile())
        vm.loadDashboard()

        vm.addSteps(500)

        assertEquals(1, repo.incrementCallCount)
        assertEquals(10000, vm.dashboardUiState.value.stepsTask?.currentValue)
        val alert = vm.dashboardUiState.value.alertDialog
        assertNotNull(alert)
        assertEquals(DashboardAlertSeverity.WARNING, alert?.severity)
        assertTrue(alert?.message?.contains("nghỉ ngơi") == true)

        vm.dismissAlertDialog()
        assertNull(vm.dashboardUiState.value.alertDialog)
    }

    @Test
    fun rapidSpamClicks_triggersTooManyOperationsErrorDialog() {
        var nowMs = 1000L
        val waterTask = QuantitativeTaskDto(
            id = "qw-2",
            taskType = "WATER",
            currentValue = 0,
            targetValue = 1500,
            unit = "ml",
            stepIncrement = 200,
            maxSafeLimit = 2400
        )
        val repo = FakeDashboardRepository(
            dashboardResult = Result.success(
                DashboardResponse(quantitativeTasks = listOf(waterTask))
            ),
            incrementHandler = { _, amount ->
                Result.success(
                    IncrementQuantitativeResponse(
                        message = "Đã ghi nhận +$amount ml",
                        task = waterTask.copy(currentValue = (amount ?: 200))
                    )
                )
            }
        )
        val vm = buildVm(repo, clock = { nowMs })
        vm.loadDashboard()

        // 3 taps inside 2.5s window succeed
        vm.drinkWater(200)
        nowMs += 300L
        vm.drinkWater(200)
        nowMs += 300L
        vm.drinkWater(200)
        assertEquals(3, repo.incrementCallCount)
        assertNull(vm.dashboardUiState.value.alertDialog)

        // 4th tap inside window is blocked by spam guard and opens Error Form
        nowMs += 300L
        vm.drinkWater(200)
        assertEquals(3, repo.incrementCallCount)
        val alert = vm.dashboardUiState.value.alertDialog
        assertNotNull(alert)
        assertEquals(DashboardAlertSeverity.ERROR, alert?.severity)
        assertEquals("Thao tác quá nhiều", alert?.title)

        // Advancing time past window restores normal operation after dismissing dialog
        vm.dismissAlertDialog()
        nowMs += DashboardViewModel.SPAM_WINDOW_MS + 100L
        vm.drinkWater(200)
        assertEquals(4, repo.incrementCallCount)
    }

    @Test
    fun actionError_populatesAlertDialogForm() {
        val repo = FakeDashboardRepository(
            checkTaskResult = Result.failure(Exception("Chưa đến thời gian thực hiện nhiệm vụ này"))
        )
        val vm = buildVm(repo)

        vm.checkTask("task-1")

        assertEquals(1, repo.checkTaskCallCount)
        val alert = vm.dashboardUiState.value.alertDialog
        assertNotNull(alert)
        assertEquals("Không thể check-in nhiệm vụ", alert?.title)
        assertEquals("Chưa đến thời gian thực hiện nhiệm vụ này", alert?.message)
    }

    @Test
    fun loadWeeklyStats_andCheckTaskSpawnedMiniEvent_updateStateAndTriggerNotifications() {
        val scheduler = FakeReminderScheduler()
        val spawned = MainTaskDto(
            id = "mini-spawned",
            taskName = "Hít thở hộp 4 nhịp",
            taskType = "MINI_EVENT",
            status = "ONGOING",
            durationMinutes = 15,
            remainingSeconds = 900
        )
        val repo = FakeDashboardRepository(
            weeklyStatsResult = Result.success(
                WeeklyStatsResponse(
                    weekStartDate = "2026-12-14",
                    weekEndDate = "2026-12-20",
                    currentStreak = 3,
                    averageCompletionRate = 82.5f,
                    onTimeCheckInRate = 75,
                    totalMainChecksInWeek = 8,
                    averageWaterMl = 1900,
                    averageSteps = 7500,
                    activeDaysCount = 5
                )
            ),
            checkTaskResult = Result.success(
                CheckTaskResponse(
                    message = "Hoàn thành!",
                    pointsAwarded = 20,
                    task = MainTaskDto(id = "task-lunch", taskName = "Bữa trưa", status = "COMPLETED"),
                    spawnedMiniEvent = spawned
                )
            )
        )
        val vm = buildVm(repo, scheduler = scheduler)
        vm.loadDashboard()
        assertEquals(1, scheduler.syncCallCount)

        vm.loadWeeklyStats()
        assertEquals(3, vm.dashboardUiState.value.weeklyStats?.currentStreak)
        assertEquals(82.5f, vm.dashboardUiState.value.weeklyStats?.averageCompletionRate ?: 0f, 0.01f)

        vm.checkTask("task-lunch")
        assertTrue("task-lunch" in scheduler.cancelledTaskIds)
        assertTrue("mini-spawned" in scheduler.notifiedMiniEventIds)
        assertEquals("mini-spawned", vm.dashboardUiState.value.activeMiniEvent?.id)
    }
}
