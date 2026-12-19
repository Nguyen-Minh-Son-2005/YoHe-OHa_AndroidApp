package com.nguyenminhson.yoheoha.notification

import com.nguyenminhson.yoheoha.data.model.MainTaskDto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

class TaskReminderTimeCalculatorTest {

    private val zone = ZoneId.of("Asia/Ho_Chi_Minh")

    @Test
    fun mainTask_schedules15MinutesBeforeStartTime() {
        val now = ZonedDateTime.of(2026, 12, 19, 8, 0, 0, 0, zone)
        val task = MainTaskDto(
            id = "meal-lunch",
            taskName = "Bữa trưa dinh dưỡng",
            taskType = "MAIN",
            category = "MEAL",
            startTime = "12:00",
            endTime = "12:45",
            status = "UPCOMING",
            taskDate = "2026-12-19"
        )

        val plan = TaskReminderTimeCalculator.computeReminderPlan(task, now)
        assertNotNull(plan)
        val expected = ZonedDateTime.of(2026, 12, 19, 11, 45, 0, 0, zone).toInstant().toEpochMilli()
        assertEquals(ReminderKind.MAIN_TASK, plan!!.kind)
        assertEquals(expected, plan.triggerAtEpochMillis)
    }

    @Test
    fun mainTask_within15MinutesOfStart_fallsBackToStartTime() {
        val now = ZonedDateTime.of(2026, 12, 19, 11, 50, 0, 0, zone)
        val task = MainTaskDto(
            id = "meal-lunch",
            taskName = "Bữa trưa dinh dưỡng",
            taskType = "MAIN",
            category = "MEAL",
            startTime = "12:00",
            endTime = "12:45",
            status = "UPCOMING",
            taskDate = "2026-12-19"
        )

        val plan = TaskReminderTimeCalculator.computeReminderPlan(task, now)
        assertNotNull(plan)
        val expected = ZonedDateTime.of(2026, 12, 19, 12, 0, 0, 0, zone).toInstant().toEpochMilli()
        assertEquals(expected, plan!!.triggerAtEpochMillis)
    }

    @Test
    fun postMidnightSleepTask_shiftsToNextCalendarDayAcross0430Boundary() {
        val now = ZonedDateTime.of(2026, 12, 19, 20, 0, 0, 0, zone)
        val sleepTask = MainTaskDto(
            id = "sleep-1",
            taskName = "Chuẩn bị ngủ & Thả lỏng",
            taskType = "MAIN",
            category = "SLEEP",
            startTime = "00:30",
            endTime = "01:30",
            status = "UPCOMING",
            taskDate = "2026-12-19"
        )

        val plan = TaskReminderTimeCalculator.computeReminderPlan(sleepTask, now, "04:30")
        assertNotNull(plan)
        val expected = ZonedDateTime.of(2026, 12, 20, 0, 15, 0, 0, zone).toInstant().toEpochMilli()
        assertEquals(expected, plan!!.triggerAtEpochMillis)
    }

    @Test
    fun scheduledMiniEvent_firesImmediatelyAtStartTimeZeroLead() {
        val now = ZonedDateTime.of(2026, 12, 19, 14, 0, 0, 0, zone)
        val mini = MainTaskDto(
            id = "mini-1",
            taskName = "Hít thở hộp 4 nhịp",
            taskType = "MINI_EVENT",
            category = "REST",
            startTime = "15:30",
            endTime = "15:45",
            durationMinutes = 15,
            status = "UPCOMING",
            taskDate = "2026-12-19"
        )

        val plan = TaskReminderTimeCalculator.computeReminderPlan(mini, now)
        assertNotNull(plan)
        val expected = ZonedDateTime.of(2026, 12, 19, 15, 30, 0, 0, zone).toInstant().toEpochMilli()
        assertEquals(ReminderKind.MINI_EVENT, plan!!.kind)
        assertEquals(expected, plan.triggerAtEpochMillis)
    }

    @Test
    fun completedOrPastTasks_returnNullAndActiveMiniEventDeduplicates() {
        val now = ZonedDateTime.of(2026, 12, 19, 14, 0, 0, 0, zone)
        val completed = MainTaskDto(
            id = "t-done",
            taskType = "MAIN",
            startTime = "16:00",
            status = "COMPLETED",
            taskDate = "2026-12-19"
        )
        val past = MainTaskDto(
            id = "t-past",
            taskType = "MAIN",
            startTime = "12:00",
            status = "UPCOMING",
            taskDate = "2026-12-19"
        )
        assertNull(TaskReminderTimeCalculator.computeReminderPlan(completed, now))
        assertNull(TaskReminderTimeCalculator.computeReminderPlan(past, now))

        val activeMini = MainTaskDto(
            id = "mini-live",
            taskType = "MINI_EVENT",
            status = "ONGOING",
            remainingSeconds = 600
        )
        assertTrue(TaskReminderTimeCalculator.shouldNotifyActiveMiniEventNow(activeMini, emptySet()))
        assertFalse(TaskReminderTimeCalculator.shouldNotifyActiveMiniEventNow(activeMini, setOf("mini-live")))
        assertFalse(
            TaskReminderTimeCalculator.shouldNotifyActiveMiniEventNow(
                activeMini.copy(status = "COMPLETED"),
                emptySet()
            )
        )
    }
}
