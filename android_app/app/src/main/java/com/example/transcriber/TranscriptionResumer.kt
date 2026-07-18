package com.example.transcriber

import android.content.Context
import android.util.Log
import androidx.work.WorkManager

/**
 * Восстановление прерванных задач при запуске приложения.
 *
 * Пункт 5: автоматальный перезапуск прерванных транскрибаций убран.
 * Теперь только помечаем прерванные сессии как INTERRUPTED для корректного
 * отображения в UI. Возобновление или перезапуск — только по явному действию
 * пользователя (кнопка «Транскрибировать заново»).
 */
object TranscriptionResumer {

    private const val TAG = "TranscriptionResumer"

    suspend fun markInterrupted(context: Context, repo: SessionRepository) {
        val pending = repo.resumableSessions()
        if (pending.isEmpty()) return
        Log.i(TAG, "Найдено ${pending.size} возобновляемых сессий — помечаем как прерванные")

        for (session in pending) {
            val hasAudio = FileStorage.hasAudio(context, session.id)
            when {
                session.statusEnum == TranscriptionStatus.RECORDING -> {
                    if (hasAudio) {
                        repo.updateStatus(session.id, TranscriptionStatus.INTERRUPTED, "Запись прервана — можно обработать")
                    } else {
                        repo.updateStatus(session.id, TranscriptionStatus.ERROR, "Запись прервана, аудио не сохранилось")
                    }
                }
                !hasAudio && session.sourceUri == null -> {
                    repo.updateStatus(session.id, TranscriptionStatus.ERROR, "Файл удалён с вашего устройства")
                }
                session.statusEnum in setOf(
                    TranscriptionStatus.BUFFERING,
                    TranscriptionStatus.SENDING,
                    TranscriptionStatus.TRANSCRIBING,
                    TranscriptionStatus.SAVING
                ) -> {
                    // Пункт 5: не перезапускаем автоматически — помечаем как прерванные.
                    repo.updateStatus(session.id, TranscriptionStatus.INTERRUPTED, "Транскрибация прервана — можно перезапустить")
                }
                else -> Unit
            }
        }
    }

    /** Проверяет, есть ли живая задача WorkManager для сессии. */
    fun isWorkRunning(context: Context, sessionId: String): Boolean {
        val infos = WorkManager.getInstance(context).getWorkInfosForUniqueWork("transcribe_$sessionId")
        return runCatching { infos.get() }.getOrNull()
            ?.any { it.state == androidx.work.WorkInfo.State.RUNNING || it.state == androidx.work.WorkInfo.State.ENQUEUED }
            ?: false
    }
}
