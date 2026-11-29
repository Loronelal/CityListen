package com.citylisten.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * База данных Room для локально кэшированных и сохранённых историй.
 */
@Database(entities = [StoryEntity::class], version = 4, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    /**
     * Возвращает DAO для доступа к сохранённым историям.
     */
    abstract fun storyDao(): StoryDao

    companion object {
        /**
         * Координаты историй нужны для отображения сохранённых историй на карте.
         * У старых историй координаты остаются null; они по-прежнему открываются из истории.
         */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE stories ADD COLUMN latitude REAL")
                db.execSQL("ALTER TABLE stories ADD COLUMN longitude REAL")
            }
        }

        /**
         * Теперь истории записывают версию контента, которой были созданы. Старые
         * записи остаются в истории, но не переиспользуются как кэш после изменения
         * данных места или промпта.
         */
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE stories ADD COLUMN version INTEGER NOT NULL DEFAULT 1"
                )
            }
        }

        /**
         * Теперь промпт создаёт истории о районах и фактические описания
         * учреждений. Схема не изменилась; увеличение STORY_CACHE_VERSION
         * делает старые записи невидимыми для кэша, поэтому они создаются заново.
         */
        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // No schema change: the cache version is filtered in the query.
            }
        }
    }
}