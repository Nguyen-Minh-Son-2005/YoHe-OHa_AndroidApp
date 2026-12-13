package com.nguyenminhson.yoheoha.util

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
}
