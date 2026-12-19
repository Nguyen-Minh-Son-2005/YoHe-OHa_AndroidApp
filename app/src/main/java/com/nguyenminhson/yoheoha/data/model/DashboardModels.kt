package com.nguyenminhson.yoheoha.data.model

import com.google.gson.annotations.SerializedName

data class SystemMessageDto(
    @SerializedName("greeting") val greeting: String = "",
    @SerializedName("content") val content: String = "",
    @SerializedName("category") val category: String? = null,
    @SerializedName("timeSlot") val timeSlot: String? = null
)

data class ProgressDto(
    @SerializedName("mainTaskPoints") val mainTaskPoints: Int = 0,
    @SerializedName("quantitativePoints") val quantitativePoints: Int = 0,
    @SerializedName("eventVaultPoints") val eventVaultPoints: Int = 0,
    @SerializedName("isVaultUnlocked") val isVaultUnlocked: Boolean = false,
    @SerializedName("completionRate") val completionRate: Float = 0f,
    @SerializedName("totalPointsEarned") val totalPointsEarned: Int = 0,
    @SerializedName("totalMaxPoints") val totalMaxPoints: Int = 0
)

data class TaskMetadataDto(
    @SerializedName("tip") val tip: String? = null,
    @SerializedName("caloriesHint") val caloriesHint: Int? = null,
    @SerializedName("isRequired") val isRequired: Boolean? = null,
    @SerializedName("isWeekendSchedule") val isWeekendSchedule: Boolean? = null,
    @SerializedName("slotReason") val slotReason: String? = null
)

data class MainTaskDto(
    @SerializedName("id") val id: String = "",
    @SerializedName("title") val taskName: String = "",
    @SerializedName("description") val description: String? = null,
    @SerializedName("metadata") val metadata: TaskMetadataDto? = null,
    @SerializedName("taskType") val taskType: String = "MAIN", // MAIN, MINI_EVENT
    @SerializedName("category") val category: String = "", // MEAL, REST, EXERCISE, SLEEP
    @SerializedName("startTime") val startTime: String = "", // HH:mm
    @SerializedName("endTime") val endTime: String = "", // HH:mm
    @SerializedName("bufferMinutes") val bufferMinutes: Int = 30,
    @SerializedName("basePoints") val basePoints: Int = 10,
    @SerializedName("status") val status: String = "UPCOMING", // UPCOMING, ONGOING, COMPLETED, MISSED
    @SerializedName("taskDate") val taskDate: String = "",
    @SerializedName("durationMinutes") val durationMinutes: Int? = null,
    @SerializedName("remainingSeconds") val remainingSeconds: Int? = null
) {
    val displayTip: String?
        get() = description?.takeIf { it.isNotBlank() } ?: metadata?.tip
}

data class QuantitativeTaskDto(
    @SerializedName("id") val id: String = "",
    @SerializedName("metricType") val taskType: String = "", // WATER, STEPS
    @SerializedName("taskName") val taskName: String? = null,
    @SerializedName("currentValue") val currentValue: Int = 0,
    @SerializedName("targetValue") val targetValue: Int = 0,
    @SerializedName("unit") val unit: String = "", // ml, steps
    @SerializedName("stepIncrement") val stepIncrement: Int = 200,
    @SerializedName("maxPoints") val maxPoints: Int = 20,
    @SerializedName("pointsEarned") val pointsEarned: Int = 0,
    @SerializedName("percentage") val percentage: Int = 0,
    @SerializedName("taskDate") val taskDate: String = "",
    @SerializedName("softWarningThreshold") val softWarningThreshold: Int? = null,
    @SerializedName("maxSafeLimit") val maxSafeLimit: Int? = null,
    @SerializedName("safetyNote") val safetyNote: String? = null
)

data class DashboardResponse(
    @SerializedName("date") val date: String = "",
    @SerializedName("currentTime") val currentTime: String = "",
    @SerializedName("dayBoundaryTime") val dayBoundaryTime: String = "04:30",
    @SerializedName("message") val message: SystemMessageDto = SystemMessageDto(),
    @SerializedName("progress") val progress: ProgressDto = ProgressDto(),
    @SerializedName("quantitativeTasks") val quantitativeTasks: List<QuantitativeTaskDto> = emptyList(),
    @SerializedName("mainTasks") val mainTasks: List<MainTaskDto> = emptyList(),
    @SerializedName("miniEvents") val miniEvents: List<MainTaskDto> = emptyList(),
    @SerializedName("scheduleWarnings") val scheduleWarnings: List<String> = emptyList(),
    @SerializedName("isWeekendSchedule") val isWeekendSchedule: Boolean = false
)

