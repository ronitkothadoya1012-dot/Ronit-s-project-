package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SpeechHistoryDao {
    @Query("SELECT * FROM speech_history ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<SpeechHistoryEntity>>

    @Query(
        """
        SELECT * FROM speech_history
        WHERE text LIKE '%' || :query || '%'
           OR voiceName LIKE '%' || :query || '%'
           OR styleSummary LIKE '%' || :query || '%'
        ORDER BY createdAt DESC
        """
    )
    fun search(query: String): Flow<List<SpeechHistoryEntity>>

    @Query("SELECT * FROM speech_history WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): SpeechHistoryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: SpeechHistoryEntity): Long

    @Query("DELETE FROM speech_history WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM speech_history")
    suspend fun deleteAll()
}
