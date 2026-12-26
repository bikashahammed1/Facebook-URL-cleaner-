package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Room
import androidx.room.RoomDatabase

@Entity(tableName = "processing_sessions")
data class ProcessingSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val timestampMs: Long = System.currentTimeMillis(),
    val totalCount: Int,
    val successCount: Int,
    val failedCount: Int,
    val duplicateCount: Int,
    val sourceLabel: String = "Manual",
)

@Entity(
    tableName = "processed_urls",
    foreignKeys = [
        ForeignKey(
            entity = ProcessingSessionEntity::class,
            parentColumns = ["id"],
            childColumns = ["sessionId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("sessionId")],
)
data class ProcessedUrlEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val sessionId: Long,
    val originalUrl: String,
    val cleanUrl: String,
    val status: String,
    val sourceType: String,
    val reason: String,
    val timestampMs: Long,
)

@Database(
    entities = [ProcessingSessionEntity::class, ProcessedUrlEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun historyDao(): HistoryDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "facebook_url_cleaner.db",
                ).build().also { INSTANCE = it }
            }
        }
    }
}
