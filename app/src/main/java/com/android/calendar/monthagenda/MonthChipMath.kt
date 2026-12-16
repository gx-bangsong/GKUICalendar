/*
 * Copyright (C) 2026 The Etar Calendar Authors
 */
package com.android.calendar.monthagenda

/** Pure month-window and civil-day rules for the month navigation chips. */
object MonthChipMath {
    const val MONTHS_EACH_SIDE = 3

    /** Seven consecutive month indices centred on the currently browsed month. */
    @JvmStatic
    fun visibleMonthIndices(center: Int): List<Int> =
        (center - MONTHS_EACH_SIDE..center + MONTHS_EACH_SIDE).toList()

    /** Converts a linear month index to a zero-based year/month pair, including pre-epoch dates. */
    @JvmStatic
    fun yearMonth(index: Int): Pair<Int, Int> =
        Math.floorDiv(index, 12) to Math.floorMod(index, 12)

    /**
     * Plain-text year labels inserted before the first visible month of each new year.
     * Each pair is the month-list position and the year to label.
     */
    @JvmStatic
    fun yearMarkers(monthIndices: List<Int>): List<Pair<Int, Int>> =
        monthIndices.mapIndexedNotNull { position, monthIndex ->
            if (position == 0) return@mapIndexedNotNull null
            val year = yearMonth(monthIndex).first
            if (yearMonth(monthIndices[position - 1]).first == year) null else position to year
        }

    /** Keeps the selected day number when possible, otherwise clamps it to the target month end. */
    @JvmStatic
    fun retainedDayOfMonth(day: Int, year: Int, monthZeroBased: Int): Int =
        day.coerceIn(1, MonthGridMath.daysInMonth(year, monthZeroBased))

    /** Signed local civil-day difference: positive is after today, negative is before. */
    @JvmStatic
    fun relativeDayOffset(todayJulian: Int, selectedJulian: Int): Int =
        selectedJulian - todayJulian
}
