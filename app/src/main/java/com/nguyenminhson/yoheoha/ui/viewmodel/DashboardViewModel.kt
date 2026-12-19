package com.nguyenminhson.yoheoha.ui.viewmodel

import android.os.SystemClock
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.nguyenminhson.yoheoha.data.model.MainTaskDto
import com.nguyenminhson.yoheoha.data.model.ProfileDto
import com.nguyenminhson.yoheoha.data.model.ProgressDto
import com.nguyenminhson.yoheoha.data.model.QuantitativeTaskDto
import com.nguyenminhson.yoheoha.data.model.WeeklyPlanResponse
import com.nguyenminhson.yoheoha.data.model.WeeklyStatsResponse
import com.nguyenminhson.yoheoha.data.remote.ApiErrorParser
import com.nguyenminhson.yoheoha.data.repository.DashboardRepository
import com.nguyenminhson.yoheoha.di.AppContainer
import com.nguyenminhson.yoheoha.notification.ReminderScheduler
import com.nguyenminhson.yoheoha.ui.util.ValidationUtils
import com.nguyenminhson.yoheoha.util.TimeUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class DashboardAlertSeverity {
    ERROR,
    WARNING
}

data class DashboardAlertState(
    val title: String,
    val message: String,
    val detailNote: String? = null,
    val severity: DashboardAlertSeverity = DashboardAlertSeverity.ERROR
)

data class DashboardUiState(
    val isLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val errorMessage: String? = null,
    val snackbarMessage: String? = null,
    val alertDialog: DashboardAlertState? = null,
    val safetyLimits: ValidationUtils.QuantitativeSafetyLimits =
        ValidationUtils.calculateQuantitativeSafetyLimits(null),
    val greeting: String = "Xin chào!",
    val messageContent: String = "Chúc bạn một ngày tràn đầy năng lượng và tích cực!",
    val progressRate: Float = 0f,
    val totalPointsEarned: Int = 0,
    val totalMaxPoints: Int = 0,
    val vaultPoints: Int = 0,
    val isVaultUnlocked: Boolean = false,
    val justUnlockedVault: Boolean = false,
    val mainTasks: List<MainTaskDto> = emptyList(),
    val waterTask: QuantitativeTaskDto? = null,
    val stepsTask: QuantitativeTaskDto? = null,
    val activeMiniEvent: MainTaskDto? = null,
    val miniEventRemainingSeconds: Int = 0,
    val scheduleWarnings: List<String> = emptyList(),
    val isWeekendSchedule: Boolean = false,
    val weeklyPlan: WeeklyPlanResponse? = null,
    val isWeeklyPlanLoading: Boolean = false,
    val weeklyPlanError: String? = null,
    val weeklyStats: WeeklyStatsResponse? = null,
    val isWeeklyStatsLoading: Boolean = false,
    val weeklyStatsError: String? = null
)