data class WeekPlanDayDto(
    @SerializedName("date") val date: String = "",
    @SerializedName("dayOfWeek") val dayOfWeek: Int = 1,
    @SerializedName("dayLabel") val dayLabel: String = "",
    @SerializedName("isWeekendSchedule") val isWeekendSchedule: Boolean = false,
    @SerializedName("isFeasible") val isFeasible: Boolean = true,
    @SerializedName("calorieSplit") val calorieSplit: CalorieSplitDto = CalorieSplitDto(),
    @SerializedName("warnings") val warnings: List<String> = emptyList(),
    @SerializedName("tasks") val tasks: List<MainTaskDto> = emptyList()
)

data class WeeklyPlanResponse(
    @SerializedName("startDate") val startDate: String = "",
    @SerializedName("effectiveHealthMode") val effectiveHealthMode: String = "HEALTHY_NEUTRAL",
    @SerializedName("days") val days: List<WeekPlanDayDto> = emptyList(),
    @SerializedName("weeklyWarnings") val weeklyWarnings: List<String> = emptyList()
)

data class WeeklyDayStatDto(
    @SerializedName("date") val date: String = "",
    @SerializedName("dayOfWeek") val dayOfWeek: Int = 1,
    @SerializedName("dayLabel") val dayLabel: String = "",
    @SerializedName("status") val status: String = "FUTURE",
    @SerializedName("completionRate") val completionRate: Float = 0f,
    @SerializedName("requiredTasksTotal") val requiredTasksTotal: Int = 0,
    @SerializedName("requiredTasksCompleted") val requiredTasksCompleted: Int = 0,
    @SerializedName("isStreakQualified") val isStreakQualified: Boolean = false
)

data class WeeklyStatsResponse(
    @SerializedName("weekStartDate") val weekStartDate: String = "",
    @SerializedName("weekEndDate") val weekEndDate: String = "",
    @SerializedName("currentStreak") val currentStreak: Int = 0,
    @SerializedName("averageCompletionRate") val averageCompletionRate: Float = 0f,
    @SerializedName("onTimeCheckInRate") val onTimeCheckInRate: Int = 0,
    @SerializedName("totalMainChecksInWeek") val totalMainChecksInWeek: Int = 0,
    @SerializedName("averageWaterMl") val averageWaterMl: Int = 0,
    @SerializedName("averageSteps") val averageSteps: Int = 0,
    @SerializedName("activeDaysCount") val activeDaysCount: Int = 0,
    @SerializedName("days") val days: List<WeeklyDayStatDto> = emptyList()
)

data class CheckTaskRequest(
    @SerializedName("clientTime") val clientTime: String? = null,
    @SerializedName("clientEventId") val clientEventId: String? = null
)

data class CheckTaskResponse(
    @SerializedName("message") val message: String = "",
    @SerializedName("pointsAwarded") val pointsAwarded: Int = 0,
    @SerializedName("checkType") val checkType: String = "",
    @SerializedName("isVaultUnlocked") val isVaultUnlocked: Boolean = false,
    @SerializedName("justUnlockedVault") val justUnlockedVault: Boolean = false,
    @SerializedName("vaultPointsReleased") val vaultPointsReleased: Int = 0,
    @SerializedName("alreadyProcessed") val alreadyProcessed: Boolean = false,
    @SerializedName("task") val task: MainTaskDto,
    @SerializedName("updatedProgress") val updatedProgress: ProgressDto? = null,
    @SerializedName("spawnedMiniEvent") val spawnedMiniEvent: MainTaskDto? = null
)

data class IncrementQuantitativeRequest(
    @SerializedName("amount") val amount: Int? = null,
    @SerializedName("clientEventId") val clientEventId: String? = null
)

data class IncrementQuantitativeResponse(
    @SerializedName("message") val message: String = "",
    @SerializedName("pointsDiff") val pointsDiff: Int = 0,
    @SerializedName("alreadyProcessed") val alreadyProcessed: Boolean = false,
    @SerializedName("task") val task: QuantitativeTaskDto,
    @SerializedName("updatedProgress") val updatedProgress: ProgressDto? = null,
    @SerializedName("warningCode") val warningCode: String? = null,
    @SerializedName("warningTitle") val warningTitle: String? = null,
    @SerializedName("warningMessage") val warningMessage: String? = null
)

data class CompleteMiniEventRequest(
    @SerializedName("clientTime") val clientTime: String? = null,
    @SerializedName("clientEventId") val clientEventId: String? = null
)

data class CompleteMiniEventResponse(
    @SerializedName("message") val message: String = "",
    @SerializedName("pointsAwarded") val pointsAwarded: Int = 0,
    @SerializedName("eventVaultPoints") val vaultTotal: Int = 0,
    @SerializedName("isVaultUnlocked") val isVaultUnlocked: Boolean = false,
    @SerializedName("alreadyProcessed") val alreadyProcessed: Boolean = false,
    @SerializedName("task") val task: MainTaskDto,
    @SerializedName("updatedProgress") val updatedProgress: ProgressDto? = null,
    @SerializedName("spawnedMiniEvent") val spawnedMiniEvent: MainTaskDto? = null
)
