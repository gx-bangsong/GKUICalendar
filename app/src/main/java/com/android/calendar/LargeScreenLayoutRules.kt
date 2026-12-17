/*
 * Copyright (C) 2026 The GKUICalendar Project
 */
package com.android.calendar

/** Responsive breakpoints shared by the calendar host and view tests. */
object LargeScreenLayoutRules {
    const val LARGE_WINDOW_MIN_WIDTH_DP = 600

    @JvmStatic
    fun isLargeWindow(widthDp: Int): Boolean = widthDp >= LARGE_WINDOW_MIN_WIDTH_DP
}
