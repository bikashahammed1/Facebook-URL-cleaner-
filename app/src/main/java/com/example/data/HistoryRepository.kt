package com.example.data

import com.example.domain.ConversionStatus
import com.example.domain.UrlResultItem
import com.example.domain.UrlSourceType
import kotlinx.coroutines.flow.Flow

class HistoryRepository(private val historyDao: HistoryDao) {

    val sessions: Flow<List<ProcessingSessionEntity>> = historyDao.observeAllSessions()

    suspend fun saveSession(
        results: List<UrlResultItem>,
        sourceLabel: String = "Manual",
    ): Long {
        if (results.isEmpty()) return -1L
        val success = results.count { it.status == ConversionStatus.SUCCESS }
        val failed = results.count { it.status == ConversionStatus.FAILED }
        val duplicate = results.count { it.status == ConversionStatus.DUPLICATE }
        val now = System.currentTimeMillis()
        val sessionId = historyDao.insertSession(
            ProcessingSessionEntity(
                timestampMs = now,
                totalCount = results.size,
                successCount = success,
                failedCount = failed,
                duplicateCount = duplicate,
                sourceLabel = sourceLabel,
            )
        )
        // Persist in chunks to handle large bulk sessions safely within SQLite bind limits
        results.chunked(400).forEach { chunk ->
            val entities = chunk.map { item ->
                ProcessedUrlEntity(
                    sessionId = sessionId,
                    originalUrl = item.originalUrl,
                    cleanUrl = item.cleanUrl,
                    status = item.status.name,
                    sourceType = item.sourceType.name,
                    reason = item.reason,
                    timestampMs = item.timestampMs,
                )
            }
            historyDao.insertUrls(entities)
        }
        return sessionId
    }

    suspend fun getSessionResults(sessionId: Long): List<UrlResultItem> {
        return historyDao.getUrlsForSession(sessionId).map { entity ->
            UrlResultItem(
                id = entity.id,
                originalUrl = entity.originalUrl,
                cleanUrl = entity.cleanUrl,
                status = runCatching { ConversionStatus.valueOf(entity.status) }
                    .getOrDefault(ConversionStatus.FAILED),
                sourceType = runCatching { UrlSourceType.valueOf(entity.sourceType) }
                    .getOrDefault(UrlSourceType.UNKNOWN),
                reason = entity.reason,
                timestampMs = entity.timestampMs,
            )
        }
    }

    suspend fun getAllResultsOnce(): List<UrlResultItem> {
        return historyDao.getAllUrlsOnce().map { entity ->
            UrlResultItem(
                id = entity.id,
                originalUrl = entity.originalUrl,
                cleanUrl = entity.cleanUrl,
                status = runCatching { ConversionStatus.valueOf(entity.status) }
                    .getOrDefault(ConversionStatus.FAILED),
                sourceType = runCatching { UrlSourceType.valueOf(entity.sourceType) }
                    .getOrDefault(UrlSourceType.UNKNOWN),
                reason = entity.reason,
                timestampMs = entity.timestampMs,
            )
        }
    }

    suspend fun deleteSession(sessionId: Long) {
        historyDao.deleteSessionById(sessionId)
    }

    suspend fun clearAll() {
        historyDao.clearAllSessions()
    }
}
