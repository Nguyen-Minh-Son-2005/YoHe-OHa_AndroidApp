package com.nguyenminhson.yoheoha.notification

import com.nguyenminhson.yoheoha.data.model.MainTaskDto
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import kotlin.math.abs

enum class ReminderKind {
    MAIN_TASK,
    MINI_EVENT
}

data class ReminderPlan(
    val taskId: String,
    val notificationId: Int,
    val kind: ReminderKind,
    val title: String,
    val startTime: String,
    val endTime: String,
    val tip: String?,
    val basePoints: Int,
    val durationMinutes: Int,
    val triggerAtEpochMillis: Long
)

object TaskReminderTimeCalculator {

    private val TIME_FORMAT = DateTimeFormatter.ofPattern("H:mm")
    const val MAIN_TASK_LEAD_MINUTES = 15L

    /**
     * Computes a deterministic positive notification ID unique per (taskId, kind).
     */
    fun stableNotificationId(taskId: String, kind: ReminderKind): Int {
        val raw = "${kind.name}:$taskId".hashCode()
        val positive = if (raw == Int.MIN_VALUE) 1 else abs(raw)
        return if (positive == 0) 1 else positive
    }

    /**
     * Computes the exact trigger time for a MAIN task or SCHEDULED MINI_EVENT.
     *
     * Rules:
     * - Completed or missed tasks are skipped.
     * - Times earlier than dayBoundaryTime (e.g. 00:30 < 04:30) belong to the next calendar date.
     * - MINI_EVENT (UPCOMING): fires right at startTime (0-minute lead time).
     * - MAIN task: fires 15 minutes before startTime, or falls back to startTime if < 15m away.
     */
    fun computeReminderPlan(
        task: MainTaskDto,
        now: ZonedDateTime,
        dayBoundaryTime: String = "04:30"
    ): ReminderPlan? {
        if (task.id.isBlank() || task.taskDate.isBlank() || task.startTime.isBlank()) {
            return null
        }
        if (task.status == "COMPLETED" || task.status == "MISSED") {
            return null
        }

        val taskDate = runCatching { LocalDate.parse(task.taskDate.trim()) }.getOrNull() ?: return null
        val startLocal = parseLocalTime(task.startTime) ?: return null
        val boundaryLocal = parseLocalTime(dayBoundaryTime) ?: LocalTime.of(4, 30)

        val actualDate = if (startLocal.isBefore(boundaryLocal)) taskDate.plusDays(1) else taskDate
        val startZdt = ZonedDateTime.of(actualDate, startLocal, now.zone)

        val isMiniEvent = task.taskType == "MINI_EVENT"
        val triggerZdt: ZonedDateTime = if (isMiniEvent) {
            if (task.status != "UPCOMING" || !startZdt.isAfter(now)) {
                return null
            }
            startZdt
        } else {
            val leadTime = startZdt.minusMinutes(MAIN_TASK_LEAD_MINUTES)
            when {
                leadTime.isAfter(now) -> leadTime
                startZdt.isAfter(now) -> startZdt
                else -> return null
            }
        }

        val kind = if (isMiniEvent) ReminderKind.MINI_EVENT else ReminderKind.MAIN_TASK
        return ReminderPlan(
            taskId = task.id,
            notificationId = stableNotificationId(task.id, kind),
            kind = kind,
            title = task.taskName,
            startTime = task.startTime,
            endTime = task.endTime,
            tip = task.displayTip,
            basePoints = task.basePoints,
            durationMinutes = task.durationMinutes ?: 15,
            triggerAtEpochMillis = triggerZdt.toInstant().toEpochMilli()
        )
    }

    /**
     * Returns true when an active MINI_EVENT should trigger an immediate notification right now.
     */
    fun shouldNotifyActiveMiniEventNow(
        event: MainTaskDto?,
        notifiedIds: Set<String>
    ): Boolean {
        if (event == null) return false
        if (event.taskType != "MINI_EVENT") return false
        if (event.id.isBlank()) return false
        if (event.status == "COMPLETED" || event.status == "MISSED") return false
        if ((event.remainingSeconds ?: 0) <= 0) return false
        return event.id !in notifiedIds
    }

    private fun parseLocalTime(raw: String): LocalTime? {
        val trimmed = raw.trim()
        return runCatching { LocalTime.parse(trimmed, TIME_FORMAT) }
            .getOrElse { runCatching { LocalTime.parse(trimmed) }.getOrNull() }
    }
}
