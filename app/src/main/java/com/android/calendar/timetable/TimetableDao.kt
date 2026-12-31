/*
 * Copyright (C) 2026 The Etar Calendar Authors
 */
package com.android.calendar.timetable

import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Relation
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface TimetableDao {
    @Query("SELECT * FROM timetable_profiles ORDER BY created_at_millis, display_name")
    fun observeProfiles(): Flow<List<TimetableProfileEntity>>

    @Query("SELECT * FROM timetable_profiles WHERE id = :id")
    suspend fun getProfile(id: String): TimetableProfileEntity?

    @Query("SELECT * FROM timetable_profiles ORDER BY created_at_millis, display_name LIMIT 1")
    suspend fun getFirstProfile(): TimetableProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putProfile(profile: TimetableProfileEntity)

    @Query("DELETE FROM timetable_profiles WHERE id = :id")
    suspend fun deleteProfile(id: String)

    @Query("SELECT * FROM timetable_terms WHERE profile_id = :profileId ORDER BY start_epoch_day DESC")
    fun observeTerms(profileId: String): Flow<List<AcademicTermEntity>>

    @Query("SELECT * FROM timetable_terms WHERE profile_id = :profileId AND start_epoch_day <= :epochDay AND end_epoch_day >= :epochDay ORDER BY start_epoch_day DESC LIMIT 1")
    suspend fun findTermForDate(profileId: String, epochDay: Long): AcademicTermEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putTerm(term: AcademicTermEntity)

    @Query("SELECT * FROM timetable_sections WHERE term_id = :termId ORDER BY section_number")
    suspend fun getSections(termId: String): List<SectionTimeEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putSections(sections: List<SectionTimeEntity>)

    @Query("DELETE FROM timetable_sections WHERE term_id = :termId")
    suspend fun deleteSections(termId: String)

    @Transaction
    @Query("SELECT * FROM timetable_courses WHERE term_id = :termId ORDER BY name")
    fun observeCourses(termId: String): Flow<List<CourseWithMeetings>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putCourses(courses: List<TimetableCourseEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putMeetings(meetings: List<CourseMeetingEntity>)

    @Query("DELETE FROM timetable_courses WHERE term_id = :termId")
    suspend fun deleteCourses(termId: String)

    /** Replace one semester as a single transaction, so a failed import never leaves half a grid. */
    @Transaction
    suspend fun replaceTermSchedule(
        term: AcademicTermEntity,
        sections: List<SectionTimeEntity>,
        courses: List<TimetableCourseEntity>,
        meetings: List<CourseMeetingEntity>
    ) {
        putTerm(term)
        deleteCourses(term.id)
        deleteSections(term.id)
        putSections(sections)
        putCourses(courses)
        putMeetings(meetings)
    }
}

data class CourseWithMeetings(
    @Embedded val course: TimetableCourseEntity,
    @Relation(parentColumn = "id", entityColumn = "course_id")
    val meetings: List<CourseMeetingEntity>
)
