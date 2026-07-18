package com.example.transcriber.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface SessionDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(session: SessionEntity)

    @Update
    suspend fun update(session: SessionEntity)

    @Query("SELECT * FROM sessions WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): SessionEntity?

    @Query("SELECT * FROM sessions WHERE id = :id LIMIT 1")
    fun observeById(id: String): Flow<SessionEntity?>

    @Query("SELECT * FROM sessions WHERE userId = :userId ORDER BY createdAt DESC")
    fun observeUserSessions(userId: String): Flow<List<SessionEntity>>

    @Query("SELECT * FROM sessions ORDER BY createdAt DESC")
    fun observeAllSessions(): Flow<List<SessionEntity>>

    @Query("SELECT * FROM sessions WHERE status IN (:statuses)")
    suspend fun getByStatuses(statuses: List<String>): List<SessionEntity>

    @Query("UPDATE sessions SET status = :status, errorMessage = :error WHERE id = :id")
    suspend fun updateStatus(id: String, status: String, error: String? = null)

    @Query("UPDATE sessions SET transcriptPreview = :preview, status = :status WHERE id = :id")
    suspend fun updateTranscript(id: String, preview: String, status: String)

    @Query("UPDATE sessions SET progressCurrent = :current, progressTotal = :total WHERE id = :id")
    suspend fun updateProgress(id: String, current: Int, total: Int)

    @Query("UPDATE sessions SET displayName = :name WHERE id = :id")
    suspend fun updateDisplayName(id: String, name: String?)

    @Query("UPDATE sessions SET modelUsed = :model WHERE id = :id")
    suspend fun updateModelUsed(id: String, model: String)

    @Query("DELETE FROM sessions WHERE id = :id")
    suspend fun deleteById(id: String)
}
