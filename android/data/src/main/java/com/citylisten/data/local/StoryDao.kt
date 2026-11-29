package com.citylisten.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/**
 * Объект доступа к данным для чтения и записи кэшированных историй.
 */
@Dao
interface StoryDao {
    /**
     * Вставляет историю, заменяя существующую запись с тем же id.
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(story: StoryEntity)

    /**
     * Возвращает самую новую кэшированную историю для места и языка с указанной версией контента.
     */
    @Query("SELECT * FROM stories WHERE placeId = :placeId AND language = :language AND version = :version ORDER BY createdAt DESC LIMIT 1")
    suspend fun getCached(placeId: String, language: String, version: Int): StoryEntity?

    /**
     * Наблюдает за всеми сохранёнными историями в порядке от новых к старым.
     */
    @Query("SELECT * FROM stories ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<StoryEntity>>
}