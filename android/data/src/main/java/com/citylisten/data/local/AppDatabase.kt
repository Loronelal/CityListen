package com.citylisten.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(entities = [StoryEntity::class], version = 3, exportSchema = false)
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

        /**
         * Stories now record which content version produced them. Old rows stay
         * in history but are not reused as a cache after the place data or the
         * prompt changes.
         */
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE stories ADD COLUMN version INTEGER NOT NULL DEFAULT 1"
                )
            }
        }
    }
}