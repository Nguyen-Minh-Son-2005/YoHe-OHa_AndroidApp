package com.nguyenminhson.yoheoha.util

import com.nguyenminhson.yoheoha.data.model.MainTaskDto
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

object TimeUtils {

    val DEFAULT_DAY_BOUNDARY: LocalTime = LocalTime.of(4, 30)

    fun getEffectiveDate(
        now: Instant = Instant.now(),
        zoneId: ZoneId = ZoneId.systemDefault(),
        dayBoundary: LocalTime = DEFAULT_DAY_BOUNDARY
    ): String {
        val zoned = now.atZone(zoneId)
        val effectiveDate = if (zoned.toLocalTime().isBefore(dayBoundary)) {
            zoned.toLocalDate().minusDays(1)
        } else {
            zoned.toLocalDate()
        }
        return effectiveDate.format(DateTimeFormatter.ISO_LOCAL_DATE)
    }

    fun getIsoUtcNow(now: Instant = Instant.now()): String {
        return DateTimeFormatter.ISO_INSTANT.format(now)
    }

    fun minusDays(dateStr: String, days: Long): String? {
        return runCatching {
            LocalDate.parse(dateStr, DateTimeFormatter.ISO_LOCAL_DATE)
                .minusDays(days)
                .format(DateTimeFormatter.ISO_LOCAL_DATE)
        }.getOrNull()
    }

    /**
     * Converts HH:mm into minutes along the biological day axis (default boundary 04:30).
     * Times earlier than dayBoundaryTime (e.g. 00:30) are shifted by +1440 minutes.
     */
    fun normalizeMinutesForDayBoundary(
        timeStr: String,
        dayBoundaryTime: String = "04:30"
    ): Int {
        val boundaryMins = parseMinutesOfDay(dayBoundaryTime) ?: (4 * 60 + 30)
        val taskMins = parseMinutesOfDay(timeStr) ?: 0
        return if (taskMins < boundaryMins) taskMins + 1440 else taskMins
    }

    /**
     * Orders MAIN tasks for display:
     * - Non-missed tasks stay at the top in chronological biological order.
     * - MISSED tasks move to the bottom stacked upward (earliest missed task at the very bottom).
     */
    fun orderMainTasksForDisplay(
        tasks: List<MainTaskDto>,
        dayBoundaryTime: String = "04:30"
    ): List<MainTaskDto> {
        val (missed, activeOrDone) = tasks.partition { it.status == "MISSED" }
        val sortedTop = activeOrDone.sortedBy {
            normalizeMinutesForDayBoundary(it.startTime, dayBoundaryTime)
        }
        val sortedMissed = missed.sortedByDescending {
            normalizeMinutesForDayBoundary(it.startTime, dayBoundaryTime)
        }
        return sortedTop + sortedMissed
    }

    private fun parseMinutesOfDay(timeStr: String): Int? {
        val parts = timeStr.trim().split(":")
        if (parts.size != 2) return null
        val hour = parts[0].toIntOrNull() ?: return null
        val minute = parts[1].toIntOrNull() ?: return null
        if (hour !in 0..23 || minute !in 0..59) return null
        return hour * 60 + minute
    }
}
