package com.example.transcriber.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.transcriber.TranscriptionStatus

/**
 * Одна строка локального Audit Log-а. Поля соответствуют ТЗ задачи 2:
 * timestamp, original_filename, status, duration, storage_path, user_id —
 * плюс служебные поля для UI (превью, модель, ошибка).
 *
 * storagePath хранит ОТНОСИТЕЛЬНЫЙ путь к папке сессии (от external-files root),
 * чтобы пережить перенос приложения. Абсолютный путь вычисляется через FileStorage.
 */
@Entity(
    tableName = "sessions",
    indices = [Index("userId"), Index("createdAt"), Index("status")]
)
data class SessionEntity(
    @PrimaryKey
    val id: String,
    val createdAt: Long,
    val originalFilename: String?,
    val sourceType: String,            // MIC / FILE / DICTAPHONE
    val status: String,                // TranscriptionStatus.name
    val durationMs: Long,
    val storagePath: String,           // относительный путь к папке сессии
    val userId: String,
    val transcriptPreview: String = "",
    val modelUsed: String = "small",
    val errorMessage: String? = null,
    val progressCurrent: Int = 0,
    val progressTotal: Int = 0,
    val sourceUri: String? = null,     // для FILE/DICTAPHONE — uri исходного файла
    val displayName: String? = null    // пользовательское имя сессии; null → нумерация по умолчанию
) {
    val statusEnum: TranscriptionStatus get() = TranscriptionStatus.fromName(status)

    /** Имя сессии для UI: пользовательское, если задано, иначе дефолтный префикс + номер. */
    fun displayTitle(defaultNumber: Int, prefix: String = "Сессия"): String =
        displayName?.takeIf { it.isNotBlank() } ?: "$prefix $defaultNumber"

    /**
     * Стабильный номер сессии по порядку создания (старейшая = 1).
     * Не меняется при добавлении новых сессий — только при удалении образуются «дыры».
     */
    fun stableNumberIn(allSessions: List<SessionEntity>): Int =
        allSessions.count { it.createdAt < createdAt || (it.createdAt == createdAt && it.id < id) } + 1
}