class DashboardViewModel(
    private val dashboardRepository: DashboardRepository,
    private val elapsedRealtimeProvider: () -> Long = { SystemClock.elapsedRealtime() },
    private val customScope: CoroutineScope? = null,
    autoLoadOnInit: Boolean = true,
    private val reminderScheduler: ReminderScheduler? = null
) : ViewModel() {

    private val scope: CoroutineScope
        get() = customScope ?: viewModelScope

    private val _dashboardUiState = MutableStateFlow(DashboardUiState())
    val dashboardUiState: StateFlow<DashboardUiState> = _dashboardUiState.asStateFlow()

    private var miniEventTimerJob: Job? = null
    private var currentProfile: ProfileDto? = null
    private val recentActionTimestamps = ArrayDeque<Long>()
    private val inFlightActionKeys = mutableSetOf<String>()

    init {
        if (autoLoadOnInit) {
            loadDashboard()
        }
    }

    fun syncHealthSafetyLimits(profile: ProfileDto?) {
        currentProfile = profile
        _dashboardUiState.update { state ->
            state.copy(
                safetyLimits = resolveSafetyLimits(
                    profile = profile,
                    waterTask = state.waterTask,
                    stepsTask = state.stepsTask
                )
            )
        }
    }

    private fun resolveSafetyLimits(
        profile: ProfileDto?,
        waterTask: QuantitativeTaskDto?,
        stepsTask: QuantitativeTaskDto?
    ): ValidationUtils.QuantitativeSafetyLimits {
        val computed = ValidationUtils.calculateQuantitativeSafetyLimits(
            profile = profile,
            fallbackWaterTarget = waterTask?.targetValue,
            fallbackStepsTarget = stepsTask?.targetValue
        )
        return ValidationUtils.QuantitativeSafetyLimits(
            waterMaxMl = waterTask?.maxSafeLimit ?: computed.waterMaxMl,
            waterWarningThresholdMl = waterTask?.softWarningThreshold ?: computed.waterWarningThresholdMl,
            stepsRestWarningThreshold = stepsTask?.softWarningThreshold ?: computed.stepsRestWarningThreshold,
            stepsHardMax = stepsTask?.maxSafeLimit ?: computed.stepsHardMax
        )
    }

    private fun checkAndEnterAction(actionKey: String): Boolean {
        val now = elapsedRealtimeProvider()
        while (recentActionTimestamps.isNotEmpty() && now - recentActionTimestamps.first() > SPAM_WINDOW_MS) {
            recentActionTimestamps.removeFirst()
        }

        if (actionKey in inFlightActionKeys) {
            recentActionTimestamps.addLast(now)
            _dashboardUiState.update {
                it.copy(
                    alertDialog = DashboardAlertState(
                        title = "Thao tác quá nhiều",
                        message = "Thao tác trước vẫn đang được xử lý. Vui lòng đợi một chút rồi thử lại.",
                        detailNote = "Hệ thống chặn gửi trùng lặp liên tiếp để bảo vệ dữ liệu của bạn.",
                        severity = DashboardAlertSeverity.ERROR
                    )
                )
            }
            return false
        }

        if (recentActionTimestamps.size >= MAX_ACTIONS_IN_WINDOW) {
            _dashboardUiState.update {
                it.copy(
                    alertDialog = DashboardAlertState(
                        title = "Thao tác quá nhiều",
                        message = ApiErrorParser.TOO_MANY_REQUESTS_MESSAGE,
                        detailNote = "Tối đa $MAX_ACTIONS_IN_WINDOW thao tác trong mỗi ${SPAM_WINDOW_MS / 1000.0} giây.",
                        severity = DashboardAlertSeverity.ERROR
                    )
                )
            }
            return false
        }

        recentActionTimestamps.addLast(now)
        inFlightActionKeys.add(actionKey)
        return true
    }

    private fun buildErrorAlertState(
        rawMessage: String,
        defaultTitle: String,
        detailNote: String? = null
    ): DashboardAlertState {
        val isSpam = rawMessage.contains("Thao tác quá nhiều", ignoreCase = true) ||
            rawMessage.contains("quá nhanh", ignoreCase = true) ||
            rawMessage.contains("Too Many Requests", ignoreCase = true)
        val isWaterWarning = rawMessage.contains("nước an toàn tối đa", ignoreCase = true) ||
            rawMessage.contains("loãng natri", ignoreCase = true)
        val isStepsWarning = rawMessage.contains("nghỉ ngơi", ignoreCase = true) ||
            rawMessage.contains("quá sức", ignoreCase = true)

        return when {
            isSpam -> DashboardAlertState(
                title = "Thao tác quá nhiều",
                message = rawMessage,
                detailNote = detailNote ?: "Vui lòng đợi vài giây trước khi tiếp tục.",
                severity = DashboardAlertSeverity.ERROR
            )
            isWaterWarning -> DashboardAlertState(
                title = "Cảnh báo uống quá nhiều nước",
                message = rawMessage,
                detailNote = detailNote,
                severity = DashboardAlertSeverity.WARNING
            )
            isStepsWarning -> DashboardAlertState(
                title = "Cảnh báo vận động quá mức",
                message = rawMessage,
                detailNote = detailNote,
                severity = DashboardAlertSeverity.WARNING
            )
            else -> DashboardAlertState(
                title = defaultTitle,
                message = rawMessage,
                detailNote = detailNote,
                severity = DashboardAlertSeverity.ERROR
            )
        }
    }

    fun loadDashboard(isPullToRefresh: Boolean = false) {
        scope.launch {
            _dashboardUiState.update {
                if (isPullToRefresh) it.copy(isRefreshing = true) else it.copy(isLoading = true)
            }

            val result = dashboardRepository.fetchTodayDashboard()
            result.fold(
                onSuccess = { res ->
                    val water = res.quantitativeTasks.find { it.taskType == "WATER" }
                    val steps = res.quantitativeTasks.find { it.taskType == "STEPS" }
                    val activeEvent = res.miniEvents.firstOrNull {
                        it.status != "COMPLETED" && (it.remainingSeconds ?: 0) > 0
                    }

                    val dayBoundary = res.dayBoundaryTime.ifBlank { "04:30" }
                    val orderedMainTasks = TimeUtils.orderMainTasksForDisplay(
                        tasks = res.mainTasks,
                        dayBoundaryTime = dayBoundary
                    )
                    _dashboardUiState.update {
                        it.copy(
                            isLoading = false,
                            isRefreshing = false,
                            greeting = res.message.greeting,
                            messageContent = res.message.content,
                            progressRate = res.progress.completionRate,
                            totalPointsEarned = res.progress.totalPointsEarned,
                            totalMaxPoints = res.progress.totalMaxPoints,
                            vaultPoints = res.progress.eventVaultPoints,
                            isVaultUnlocked = res.progress.isVaultUnlocked,
                            mainTasks = orderedMainTasks,
                            waterTask = water,
                            stepsTask = steps,
                            safetyLimits = resolveSafetyLimits(currentProfile, water, steps),
                            activeMiniEvent = activeEvent,
                            miniEventRemainingSeconds = activeEvent?.remainingSeconds ?: 0,
                            scheduleWarnings = res.scheduleWarnings,
                            isWeekendSchedule = res.isWeekendSchedule
                        )
                    }

                    startMiniEventCountdown(activeEvent?.remainingSeconds ?: 0)
                    reminderScheduler?.syncDailyReminders(
                        mainTasks = res.mainTasks,
                        miniEvents = res.miniEvents,
                        dayBoundaryTime = dayBoundary
                    )
                    reminderScheduler?.notifyImmediateMiniEventIfNew(activeEvent)
                },
                onFailure = { err ->
                    val msg = err.message ?: "Không tải được dữ liệu hôm nay"
                    _dashboardUiState.update {
                        it.copy(
                            isLoading = false,
                            isRefreshing = false,
                            errorMessage = msg,
                            alertDialog = buildErrorAlertState(
                                rawMessage = msg,
                                defaultTitle = "Không tải được dữ liệu hôm nay"
                            )
                        )
                    }
                }
            )
        }
    }

    fun loadWeeklyPlan() {
        scope.launch {
            _dashboardUiState.update {
                it.copy(isWeeklyPlanLoading = true, weeklyPlanError = null)
            }
            val result = dashboardRepository.getWeeklyPlan()
            result.fold(
                onSuccess = { plan ->
                    _dashboardUiState.update {
                        it.copy(
                            isWeeklyPlanLoading = false,
                            weeklyPlan = plan,
                            weeklyPlanError = null
                        )
                    }
                },
                onFailure = { err ->
                    _dashboardUiState.update {
                        it.copy(
                            isWeeklyPlanLoading = false,
                            weeklyPlanError = err.message ?: "Không tải được lịch trình 7 ngày"
                        )
                    }
                }
            )
        }
    }

    fun loadWeeklyStats() {
        scope.launch {
            _dashboardUiState.update {
                it.copy(isWeeklyStatsLoading = true, weeklyStatsError = null)
            }
            val result = dashboardRepository.getWeeklyStats()
            result.fold(
                onSuccess = { stats ->
                    _dashboardUiState.update {
                        it.copy(
                            isWeeklyStatsLoading = false,
                            weeklyStats = stats,
                            weeklyStatsError = null
                        )
                    }
                },
                onFailure = { err ->
                    _dashboardUiState.update {
                        it.copy(
                            isWeeklyStatsLoading = false,
                            weeklyStatsError = err.message ?: "Không tải được thống kê kỷ luật tuần"
                        )
                    }
                }
            )
        }
    }

    private fun startMiniEventCountdown(initialSeconds: Int) {
        miniEventTimerJob?.cancel()
        if (initialSeconds <= 0) return

        val deadlineMs = elapsedRealtimeProvider() + initialSeconds * 1000L
        miniEventTimerJob = scope.launch {
            while (true) {
                val remaining = ((deadlineMs - elapsedRealtimeProvider() + 999L) / 1000L)
                    .toInt()
                    .coerceAtLeast(0)
                _dashboardUiState.update { it.copy(miniEventRemainingSeconds = remaining) }
                if (remaining <= 0) break
                delay(1000)
            }
            loadDashboard()
        }
    }

    private fun applyProgressUpdate(
        state: DashboardUiState,
        progress: ProgressDto?
    ): DashboardUiState {
        if (progress == null) return state
        return state.copy(
            progressRate = progress.completionRate,
            totalPointsEarned = progress.totalPointsEarned,
            totalMaxPoints = progress.totalMaxPoints,
            vaultPoints = progress.eventVaultPoints,
            isVaultUnlocked = progress.isVaultUnlocked
        )
    }

    fun checkTask(taskId: String) {
        val actionKey = "task:$taskId"
        if (!checkAndEnterAction(actionKey)) return
        scope.launch {
            try {
                val result = dashboardRepository.checkMainTask(taskId)
                result.fold(
                    onSuccess = { res ->
                        val bonusText = if (res.justUnlockedVault) {
                            " 💥 NỔ HŨ QUỸ ĐIỂM! Bạn nhận thêm +${res.vaultPointsReleased} điểm từ Lì xì/Rương!"
                        } else ""
                        val spawnedEvent = res.spawnedMiniEvent
                        val spawnedSeconds = spawnedEvent?.remainingSeconds ?: 0

                        reminderScheduler?.cancelForTask(res.task.id)
                        if (spawnedEvent != null) {
                            reminderScheduler?.notifyImmediateMiniEventIfNew(spawnedEvent)
                        }

                        _dashboardUiState.update { state ->
                            val updatedTasks = state.mainTasks.map { existing ->
                                if (existing.id == res.task.id) res.task else existing
                            }
                            val spawnedText = if (spawnedEvent != null) {
                                " 🎁 Mini Event bất ngờ: ${spawnedEvent.taskName}!"
                            } else ""
                            applyProgressUpdate(state, res.updatedProgress).copy(
                                mainTasks = updatedTasks,
                                snackbarMessage = "${res.message}$bonusText$spawnedText",
                                justUnlockedVault = res.justUnlockedVault,
                                activeMiniEvent = spawnedEvent ?: state.activeMiniEvent,
                                miniEventRemainingSeconds = if (spawnedEvent != null) {
                                    spawnedSeconds
                                } else {
                                    state.miniEventRemainingSeconds
                                }
                            )
                        }
                        if (spawnedEvent != null) {
                            startMiniEventCountdown(spawnedSeconds)
                        }
                        if (_dashboardUiState.value.weeklyStats != null) {
                            loadWeeklyStats()
                        }
                    },
                    onFailure = { err ->
                        val msg = err.message ?: "Không thể check-in lúc này"
                        _dashboardUiState.update {
                            it.copy(
                                alertDialog = buildErrorAlertState(
                                    rawMessage = msg,
                                    defaultTitle = "Không thể check-in nhiệm vụ"
                                )
                            )
                        }
                    }
                )
            } finally {
                inFlightActionKeys.remove(actionKey)
            }
        }
    }

    fun drinkWater(customAmount: Int = 200) {
        val state = _dashboardUiState.value
        val waterTask = state.waterTask
        if (waterTask == null) {
            _dashboardUiState.update {
                it.copy(
                    alertDialog = DashboardAlertState(
                        title = "Chưa có dữ liệu uống nước",
                        message = "Nhiệm vụ uống nước hôm nay chưa sẵn sàng. Vui lòng làm mới trang rồi thử lại.",
                        severity = DashboardAlertSeverity.ERROR
                    )
                )
            }
            return
        }

        val waterLimit = waterTask.maxSafeLimit ?: state.safetyLimits.waterMaxMl
        if (waterTask.currentValue >= waterLimit) {
            _dashboardUiState.update {
                it.copy(
                    alertDialog = DashboardAlertState(
                        title = "Cảnh báo uống quá nhiều nước",
                        message = "Bạn đã đạt giới hạn nước an toàn tối đa hôm nay ($waterLimit ml theo thể trạng của bạn). Uống quá nhiều nước có thể gây loãng natri máu và quá tải thận — hãy ngừng bổ sung thêm hôm nay!",
                        detailNote = "Hiện tại: ${waterTask.currentValue} ml • Giới hạn an toàn: $waterLimit ml/ngày",
                        severity = DashboardAlertSeverity.WARNING
                    )
                )
            }
            return
        }
        if (waterTask.currentValue + customAmount > waterLimit) {
            _dashboardUiState.update {
                it.copy(
                    alertDialog = DashboardAlertState(
                        title = "Cảnh báo uống quá nhiều nước",
                        message = "Nếu thêm +$customAmount ml sẽ vượt mức nước an toàn tối đa hôm nay ($waterLimit ml theo thể trạng của bạn). Vui lòng dừng uống thêm để bảo vệ sức khỏe!",
                        detailNote = "Hiện tại: ${waterTask.currentValue} ml • Giới hạn an toàn: $waterLimit ml/ngày",
                        severity = DashboardAlertSeverity.WARNING
                    )
                )
            }
            return
        }

        val actionKey = "quant:${waterTask.id}"
        if (!checkAndEnterAction(actionKey)) return
        scope.launch {
            try {
                val result = dashboardRepository.incrementQuantitative(waterTask.id, customAmount)
                result.fold(
                    onSuccess = { res ->
                        _dashboardUiState.update { current ->
                            val nextLimits = resolveSafetyLimits(currentProfile, res.task, current.stepsTask)
                            val limitForNote = res.task.maxSafeLimit ?: nextLimits.waterMaxMl
                            val warningAlert = if (!res.warningMessage.isNullOrBlank()) {
                                DashboardAlertState(
                                    title = res.warningTitle ?: "Cảnh báo lượng nước tối đa",
                                    message = res.warningMessage,
                                    detailNote = "Hiện tại: ${res.task.currentValue} / $limitForNote ml",
                                    severity = DashboardAlertSeverity.WARNING
                                )
                            } else {
                                null
                            }
                            applyProgressUpdate(current, res.updatedProgress).copy(
                                waterTask = res.task,
                                safetyLimits = nextLimits,
                                snackbarMessage = if (warningAlert == null) "+$customAmount ml nước! ${res.message}" else null,
                                alertDialog = warningAlert
                            )
                        }
                        if (_dashboardUiState.value.weeklyStats != null) {
                            loadWeeklyStats()
                        }
                    },
                    onFailure = { err ->
                        val msg = err.message ?: "Lỗi thêm nước"
                        _dashboardUiState.update {
                            it.copy(
                                alertDialog = buildErrorAlertState(
                                    rawMessage = msg,
                                    defaultTitle = "Không thể cập nhật lượng nước",
                                    detailNote = "Mục tiêu ngày: ${waterTask.targetValue} ml • Giới hạn an toàn: $waterLimit ml"
                                )
                            )
                        }
                    }
                )
            } finally {
                inFlightActionKeys.remove(actionKey)
            }
        }
    }

    fun addSteps(customAmount: Int = 500) {
        val state = _dashboardUiState.value
        val stepsTask = state.stepsTask
        if (stepsTask == null) {
            _dashboardUiState.update {
                it.copy(
                    alertDialog = DashboardAlertState(
                        title = "Chưa có dữ liệu đi bộ",
                        message = "Nhiệm vụ đi bộ hôm nay chưa sẵn sàng. Vui lòng làm mới trang rồi thử lại.",
                        severity = DashboardAlertSeverity.ERROR
                    )
                )
            }
            return
        }

        val restThreshold = stepsTask.softWarningThreshold ?: state.safetyLimits.stepsRestWarningThreshold
        val hardMax = stepsTask.maxSafeLimit ?: state.safetyLimits.stepsHardMax
        if (stepsTask.currentValue + customAmount > hardMax) {
            _dashboardUiState.update {
                it.copy(
                    alertDialog = DashboardAlertState(
                        title = "Cảnh báo vận động quá mức",
                        message = "Số bước hôm nay đã chạm ngưỡng an toàn tối đa ($hardMax bước theo thể trạng của bạn). Hãy dừng vận động và nghỉ ngơi hoàn toàn để tránh quá sức hoặc chấn thương!",
                        detailNote = "Hiện tại: ${stepsTask.currentValue} bước • Giới hạn tối đa: $hardMax bước/ngày",
                        severity = DashboardAlertSeverity.ERROR
                    )
                )
            }
            return
        }

        val actionKey = "quant:${stepsTask.id}"
        if (!checkAndEnterAction(actionKey)) return
        scope.launch {
            try {
                val result = dashboardRepository.incrementQuantitative(stepsTask.id, customAmount)
                result.fold(
                    onSuccess = { res ->
                        _dashboardUiState.update { current ->
                            val nextLimits = resolveSafetyLimits(currentProfile, current.waterTask, res.task)
                            val effectiveRestThreshold =
                                res.task.softWarningThreshold ?: nextLimits.stepsRestWarningThreshold
                            val restWarningMessage = res.warningMessage ?: if (
                                res.task.currentValue >= effectiveRestThreshold
                            ) {
                                "Bạn đã đi ${res.task.currentValue} bước hôm nay, vượt ngưỡng khuyến nghị nghỉ ngơi ($effectiveRestThreshold bước theo thể trạng của bạn). Bạn nên tạm dừng đi bộ, uống ngụm nước nhỏ và dành thời gian nghỉ ngơi!"
                            } else {
                                null
                            }

                            val warningAlert = restWarningMessage?.let { msg ->
                                DashboardAlertState(
                                    title = res.warningTitle ?: "Cảnh báo vận động cao — Nên nghỉ ngơi",
                                    message = msg,
                                    detailNote = "Hiện tại: ${res.task.currentValue} bước • Ngưỡng nên nghỉ ngơi: $effectiveRestThreshold bước",
                                    severity = DashboardAlertSeverity.WARNING
                                )
                            }

                            applyProgressUpdate(current, res.updatedProgress).copy(
                                stepsTask = res.task,
                                safetyLimits = nextLimits,
                                snackbarMessage = if (warningAlert == null) "+$customAmount bước! ${res.message}" else null,
                                alertDialog = warningAlert
                            )
                        }
                        if (_dashboardUiState.value.weeklyStats != null) {
                            loadWeeklyStats()
                        }
                    },
                    onFailure = { err ->
                        val msg = err.message ?: "Lỗi cập nhật bước chân"
                        _dashboardUiState.update {
                            it.copy(
                                alertDialog = buildErrorAlertState(
                                    rawMessage = msg,
                                    defaultTitle = "Không thể cập nhật số bước",
                                    detailNote = "Mục tiêu ngày: ${stepsTask.targetValue} bước • Ngưỡng nghỉ ngơi: $restThreshold bước"
                                )
                            )
                        }
                    }
                )
            } finally {
                inFlightActionKeys.remove(actionKey)
            }
        }
    }

    fun completeMiniEvent(eventId: String) {
        val actionKey = "event:$eventId"
        if (!checkAndEnterAction(actionKey)) return
        scope.launch {
            try {
                val result = dashboardRepository.completeMiniEvent(eventId)
                result.fold(
                    onSuccess = { res ->
                        miniEventTimerJob?.cancel()
                        reminderScheduler?.cancelForTask(eventId)
                        _dashboardUiState.update { state ->
                            val baseState = applyProgressUpdate(state, res.updatedProgress)
                            baseState.copy(
                                snackbarMessage = "🎉 Hoàn thành Mini Event! Điểm (+${res.pointsAwarded}) đã được tích vào Quỹ Lì xì/Rương kho báu!",
                                activeMiniEvent = null,
                                miniEventRemainingSeconds = 0,
                                vaultPoints = res.updatedProgress?.eventVaultPoints ?: res.vaultTotal
                            )
                        }
                    },
                    onFailure = { err ->
                        val msg = err.message ?: "Lỗi hoàn thành mini event"
                        _dashboardUiState.update {
                            it.copy(
                                alertDialog = buildErrorAlertState(
                                    rawMessage = msg,
                                    defaultTitle = "Không thể hoàn thành Mini Event"
                                )
                            )
                        }
                    }
                )
            } finally {
                inFlightActionKeys.remove(actionKey)
            }
        }
    }

    fun dismissAlertDialog() {
        _dashboardUiState.update { it.copy(alertDialog = null, errorMessage = null) }
    }

    fun dismissVaultUnlockedDialog() {
        _dashboardUiState.update { it.copy(justUnlockedVault = false) }
    }

    fun clearSnackbar() {
        _dashboardUiState.update { it.copy(snackbarMessage = null) }
    }

    override fun onCleared() {
        miniEventTimerJob?.cancel()
        super.onCleared()
    }

    companion object {
        const val SPAM_WINDOW_MS = 2500L
        const val MAX_ACTIONS_IN_WINDOW = 3

        fun provideFactory(container: AppContainer): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return DashboardViewModel(
                        dashboardRepository = container.dashboardRepository,
                        reminderScheduler = container.reminderScheduler
                    ) as T
                }
            }
    }
}
