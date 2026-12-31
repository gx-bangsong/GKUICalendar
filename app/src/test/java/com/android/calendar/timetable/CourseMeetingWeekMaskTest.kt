/*
 * Copyright (C) 2026 The Etar Calendar Authors
 */
package com.android.calendar.timetable

import org.junit.Assert.assertEquals
import org.junit.Test

class CourseMeetingWeekMaskTest {
    @Test
    fun weekMaskRoundTripsOddAndEvenWeeksThroughWeek52() {
        val selectedWeeks = setOf(1, 3, 5, 17, 51, 52)
        val mask = CourseMeetingEntity.encodeWeeks(selectedWeeks)
        val meeting = CourseMeetingEntity(
            id = "meeting",
            courseId = "course",
            weekday = 1,
            firstSection = 1,
            lastSection = 2,
            weeksMask = mask
        )
        assertEquals(selectedWeeks, meeting.weeks())
    }
}
