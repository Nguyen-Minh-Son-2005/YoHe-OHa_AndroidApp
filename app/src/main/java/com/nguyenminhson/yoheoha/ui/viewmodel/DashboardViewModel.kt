package com.nguyenminhson.yoheoha.ui.viewmodel

import android.os.SystemClock
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.nguyenminhson.yoheoha.data.model.MainTaskDto
import com.nguyenminhson.yoheoha.data.model.ProgressDto
import com.nguyenminhson.yoheoha.data.model.QuantitativeTaskDto
import com.nguyenminhson.yoheoha.data.model.WeeklyPlanResponse
import com.nguyenminhson.yoheoha.data.repository.DashboardRepository
import com.nguyenminhson.yoheoha.di.AppContainer
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DashboardUiState(
    val isLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val errorMessage: String? = null,
    val snackbarMessage: String? = null,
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
    val weeklyPlanError: String? = null
)

class DashboardViewModel(
    private val dashboardRepository: DashboardRepository,
    private val elapsedRealtimeProvider: () -> Long = { SystemClock.elapsedRealtime() }
) : ViewModel() {

    private val _dashboardUiState = MutableStateFlow(DashboardUiState())
    val dashboardUiState: StateFlow<DashboardUiState> = _dashboardUiState.asStateFlow()

    private var miniEventTimerJob: Job? = null

    init {
        loadDashboard()
    }

    fun loadDashboard(isPullToRefresh: Boolean = false) {
        viewModelScope.launch {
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
                            mainTasks = res.mainTasks,
                            waterTask = water,
                            stepsTask = steps,
                            activeMiniEvent = activeEvent,
                            miniEventRemainingSeconds = activeEvent?.remainingSeconds ?: 0,
                            scheduleWarnings = res.scheduleWarnings,
                            isWeekendSchedule = res.isWeekendSchedule
                        )
                    }

                    startMiniEventCountdown(activeEvent?.remainingSeconds ?: 0)
                },
                onFailure = { err ->
                    _dashboardUiState.update {
                        it.copy(
                            isLoading = false,
                            isRefreshing = false,
                            errorMessage = err.message
                        )
                    }
                }
            )
        }
    }

    fun loadWeeklyPlan() {
        viewModelScope.launch {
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

    private fun startMiniEventCountdown(initialSeconds: Int) {
        miniEventTimerJob?.cancel()
        if (initialSeconds <= 0) return

        val deadlineMs = elapsedRealtimeProvider() + initialSeconds * 1000L
        miniEventTimerJob = viewModelScope.launch {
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
        viewModelScope.launch {
            val result = dashboardRepository.checkMainTask(taskId)
            result.fold(
                onSuccess = { res ->
                    val bonusText = if (res.justUnlockedVault) {
                        " 💥 NỔ HŨ QUỸ ĐIỂM! Bạn nhận thêm +${res.vaultPointsReleased} điểm từ Lì xì/Rương!"
                    } else ""

                    _dashboardUiState.update { state ->
                        val updatedTasks = state.mainTasks.map { existing ->
                            if (existing.id == res.task.id) res.task else existing
                        }
                        applyProgressUpdate(state, res.updatedProgress).copy(
                            mainTasks = updatedTasks,
                            snackbarMessage = "${res.message}$bonusText",
                            justUnlockedVault = res.justUnlockedVault
                        )
                    }
                },
                onFailure = { err ->
                    _dashboardUiState.update {
                        it.copy(snackbarMessage = err.message ?: "Không thể check-in lúc này")
                    }
                }
            )
        }
    }

    fun drinkWater(customAmount: Int = 200) {
        val waterTaskId = _dashboardUiState.value.waterTask?.id ?: return
        viewModelScope.launch {
            val result = dashboardRepository.incrementQuantitative(waterTaskId, customAmount)
            result.fold(
                onSuccess = { res ->
                    _dashboardUiState.update { state ->
                        applyProgressUpdate(state, res.updatedProgress).copy(
                            waterTask = res.task,
                            snackbarMessage = "+$customAmount ml nước! ${res.message}"
                        )
                    }
                },
                onFailure = { err ->
                    _dashboardUiState.update {
                        it.copy(snackbarMessage = err.message ?: "Lỗi thêm nước")
                    }
                }
            )
        }
    }

    fun addSteps(customAmount: Int = 500) {
        val stepsTaskId = _dashboardUiState.value.stepsTask?.id ?: return
        viewModelScope.launch {
            val result = dashboardRepository.incrementQuantitative(stepsTaskId, customAmount)
            result.fold(
                onSuccess = { res ->
                    _dashboardUiState.update { state ->
                        applyProgressUpdate(state, res.updatedProgress).copy(
                            stepsTask = res.task,
                            snackbarMessage = "+$customAmount bước! ${res.message}"
                        )
                    }
                },
                onFailure = { err ->
                    _dashboardUiState.update {
                        it.copy(snackbarMessage = err.message ?: "Lỗi cập nhật bước chân")
                    }
                }
            )
        }
    }

    fun completeMiniEvent(eventId: String) {
        viewModelScope.launch {
            val result = dashboardRepository.completeMiniEvent(eventId)
            result.fold(
                onSuccess = { res ->
                    miniEventTimerJob?.cancel()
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
                    _dashboardUiState.update {
                        it.copy(snackbarMessage = err.message ?: "Lỗi hoàn thành mini event")
                    }
                }
            )
        }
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
        fun provideFactory(container: AppContainer): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return DashboardViewModel(
                        dashboardRepository = container.dashboardRepository
                    ) as T
                }
            }
    }
}
