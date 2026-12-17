package com.nafiz.expensetracker

import com.nafiz.expensetracker.core.common.DateUtils
import com.nafiz.expensetracker.domain.model.DateFormatPreference
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DateUtilsTest {

    @Test
    fun validation_handlesLeapYearsAndFormats() {
        assertTrue(DateUtils.isValidIsoDate("2024-02-29"))
        assertFalse(DateUtils.isValidIsoDate("2025-02-29"))
        assertTrue(DateUtils.isValidMonthKey("2026-12"))
        assertFalse(DateUtils.isValidMonthKey("2026-13"))
    }

    @Test
    fun shiftMonth_crossesYearBoundaries() {
        assertEquals("2026-01", DateUtils.shiftMonth("2025-12", 1))
        assertEquals("2025-12", DateUtils.shiftMonth("2026-01", -1))
    }

    @Test
    fun formatDisplayDate_respectsPreference() {
        assertEquals("09 Dec 2026", DateUtils.formatDisplayDate("2026-12-09", DateFormatPreference.DD_MMM_YYYY))
        assertEquals("09/12/2026", DateUtils.formatDisplayDate("2026-12-09", DateFormatPreference.DD_MM_YYYY))
        assertEquals("2026-12-09", DateUtils.formatDisplayDate("2026-12-09", DateFormatPreference.YYYY_MM_DD))
    }
}
