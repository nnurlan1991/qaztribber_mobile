package com.example.transcriber

import android.content.Context
import com.example.transcriber.db.AppDatabase
import com.example.transcriber.db.SessionEntity
import kotlinx.coroutines.flow.Flow

/**
 * Связывает Room-DAO с файловым хранилищем и предоставляет единый API
 * для оркестратора записи, воркера и UI.
 *
 * Все методы, принимающие Context, используют applicationContext.
 */
class SessionRepository(private val context: Context) {

    private val dao = AppDatabase.get(context).sessionDao()

    fun observeUserSessions(userId: String): Flow<List<SessionEntity>> =
        dao.observeUserSessions(userId)

    fun observeAllSessions(): Flow<List<SessionEntity>> = dao.observeAllSessions()

    fun observeSession(id: String): Flow<SessionEntity?> = dao.observeById(id)

    suspend fun getById(id: String): SessionEntity? = dao.getById(id)

    /** Создаёт новую сессию и подготавливает её файловую папку. */
    suspend fun createSession(
        sessionId: String,
        sourceType: String,
        originalFilename: String?,
        durationMs: Long,
        userId: String,
        modelUsed: String,
        sourceUri: String? = null
    ): SessionEntity {
        FileStorage.sessionDir(context, sessionId) // создаёт папку
        val session = SessionEntity(
            id = sessionId,
            createdAt = System.currentTimeMillis(),
            originalFilename = originalFilename,
            sourceType = sourceType,
            status = TranscriptionStatus.RECORDING.name,
            durationMs = durationMs,
            storagePath = "QazTriber/sessions/$sessionId",
            userId = userId,
            modelUsed = modelUsed,
            sourceUri = sourceUri
        )
        dao.upsert(session)
        writeSessionMeta(session)
        return session
    }

    suspend fun updateStatus(id: String, status: TranscriptionStatus, error: String? = null) {
        dao.updateStatus(id, status.name, error)
    }

    suspend fun updateProgress(id: String, current: Int, total: Int) {
        dao.updateProgress(id, current, total)
    }

    /** Переименование сессии. Пустая строка/blank → сброс к дефолтной нумерации. */
    suspend fun renameSession(id: String, name: String?) {
        dao.updateDisplayName(id, name?.trim()?.takeIf { it.isNotBlank() })
        getById(id)?.let { writeSessionMeta(it) }
    }

    /** Обновить модель, используемую для транскрибации сессии. */
    suspend fun updateModelUsed(id: String, model: String) {
        dao.updateModelUsed(id, model)
        getById(id)?.let { writeSessionMeta(it) }
    }

    suspend fun finalizeTranscript(id: String, text: String, status: TranscriptionStatus) {
        FileStorage.writeTranscript(context, id, text)
        val preview = text.take(120).replace("\n", " ").trim()
        dao.updateTranscript(id, preview, status.name)
        // Пункт 4: обновляем meta.json с актуальными параметрами
        getById(id)?.let { writeSessionMeta(it) }
    }

    /** Обновляет только превью и статус (без записи файла) — для живого прогресса. */
    suspend fun updateTranscript(id: String, preview: String, status: TranscriptionStatus) {
        dao.updateTranscript(id, preview.take(120).replace("\n", " "), status.name)
    }

    /** Пункт 4: записывает meta.json с параметрами сессии. */
    private suspend fun writeSessionMeta(session: SessionEntity) {
        FileStorage.writeMeta(context, session.id, SessionMeta(
            sessionId = session.id,
            displayName = session.displayName,
            createdAt = session.createdAt,
            durationMs = session.durationMs,
            sourceType = session.sourceType,
            modelUsed = session.modelUsed,
            status = session.status
        ))
    }

    /** Физически удаляет файлы сессии; запись в БД остаётся (показ «файл удалён»). */
    suspend fun deleteFilesOnly(id: String) {
        FileStorage.deleteSession(context, id)
    }

    /** Полное удаление и файлов, и записи в БД. */
    suspend fun deleteSession(id: String) {
        FileStorage.deleteSession(context, id)
        dao.deleteById(id)
    }

    /** Зависшие сессии, которые нужно возобновить при запуске приложения. */
    suspend fun resumableSessions(): List<SessionEntity> =
        dao.getByStatuses(TranscriptionStatus.RESUMABLE_SET.map { it.name })

    /** Файлы сессии есть на диске? Используется UI для показа «файл удалён». */
    fun filesExist(id: String): Boolean = FileStorage.exists(context, id)
}
