/*
 * Copyright (C) 2026 The Etar Calendar Authors
 */
package com.android.calendar.timetable

import java.time.LocalDate
import java.util.UUID

/**
 * Persists a reviewed import locally. Call only after the user has confirmed the preview and the
 * semester dates; replacement of a term and its period template is atomic.
 */
class TimetableImportStore(private val dao: TimetableDao) {

    suspend fun replaceAfterConfirmation(
        profileId: String,
        termId: String,
        termName: String,
        startDate: LocalDate,
        endDate: LocalDate,
        weekOneStart: LocalDate,
        schoolDays: Set<Int>,
        sectionTimes: List<SectionTime>,
        preview: TimetableImportPreview
    ) {
        require(profileId.isNotBlank())
        require(termId.isNotBlank())
        require(schoolDays.isNotEmpty() && schoolDays.all { it in 1..7 })
        require(preview.courses.isNotEmpty())
        require(sectionTimes.map { it.section }.distinct().size == sectionTimes.size)
        require(dao.getProfile(profileId) != null) { "profile does not exist" }
        val confirmedTerm = AcademicTermDates(termName, startDate, endDate, weekOneStart)
        val maxWeek = confirmedTerm.weekNumber(endDate) ?: error("term dates are invalid")
        require(preview.courses.flatMap { it.meetings }.all { meeting ->
            meeting.weeks.all { it <= maxWeek }
        }) { "import contains a course week outside the confirmed term" }
        require(preview.courses.flatMap { it.meetings }.all { it.weekday in schoolDays }) {
            "import contains a course on a day not enabled in the school timetable template"
        }
        val sectionNumbers = sectionTimes.mapTo(hashSetOf()) { it.section }
        require(preview.courses.flatMap { it.meetings }.all { meeting ->
            (meeting.firstSection..meeting.lastSection).all(sectionNumbers::contains)
        }) { "section-time template is missing one or more imported class periods" }

        val term = AcademicTermEntity(
            id = termId,
            profileId = profileId,
            name = termName,
            source = preview.source,
            startEpochDay = startDate.toEpochDay(),
            endEpochDay = endDate.toEpochDay(),
            weekOneEpochDay = weekOneStart.toEpochDay(),
            schoolDaysMask = schoolDays.fold(0) { mask, day -> mask or (1 shl (day - 1)) }
        )
        val sections = sectionTimes.sortedBy { it.section }.map { section ->
            SectionTimeEntity(
                termId = termId,
                sectionNumber = section.section,
                startMinute = section.start.hour * 60 + section.start.minute,
                endMinute = section.end.hour * 60 + section.end.minute
            )
        }
        val courses = preview.courses.map { parsed ->
            TimetableCourseEntity(
                id = UUID.randomUUID().toString(),
                termId = termId,
                name = parsed.name,
                teacher = parsed.teacher,
                courseCode = parsed.courseCode,
                displayColor = colorFor(parsed.name)
            )
        }
        val meetings = preview.courses.zip(courses).flatMap { (parsed, course) ->
            parsed.meetings.map { meeting ->
                CourseMeetingEntity(
                    id = UUID.randomUUID().toString(),
                    courseId = course.id,
                    weekday = meeting.weekday,
                    firstSection = meeting.firstSection,
                    lastSection = meeting.lastSection,
                    weeksMask = CourseMeetingEntity.encodeWeeks(meeting.weeks),
                    room = meeting.room
                )
            }
        }
        dao.replaceTermSchedule(term, sections, courses, meetings)
    }

    private fun colorFor(name: String): Int = COURSE_COLORS[
        (name.hashCode() and Int.MAX_VALUE) % COURSE_COLORS.size
    ]

    private companion object {
        val COURSE_COLORS = intArrayOf(
            0xFFE57373.toInt(), 0xFF9575CD.toInt(), 0xFF4DB6AC.toInt(), 0xFFFFB74D.toInt(),
            0xFF64B5F6.toInt(), 0xFFAED581.toInt(), 0xFFFF8A65.toInt(), 0xFFBA68C8.toInt(),
            0xFF4FC3F7.toInt(), 0xFFDCE775.toInt(), 0xFFA1887F.toInt(), 0xFF90A4AE.toInt()
        )
    }
}
