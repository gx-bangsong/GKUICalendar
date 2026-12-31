/*
 * Copyright (C) 2026 The Etar Calendar Authors
 */
package com.android.calendar.timetable

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "timetable_profiles")
data class TimetableProfileEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "display_name") val displayName: String,
    @ColumnInfo(name = "avatar_color") val avatarColor: Int,
    @ColumnInfo(name = "created_at_millis") val createdAtMillis: Long
)

@Entity(
    tableName = "timetable_terms",
    foreignKeys = [ForeignKey(
        entity = TimetableProfileEntity::class,
        parentColumns = ["id"],
        childColumns = ["profile_id"],
        onDelete = ForeignKey.CASCADE
    )],
    indices = [Index("profile_id"), Index(value = ["profile_id", "start_epoch_day", "end_epoch_day"])]
)
data class AcademicTermEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "profile_id") val profileId: String,
    val name: String,
    val source: String,
    @ColumnInfo(name = "start_epoch_day") val startEpochDay: Long,
    @ColumnInfo(name = "end_epoch_day") val endEpochDay: Long,
    @ColumnInfo(name = "week_one_epoch_day") val weekOneEpochDay: Long,
    @ColumnInfo(name = "school_days_mask") val schoolDaysMask: Int = 0x7f
)

@Entity(
    tableName = "timetable_sections",
    primaryKeys = ["term_id", "section_number"],
    foreignKeys = [ForeignKey(
        entity = AcademicTermEntity::class,
        parentColumns = ["id"],
        childColumns = ["term_id"],
        onDelete = ForeignKey.CASCADE
    )],
    indices = [Index("term_id")]
)
data class SectionTimeEntity(
    @ColumnInfo(name = "term_id") val termId: String,
    @ColumnInfo(name = "section_number") val sectionNumber: Int,
    @ColumnInfo(name = "start_minute") val startMinute: Int,
    @ColumnInfo(name = "end_minute") val endMinute: Int
) {
    init {
        require(sectionNumber in 1..20)
        require(startMinute in 0 until 24 * 60)
        require(endMinute in 1..24 * 60 && endMinute > startMinute)
    }
}

@Entity(
    tableName = "timetable_courses",
    foreignKeys = [ForeignKey(
        entity = AcademicTermEntity::class,
        parentColumns = ["id"],
        childColumns = ["term_id"],
        onDelete = ForeignKey.CASCADE
    )],
    indices = [Index("term_id")]
)
data class TimetableCourseEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "term_id") val termId: String,
    val name: String,
    val teacher: String = "",
    @ColumnInfo(name = "course_code") val courseCode: String = "",
    val campus: String = "",
    val notes: String = "",
    @ColumnInfo(name = "display_color") val displayColor: Int
)

@Entity(
    tableName = "timetable_meetings",
    foreignKeys = [ForeignKey(
        entity = TimetableCourseEntity::class,
        parentColumns = ["id"],
        childColumns = ["course_id"],
        onDelete = ForeignKey.CASCADE
    )],
    indices = [Index("course_id"), Index(value = ["weekday", "first_section", "last_section"])]
)
data class CourseMeetingEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "course_id") val courseId: String,
    /** ISO weekday: Monday = 1 through Sunday = 7. */
    val weekday: Int,
    @ColumnInfo(name = "first_section") val firstSection: Int,
    @ColumnInfo(name = "last_section") val lastSection: Int,
    /** Bit n-1 represents school week n; supports weeks 1..52. */
    @ColumnInfo(name = "weeks_mask") val weeksMask: Long,
    val room: String = "",
    val campus: String = ""
) {
    init {
        require(weekday in 1..7)
        require(firstSection in 1..20 && lastSection in firstSection..20)
        require(weeksMask != 0L && weeksMask >= 0L && weeksMask ushr 52 == 0L)
    }

    fun weeks(): Set<Int> = (1..52).filterTo(linkedSetOf()) { week ->
        weeksMask and (1L shl (week - 1)) != 0L
    }

    companion object {
        fun encodeWeeks(weeks: Set<Int>): Long {
            require(weeks.isNotEmpty() && weeks.all { it in 1..52 })
            return weeks.fold(0L) { mask, week -> mask or (1L shl (week - 1)) }
        }
    }
}
