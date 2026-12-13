package com.nguyenminhson.yoheoha.util

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant
import java.time.ZoneId

class TimeUtilsTest {

    @Test
    fun getEffectiveDate_respects0430BiologicalDayBoundary() {
        val hcmZone = ZoneId.of("Asia/Ho_Chi_Minh")

        // 2026-11-29T21:29:00Z = 2026-11-30 04:29 ICT -> still Nov 29
        val beforeBoundary = Instant.parse("2026-11-29T21:29:00Z")
        assertEquals("2026-11-29", TimeUtils.getEffectiveDate(beforeBoundary, hcmZone))

        // 2026-11-29T21:30:00Z = 2026-11-30 04:30 ICT -> Nov 30
        val atBoundary = Instant.parse("2026-11-29T21:30:00Z")
        assertEquals("2026-11-30", TimeUtils.getEffectiveDate(atBoundary, hcmZone))
    }

    @Test
    fun minusDays_subtracts14DaysAccurately() {
        assertEquals("2026-11-16", TimeUtils.minusDays("2026-11-30", 14))
        assertEquals("2026-02-28", TimeUtils.minusDays("2026-03-01", 1))
    }
}
