package com.rahmanilab.lingodo.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.rahmanilab.lingodo.data.local.entity.DictionaryCacheEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface DictionaryCacheDao {

    @Query(
        """
        SELECT * FROM dictionary_cache
        WHERE normalizedWord = :word AND normalizedPos = :pos
          AND sourceLanguage = :source AND targetLanguage = :target
        LIMIT 1
        """
    )
    suspend fun find(word: String, pos: String, source: String, target: String): DictionaryCacheEntity?

    /** REPLACE on the unique key, so a fresh lookup overwrites the stale entry. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: DictionaryCacheEntity)

    @Query("SELECT COUNT(*) FROM dictionary_cache")
    fun observeCount(): Flow<Int>

    @Query("DELETE FROM dictionary_cache")
    suspend fun clear()
}
