package com.citylisten.di

import android.content.Context
import androidx.room.Room
import com.citylisten.data.local.AppDatabase
import com.citylisten.data.local.StoryDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Модуль Hilt, предоставляющий базу данных Room и её DAO для singleton-компонента.
 */
@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    /**
     * Предоставляет singleton [AppDatabase] на основе файла `citylisten.db` со всеми применёнными миграциями схемы.
     */
    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): AppDatabase {
        return Room.databaseBuilder(
            context,
            AppDatabase::class.java,
            "citylisten.db"
        )
            .addMigrations(
                AppDatabase.MIGRATION_1_2,
                AppDatabase.MIGRATION_2_3,
                AppDatabase.MIGRATION_3_4
            )
            .build()
    }

    /**
     * Предоставляет [StoryDao], полученный из singleton-экземпляра базы данных.
     */
    @Provides
    fun provideStoryDao(db: AppDatabase): StoryDao = db.storyDao()
}