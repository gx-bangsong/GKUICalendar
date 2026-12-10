package com.android.calendar.monthagenda

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Calendar

class MonthChipMathTest {
    @Test
    fun showsThreeMonthsOnEachSideOfTheBrowseMonth() {
        val june2025 = 2025 * 12 + 5
        assertEquals((june2025 - 3..june2025 + 3).toList(),
            MonthChipMath.visibleMonthIndices(june2025))
    }

    @Test
    fun monthIndexRollsAcrossYearBoundaries() {
        assertEquals(2025 to 11, MonthChipMath.yearMonth(2025 * 12 + 11))
        assertEquals(2026 to 0, MonthChipMath.yearMonth(2025 * 12 + 12))
        assertEquals(2025 to 0, MonthChipMath.yearMonth(2024 * 12 + 12))
    }

    @Test
    fun targetMonthKeepsDayOrClampsToItsLastDay() {
        assertEquals(28, MonthChipMath.retainedDayOfMonth(31, 2025, Calendar.FEBRUARY))
        assertEquals(29, MonthChipMath.retainedDayOfMonth(31, 2024, Calendar.FEBRUARY))
        assertEquals(30, MonthChipMath.retainedDayOfMonth(30, 2025, Calendar.APRIL))
    }

    @Test
    fun relativeDayOffsetIsSignedInCivilDays() {
        assertEquals(-2, MonthChipMath.relativeDayOffset(20, 18))
        assertEquals(0, MonthChipMath.relativeDayOffset(20, 20))
        assertEquals(4, MonthChipMath.relativeDayOffset(20, 24))
    }
}
