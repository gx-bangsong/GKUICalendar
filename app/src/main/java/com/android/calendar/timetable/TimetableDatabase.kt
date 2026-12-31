/*
 * Copyright (C) 2026 The Etar Calendar Authors
 */
package com.android.calendar.timetable

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        TimetableProfileEntity::class,
        AcademicTermEntity::class,
        SectionTimeEntity::class,
        TimetableCourseEntity::class,
        CourseMeetingEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class TimetableDatabase : RoomDatabase() {
    abstract fun timetableDao(): TimetableDao

    companion object {
        @Volatile
        private var instance: TimetableDatabase? = null

        fun get(context: Context): TimetableDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(
                context.applicationContext,
                TimetableDatabase::class.java,
                "local_timetable.db"
            ).build().also { instance = it }
        }
    }
}
