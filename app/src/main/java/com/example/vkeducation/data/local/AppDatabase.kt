package com.example.vkeducation.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(entities = [AppDetailsEntity::class], version = 1, exportSchema = true)
@TypeConverters(ScreenshotUrlsConverter::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun appDetailsDao(): AppDetailsDao
}
