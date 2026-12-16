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
    fun yearMarkersAppearBetweenDecemberAndJanuaryAsPlainYearLabels() {
        val months = listOf(2025 * 12 + 10, 2025 * 12 + 11, 2026 * 12, 2026 * 12 + 1)
        assertEquals(listOf(2 to 2026), MonthChipMath.yearMarkers(months))
        assertEquals(emptyList<Pair<Int, Int>>(), MonthChipMath.yearMarkers(months.takeLast(2)))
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
