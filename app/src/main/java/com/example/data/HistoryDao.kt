package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface HistoryDao {
    @Query("SELECT * FROM processing_sessions ORDER BY timestampMs DESC")
    fun observeAllSessions(): Flow<List<ProcessingSessionEntity>>

    @Query("SELECT * FROM processed_urls WHERE sessionId = :sessionId ORDER BY id ASC")
    suspend fun getUrlsForSession(sessionId: Long): List<ProcessedUrlEntity>

    @Query("SELECT * FROM processed_urls ORDER BY timestampMs DESC")
    suspend fun getAllUrlsOnce(): List<ProcessedUrlEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: ProcessingSessionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUrls(urls: List<ProcessedUrlEntity>)

    @Query("DELETE FROM processing_sessions WHERE id = :sessionId")
    suspend fun deleteSessionById(sessionId: Long)

    @Query("DELETE FROM processing_sessions")
    suspend fun clearAllSessions()
}
