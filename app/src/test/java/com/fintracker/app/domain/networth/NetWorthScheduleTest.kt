package com.fintracker.app.domain.networth

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NetWorthScheduleTest {
    @Test
    fun monthlyAnniversariesClampAtMonthEndWithoutDrifting() {
        assertEquals("2024-02-29", NetWorthSchedule.addMonths("2024-01-31", 1))
        assertEquals("2024-03-31", NetWorthSchedule.addMonths("2024-01-31", 2))
    }

    @Test
    fun recurringInstallmentsCountOpeningAndCompletedMonthlyDatesOnly() {
        assertEquals(0, NetWorthSchedule.installmentCount("2025-01-15", 6, "2025-01-14"))
        assertEquals(1, NetWorthSchedule.installmentCount("2025-01-15", 6, "2025-01-15"))
        assertEquals(2, NetWorthSchedule.installmentCount("2025-01-15", 6, "2025-02-15"))
        assertEquals(6, NetWorthSchedule.installmentCount("2025-01-15", 6, "2026-01-15"))
    }

    @Test
    fun recurringBalanceAddsDueContributionsAndStopsAtTenure() {
        val deposit = NetWorthAsset(
            id = "rd-1",
            category = NetWorthCategory.RECURRING_DEPOSITS,
            name = "RD",
            amountInPaise = 50_000,
            startDate = "2025-01-15",
            tenureMonths = 3,
            monthlyContributionInPaise = 10_000,
        )

        assertEquals(60_000L, deposit.currentValueInPaise("2025-02-14"))
        assertEquals(70_000L, deposit.currentValueInPaise("2025-02-15"))
        assertEquals(80_000L, deposit.currentValueInPaise("2025-06-15"))
    }

    @Test
    fun depositMaturesOnTheAnniversaryDate() {
        val deposit = NetWorthAsset(
            id = "fd-1",
            category = NetWorthCategory.FIXED_DEPOSITS,
            name = "FD",
            amountInPaise = 100_000,
            startDate = "2025-01-31",
            tenureMonths = 12,
        )

        assertEquals("2026-01-31", deposit.maturityDate)
        assertFalse(deposit.isMatured("2026-01-30"))
        assertTrue(deposit.isMatured("2026-01-31"))
    }
}
