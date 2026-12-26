package com.datagasto.app.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class UsageUtilsTest {

    @Test
    fun formatBytes_usesSpanishDecimalsAndBinaryUnits() {
        assertEquals("0 KB", formatBytes(0))
        assertEquals("512 B", formatBytes(512))
        assertEquals("2 KB", formatBytes(1536))
        assertEquals("5,5 MB", formatBytes((5.5 * MIB).toLong()))
        assertEquals("150 MB", formatBytes(150L * MIB))
        assertEquals("1,25 GB", formatBytes((1.25 * GIB).toLong()))
        assertEquals("12,3 GB", formatBytes((12.34 * GIB).toLong()))
        assertEquals("150 GB", formatBytes(150L * GIB))
        assertEquals("0 KB", formatBytes(-100))
    }

    @Test
    fun formatGb_trimsUnneededDecimals() {
        assertEquals("0 GB", formatGb(0))
        assertEquals("20 GB", formatGb(20L * GIB))
        assertEquals("1,5 GB", formatGb((1.5 * GIB).toLong()))
        assertEquals("12,35 GB", formatGb(12L * GIB + 360L * MIB))
        assertEquals("20", bytesToGbInput(20L * GIB))
        assertEquals("1,5", bytesToGbInput((1.5 * GIB).toLong()))
        // Un plan pequeño no debe cambiar al reabrir y guardar el diálogo.
        val smallPlan = parseGbToBytes("0,005")!!
        assertEquals("0,005", bytesToGbInput(smallPlan))
        assertEquals(smallPlan, parseGbToBytes(bytesToGbInput(smallPlan)))
    }

    @Test
    fun parseGb_acceptsCommaAndDotAndRejectsInvalid() {
        assertEquals(10L * GIB, parseGbToBytes("10"))
        assertEquals((2.5 * GIB).toLong(), parseGbToBytes(" 2,5 "))
        assertEquals((2.5 * GIB).toLong(), parseGbToBytes("2.5"))
        assertNull(parseGbToBytes(""))
        assertNull(parseGbToBytes("abc"))
        assertNull(parseGbToBytes("0"))
        assertNull(parseGbToBytes("-5"))
        assertNull(parseGbToBytes("1,2,3"))
        assertNull(parseGbToBytes("100001"))
    }

    @Test
    fun planPeriod_userDates_dec14_to_jan13() {
        val period = PlanPeriod(LocalDate.of(2026, 12, 14), LocalDate.of(2027, 1, 13))
        assertEquals(31, period.totalDays)
        assertEquals(LocalDate.of(2027, 1, 14), period.endExclusive)

        val today = LocalDate.of(2026, 12, 20)
        assertEquals(7, period.elapsedDays(today))
        assertEquals(25, period.remainingDays(today))
        assertTrue(period.isActive(today))
        assertFalse(period.isExpired(today))
        assertFalse(period.isUpcoming(today))

        val before = LocalDate.of(2026, 12, 13)
        assertEquals(0, period.elapsedDays(before))
        assertEquals(31, period.remainingDays(before))
        assertTrue(period.isUpcoming(before))
        assertFalse(period.isActive(before))

        val lastDay = LocalDate.of(2027, 1, 13)
        assertEquals(31, period.elapsedDays(lastDay))
        assertEquals(1, period.remainingDays(lastDay))
        assertTrue(period.isActive(lastDay))

        val after = LocalDate.of(2027, 1, 14)
        assertEquals(31, period.elapsedDays(after))
        assertEquals(0, period.remainingDays(after))
        assertTrue(period.isExpired(after))
        assertFalse(period.isActive(after))
    }

    @Test
    fun planPeriod_singleDayAndInvalidRange() {
        val day = LocalDate.of(2026, 12, 14)
        val single = PlanPeriod(day, day)
        assertEquals(1, single.totalDays)
        assertEquals(1, single.elapsedDays(day))
        assertEquals(1, single.remainingDays(day))
        assertTrue(single.isActive(day))

        val error = runCatching { PlanPeriod(LocalDate.of(2026, 12, 14), LocalDate.of(2026, 12, 13)) }.exceptionOrNull()
        assertTrue(error is IllegalArgumentException)
    }

    @Test
    fun legacyMonthlyPeriod_preservesVersionOneWindows() {
        val dec20day1 = legacyMonthlyPeriod(LocalDate.of(2026, 12, 20), 1)
        assertEquals(LocalDate.of(2026, 12, 1), dec20day1.start)
        assertEquals(LocalDate.of(2026, 12, 31), dec20day1.endInclusive)
        assertEquals(31, dec20day1.totalDays)
        assertEquals(20, dec20day1.elapsedDays(LocalDate.of(2026, 12, 20)))
        assertEquals(12, dec20day1.remainingDays(LocalDate.of(2026, 12, 20)))

        val after = legacyMonthlyPeriod(LocalDate.of(2026, 12, 20), 5)
        assertEquals(LocalDate.of(2026, 12, 5), after.start)
        assertEquals(LocalDate.of(2027, 1, 4), after.endInclusive)
        assertEquals(31, after.totalDays)

        val before = legacyMonthlyPeriod(LocalDate.of(2026, 12, 20), 25)
        assertEquals(LocalDate.of(2026, 11, 25), before.start)
        assertEquals(LocalDate.of(2026, 12, 24), before.endInclusive)
        assertEquals(30, before.totalDays)

        val febMid = legacyMonthlyPeriod(LocalDate.of(2026, 2, 15), 31)
        assertEquals(LocalDate.of(2026, 1, 31), febMid.start)
        assertEquals(LocalDate.of(2026, 2, 27), febMid.endInclusive)
        assertEquals(28, febMid.totalDays)

        val febLast = legacyMonthlyPeriod(LocalDate.of(2026, 2, 28), 31)
        assertEquals(LocalDate.of(2026, 2, 28), febLast.start)
        assertEquals(LocalDate.of(2026, 3, 30), febLast.endInclusive)
        assertEquals(31, febLast.totalDays)

        val leap = legacyMonthlyPeriod(LocalDate.of(2024, 2, 29), 31)
        assertEquals(LocalDate.of(2024, 2, 29), leap.start)
        assertEquals(LocalDate.of(2024, 3, 30), leap.endInclusive)

        val april29 = legacyMonthlyPeriod(LocalDate.of(2026, 4, 29), 31)
        assertEquals(LocalDate.of(2026, 3, 31), april29.start)
        assertEquals(LocalDate.of(2026, 4, 29), april29.endInclusive)
        assertEquals(30, april29.totalDays)

        val dec15Jan = legacyMonthlyPeriod(LocalDate.of(2026, 1, 10), 15)
        assertEquals(LocalDate.of(2025, 12, 15), dec15Jan.start)
        assertEquals(LocalDate.of(2026, 1, 14), dec15Jan.endInclusive)
        assertEquals(31, dec15Jan.totalDays)
    }

    @Test
    fun dateFormatting_isSpanish() {
        assertEquals("5 nov", formatShortDate(LocalDate.of(2026, 11, 5)))
        assertEquals("5 nov 2026", formatShortDate(LocalDate.of(2026, 11, 5), includeYear = true))
        assertEquals("5 nov 2026", formatFullDate(LocalDate.of(2026, 11, 5)))
        assertEquals("5 nov – 4 dic", formatDateRange(LocalDate.of(2026, 11, 5), LocalDate.of(2026, 12, 4), 2026))
        assertEquals("5 nov 2026 – 4 dic 2026", formatDateRange(LocalDate.of(2026, 11, 5), LocalDate.of(2026, 12, 4), 2027))
        assertEquals("L", weekdayInitial(LocalDate.of(2026, 12, 21)))
        assertEquals("D", weekdayInitial(LocalDate.of(2026, 12, 20)))
    }

    @Test
    fun usageMath_handlesLimitsAndZeroes() {
        assertEquals(700L, billableBytes(1000L, 300L))
        assertEquals(0L, billableBytes(100L, 300L))
        assertEquals(0.5f, usageFraction(500L, 1000L))
        assertEquals(1f, usageFraction(1500L, 1000L))
        assertEquals(0f, usageFraction(500L, 0L))
        assertEquals(50L, dailyAverage(500L, 10))
        assertEquals(0L, dailyBudget(-10L, 5))
        assertEquals(25L, dailyBudget(100L, 4))
        assertEquals(50, percentOf(50L, 100L))
        assertEquals(0, percentOf(50L, 0L))
        assertEquals(110, usagePercent(110L, 100L))
        assertEquals(0, usagePercent(50L, 0L))
        assertEquals(25, usagePercent(25L, 100L))
        assertEquals("1 día", daysLabel(1))
        assertEquals("5 días", daysLabel(5))
    }
}
