package com.example.transcriber

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.work.WorkManager
import com.example.transcriber.db.SessionEntity

/**
 * Восстановление прерванных задач транскрибации при запуске приложения (задача 4).
 *
 * Сценарии:
 *  — приложение убито системой во время фоновой транскрибации → WorkManager
 *    сам доставит результат, но если задача была в БД со статусом TRANSCRIBING
 *    без живого воркера — перепостановим;
 *  — запись прервана (INTERRUPTED) и есть аудиофайл → предложим пост-обработку;
 *  — файлы удалены вручную → пометим ERROR «файл удалён».
 */
object TranscriptionResumer {

    private const val TAG = "TranscriptionResumer"

    suspend fun resumePending(context: Context, repo: SessionRepository) {
        val pending = repo.resumableSessions()
        if (pending.isEmpty()) return
        Log.i(TAG, "Найдено ${pending.size} возобновляемых сессий")

        for (session in pending) {
            val hasAudio = FileStorage.hasAudio(context, session.id)
            when {
                session.statusEnum == TranscriptionStatus.RECORDING -> {
                    // Активная запись прервана (процесс убит). Аудиофайл мог сохраниться частично.
                    if (hasAudio) {
                        repo.updateStatus(session.id, TranscriptionStatus.INTERRUPTED, "Запись прервана — можно обработать")
                    } else {
                        repo.updateStatus(session.id, TranscriptionStatus.ERROR, "Запись прервана, аудио не сохранилось")
                    }
                }
                !hasAudio && session.sourceUri == null -> {
                    // Нет ни файла, ни uri — обработать нечего.
                    repo.updateStatus(session.id, TranscriptionStatus.ERROR, "Файл удалён с вашего устройства")
                }
                session.statusEnum in setOf(
                    TranscriptionStatus.BUFFERING,
                    TranscriptionStatus.SENDING,
                    TranscriptionStatus.TRANSCRIBING,
                    TranscriptionStatus.SAVING,
                    TranscriptionStatus.INTERRUPTED
                ) -> {
                    val sourceUri = determineSourceUri(context, session)
                    if (sourceUri != null) {
                        Log.i(TAG, "Возобновляем транскрибацию сессии ${session.id}")
                        TranscriptionWorker.enqueue(
                            context, session.id, sourceUri, session.modelUsed, session.userId
                        )
                    } else {
                        repo.updateStatus(session.id, TranscriptionStatus.ERROR, "Исходный файл недоступен")
                    }
                }
                else -> Unit
            }
        }
    }

    private fun determineSourceUri(context: Context, session: SessionEntity): Uri? {
        // Приоритет: локальный WAV (микрофон BATCH) → локальный PCM → исходный uri (файл/диктофон).
        val wav = FileStorage.audioWavFile(context, session.id)
        if (wav.exists()) return Uri.fromFile(wav)
        val pcm = FileStorage.audioPcmFile(context, session.id)
        if (pcm.exists()) {
            // PCM без заголовка — оборачиваем в WAV, чтобы MediaExtractor его прочитал.
            return runCatching {
                WavWriter.wrapPcmAsWav(pcm, wav)
                runCatching { pcm.delete() }
                Uri.fromFile(wav)
            }.getOrNull()
        }
        return session.sourceUri?.let { Uri.parse(it) }
    }

    /** Проверяет, есть ли живая задача WorkManager для сессии. */
    fun isWorkRunning(context: Context, sessionId: String): Boolean {
        val infos = WorkManager.getInstance(context).getWorkInfosForUniqueWork("transcribe_$sessionId")
        return runCatching { infos.get() }.getOrNull()
            ?.any { it.state == androidx.work.WorkInfo.State.RUNNING || it.state == androidx.work.WorkInfo.State.ENQUEUED }
            ?: false
    }
}
