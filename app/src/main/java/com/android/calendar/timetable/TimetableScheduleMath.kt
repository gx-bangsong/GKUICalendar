/*
 * Copyright (C) 2026 The Etar Calendar Authors
 */
package com.android.calendar.timetable

import java.time.LocalDate
import java.time.LocalTime
import java.time.temporal.ChronoUnit

/** Local-only person profile. IDs should be generated once and remain stable after edits. */
data class TimetableProfile(
    val id: String,
    val displayName: String,
    val color: Int
) {
    init {
        require(id.isNotBlank())
        require(displayName.isNotBlank())
    }
}

/**
 * Confirmed academic-term dates. [weekOneStart] is the start of school week 1 and may precede
 * [startDate] when the official academic calendar includes a holiday before classes begin.
 */
data class AcademicTermDates(
    val name: String,
    val startDate: LocalDate,
    val endDate: LocalDate,
    val weekOneStart: LocalDate
) {
    init {
        require(name.isNotBlank())
        require(!endDate.isBefore(startDate))
        require(!weekOneStart.isAfter(startDate))
        require(ChronoUnit.DAYS.between(weekOneStart, endDate) / 7 < MAX_TERM_WEEKS)
    }

    /** Returns the school week number for a date in the term, or null outside the term. */
    fun weekNumber(date: LocalDate): Int? {
        if (date.isBefore(startDate) || date.isAfter(endDate) || date.isBefore(weekOneStart)) return null
        return (ChronoUnit.DAYS.between(weekOneStart, date) / 7 + 1).toInt()
    }

    companion object {
        const val MAX_TERM_WEEKS = 60
    }
}

data class SectionTime(
    val section: Int,
    val start: LocalTime,
    val end: LocalTime
) {
    init {
        require(section in 1..20)
        require(end.isAfter(start))
    }
}

data class CourseOccurrence(
    val course: ParsedCourse,
    val meeting: CourseMeeting,
    val date: LocalDate,
    val startTime: LocalTime?,
    val endTime: LocalTime?
)

/**
 * Resolves recurrent course meetings without expanding them to calendar-event rows. Overlapping
 * meetings are retained as separate occurrences for the timetable UI to lay out side by side.
 */
object TimetableScheduleMath {

    @JvmStatic
    fun weekNumber(term: AcademicTermDates, date: LocalDate): Int? = term.weekNumber(date)

    @JvmStatic
    fun coursesOn(
        courses: List<ParsedCourse>,
        term: AcademicTermDates,
        date: LocalDate,
        sectionTimes: List<SectionTime> = emptyList()
    ): List<CourseOccurrence> {
        val week = term.weekNumber(date) ?: return emptyList()
        val timesBySection = sectionTimes.associateBy { it.section }
        return courses.flatMap { course ->
            course.meetings.mapNotNull { meeting ->
                if (meeting.weekday != date.dayOfWeek.value || week !in meeting.weeks) return@mapNotNull null
                val firstTime = timesBySection[meeting.firstSection]
                val lastTime = timesBySection[meeting.lastSection]
                CourseOccurrence(
                    course = course,
                    meeting = meeting,
                    date = date,
                    startTime = firstTime?.start,
                    endTime = lastTime?.end
                )
            }
        }.sortedWith(compareBy<CourseOccurrence> { it.meeting.firstSection }.thenBy { it.course.name })
    }
}
