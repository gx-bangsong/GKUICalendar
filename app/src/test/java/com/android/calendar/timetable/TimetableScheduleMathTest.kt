/*
 * Copyright (C) 2026 The Etar Calendar Authors
 */
package com.android.calendar.timetable

import java.time.LocalDate
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TimetableScheduleMathTest {

    @Test
    fun resolvesSchoolWeekNumbersAgainstConfirmedWeekOneDateAndTermBounds() {
        val term = AcademicTermDates(
            name = "2026 秋季学期",
            startDate = LocalDate.parse("2026-09-07"),
            endDate = LocalDate.parse("2027-01-10"),
            weekOneStart = LocalDate.parse("2026-09-07")
        )
        assertEquals(1, term.weekNumber(LocalDate.parse("2026-09-07")))
        assertEquals(1, term.weekNumber(LocalDate.parse("2026-09-13")))
        assertEquals(2, term.weekNumber(LocalDate.parse("2026-09-14")))
        assertNull(term.weekNumber(LocalDate.parse("2026-09-06")))
        assertNull(term.weekNumber(LocalDate.parse("2027-01-11")))
    }

    @Test
    fun returnsOnlyMeetingsForTheSelectedDayAndSchoolWeekWithSectionTimes() {
        val term = AcademicTermDates(
            name = "Fall",
            startDate = LocalDate.parse("2026-09-07"),
            endDate = LocalDate.parse("2026-12-31"),
            weekOneStart = LocalDate.parse("2026-09-07")
        )
        val oddCourse = ParsedCourse(
            name = "Odd-week lecture",
            meetings = listOf(CourseMeeting(1, 1, 2, setOf(1, 3), "A101"))
        )
        val everyWeekCourse = ParsedCourse(
            name = "Weekly seminar",
            meetings = listOf(CourseMeeting(1, 3, 3, setOf(1, 2, 3), "B201"))
        )
        val periods = listOf(
            SectionTime(1, LocalTime.of(8, 0), LocalTime.of(8, 45)),
            SectionTime(2, LocalTime.of(8, 55), LocalTime.of(9, 40)),
            SectionTime(3, LocalTime.of(10, 0), LocalTime.of(10, 45))
        )

        val weekOne = TimetableScheduleMath.coursesOn(
            listOf(oddCourse, everyWeekCourse), term, LocalDate.parse("2026-09-07"), periods
        )
        assertEquals(listOf("Odd-week lecture", "Weekly seminar"), weekOne.map { it.course.name })
        assertEquals(LocalTime.of(8, 0), weekOne.first().startTime)
        assertEquals(LocalTime.of(9, 40), weekOne.first().endTime)

        val weekTwo = TimetableScheduleMath.coursesOn(
            listOf(oddCourse, everyWeekCourse), term, LocalDate.parse("2026-09-14"), periods
        )
        assertEquals(listOf("Weekly seminar"), weekTwo.map { it.course.name })
        assertTrue(TimetableScheduleMath.coursesOn(
            listOf(oddCourse), term, LocalDate.parse("2026-09-08"), periods
        ).isEmpty())
    }
}
