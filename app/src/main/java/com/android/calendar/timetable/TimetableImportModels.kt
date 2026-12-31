/*
 * Copyright (C) 2026 The Etar Calendar Authors
 */
package com.android.calendar.timetable

/**
 * A recurring meeting parsed from the Guilin University of Technology academic system.
 * Weekdays use ISO numbering (Monday = 1 ... Sunday = 7); sections are inclusive and 1-based.
 */
data class CourseMeeting(
    val weekday: Int,
    val firstSection: Int,
    val lastSection: Int,
    val weeks: Set<Int>,
    val room: String = ""
) {
    init {
        require(weekday in 1..7) { "weekday must be ISO day 1..7" }
        require(firstSection > 0) { "firstSection must be positive" }
        require(lastSection >= firstSection) { "lastSection must not precede firstSection" }
        require(weeks.isNotEmpty() && weeks.all { it > 0 }) { "weeks must contain positive week numbers" }
    }
}

data class ParsedCourse(
    val name: String,
    val teacher: String = "",
    val courseCode: String = "",
    val meetings: List<CourseMeeting>
) {
    init {
        require(name.isNotBlank()) { "course name must not be blank" }
        require(meetings.isNotEmpty()) { "course must have at least one scheduled meeting" }
    }
}

/** Parsed data is only a preview. Callers must ask the user to review it before replacing a term. */
data class TimetableImportPreview(
    val source: String,
    val termName: String?,
    val courses: List<ParsedCourse>,
    val warnings: List<String>
) {
    val meetingCount: Int get() = courses.sumOf { it.meetings.size }
}

class TimetableParseException(message: String) : IllegalArgumentException(message)
