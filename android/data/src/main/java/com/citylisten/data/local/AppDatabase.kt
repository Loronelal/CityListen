package com.citylisten.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(entities = [StoryEntity::class], version = 2, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun storyDao(): StoryDao

    companion object {
        /**
         * Story coordinates are needed to draw saved stories on the map.
         * Older stories keep null coordinates; they still open from history.
         */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE stories ADD COLUMN latitude REAL")
                db.execSQL("ALTER TABLE stories ADD COLUMN longitude REAL")
            }
        }
    }
}