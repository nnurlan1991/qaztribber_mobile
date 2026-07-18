package com.example.transcriber

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File

/**
 * Единое место для файлового хранилища сессий.
 *
 * Пункт 4: сессии хранятся в app-specific external storage — доступна как обычная
 * системная папка через любой файловый менеджер (путь: /Android/data/com.example.transcriber/files/).
 * Каждая сессия — отдельная папка с названием сессии, содержащая:
 *   audio.wav          — исходная аудиодорожка
 *   audio.pcm          — сырой PCM (для BATCH-записей с микрофона)
 *   audio.m4a          — сжатая AAC-копия для воспроизведения
 *   transcript.txt     — текст транскрибации
 *   meta.json          — JSON с параметрами сессии
 */
object FileStorage {

    private const val ROOT_DIR = "qaztriber"
    private const val SESSIONS_DIR = "sessions"

    fun rootDir(context: Context): File =
        File(context.getExternalFilesDir(null), ROOT_DIR).apply { mkdirs() }

    fun sessionsDir(context: Context): File =
        File(rootDir(context), SESSIONS_DIR).apply { mkdirs() }

    /**
     * Папка сессии по ID. Имя папки = sessionId для внутренней консистентности.
     * Пользовательское имя сохраняется в meta.json.
     */
    fun sessionDir(context: Context, sessionId: String): File =
        File(sessionsDir(context), sessionId).apply { mkdirs() }

    fun audioPcmFile(context: Context, sessionId: String): File =
        File(sessionDir(context, sessionId), "audio.wav").let { if (it.exists()) it else File(sessionDir(context, sessionId), "audio.pcm") }

    fun audioWavFile(context: Context, sessionId: String): File =
        File(sessionDir(context, sessionId), "audio.wav")

    fun transcriptFile(context: Context, sessionId: String): File =
        File(sessionDir(context, sessionId), "transcript.txt")

    fun metaFile(context: Context, sessionId: String): File =
        File(sessionDir(context, sessionId), "meta.json")

    /** Файлы сессии физически существуют на диске. */
    fun exists(context: Context, sessionId: String): Boolean =
        sessionDir(context, sessionId).exists() &&
            (audioPcmFile(context, sessionId).exists() ||
                audioWavFile(context, sessionId).exists() ||
                transcriptFile(context, sessionId).exists())

    /** Аудиофайл доступен (именно звук, не только текст). */
    fun hasAudio(context: Context, sessionId: String): Boolean =
        audioPcmFile(context, sessionId).exists() || audioWavFile(context, sessionId).exists()

    fun hasTranscript(context: Context, sessionId: String): Boolean =
        transcriptFile(context, sessionId).exists()

    fun readTranscript(context: Context, sessionId: String): String =
        transcriptFile(context, sessionId).takeIf { it.exists() }
            ?.readText(Charsets.UTF_8) ?: ""

    fun writeTranscript(context: Context, sessionId: String, text: String) {
        transcriptFile(context, sessionId).writeText(text, Charsets.UTF_8)
    }

    /**
     * Пункт 4: записывает JSON с параметрами сессии.
     * Содержит: displayName, дата, длительность, источник, модель, статус.
     */
    fun writeMeta(context: Context, sessionId: String, meta: SessionMeta) {
        val json = buildString {
            append("{\n")
            append("  \"sessionId\": \"${escapeJson(meta.sessionId)}\",\n")
            append("  \"displayName\": ${if (meta.displayName != null) "\"${escapeJson(meta.displayName)}\"" else "null"},\n")
            append("  \"createdAt\": ${meta.createdAt},\n")
            append("  \"durationMs\": ${meta.durationMs},\n")
            append("  \"sourceType\": \"${escapeJson(meta.sourceType)}\",\n")
            append("  \"modelUsed\": \"${escapeJson(meta.modelUsed)}\",\n")
            append("  \"status\": \"${escapeJson(meta.status)}\"\n")
            append("}")
        }
        metaFile(context, sessionId).writeText(json, Charsets.UTF_8)
    }

    private fun escapeJson(s: String): String = s.replace("\\", "\\\\").replace("\"", "\\\"")

    /** Удаляет все файлы сессии. Возвращает true если хотя бы один файл был удалён. */
    fun deleteSession(context: Context, sessionId: String): Boolean {
        val dir = sessionDir(context, sessionId)
        return dir.exists() && dir.deleteRecursively()
    }

    /** content:// URI для шеринга файла сессии вовне (через FileProvider). */
    fun shareUri(context: Context, file: File): Uri =
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)

    /** Размер аудиофайла в байтах (pcm или wav), или 0 если отсутствует. */
    fun audioSizeBytes(context: Context, sessionId: String): Long {
        val pcm = audioPcmFile(context, sessionId)
        if (pcm.exists()) return pcm.length()
        val wav = audioWavFile(context, sessionId)
        return if (wav.exists()) wav.length() else 0L
    }

    fun m4aFile(context: Context, sessionId: String): File =
        File(sessionDir(context, sessionId), "audio.m4a")

    /** Суммарный размер всех аудиофайлов во всех сессиях. */
    fun totalAudioSizeBytes(context: Context): Long {
        val sessionsDir = sessionsDir(context)
        if (!sessionsDir.exists()) return 0L
        return sessionsDir.listFiles()?.sumOf { sessionDir ->
            if (sessionDir.isDirectory) {
                audioPcmFile(context, sessionDir.name).let { if (it.exists()) it.length() else 0L } +
                audioWavFile(context, sessionDir.name).let { if (it.exists()) it.length() else 0L } +
                m4aFile(context, sessionDir.name).let { if (it.exists()) it.length() else 0L }
            } else 0L
        } ?: 0L
    }

    /**
     * Удаляет все аудиофайлы (pcm + wav + m4a) во всех сессиях.
     * Тексты транскрипций и записи в БД сохраняются.
     * Возвращает количество удалённых файлов.
     */
    fun deleteAllAudio(context: Context): Int {
        val sessionsDir = sessionsDir(context)
        if (!sessionsDir.exists()) return 0
        var count = 0
        sessionsDir.listFiles()?.forEach { sessionDir ->
            if (sessionDir.isDirectory) {
                audioPcmFile(context, sessionDir.name).takeIf { it.exists() }?.let { it.delete(); count++ }
                audioWavFile(context, sessionDir.name).takeIf { it.exists() }?.let { it.delete(); count++ }
                m4aFile(context, sessionDir.name).takeIf { it.exists() }?.let { it.delete(); count++ }
            }
        }
        return count
    }
}

/** Параметры сессии для сохранения в meta.json (пункт 4). */
data class SessionMeta(
    val sessionId: String,
    val displayName: String?,
    val createdAt: Long,
    val durationMs: Long,
    val sourceType: String,
    val modelUsed: String,
    val status: String
)
