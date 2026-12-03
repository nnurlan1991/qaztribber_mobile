package com.example.transcriber

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.ForegroundInfo
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext

/**
 * Устойчивая фоновая транскрибация длинных записей (задача 4).
 *
 * Источник: либо локальный WAV-файл (file:// Uri из BATCH-режима микрофона),
 * либо content:// Uri выбранного/диктофонного аудиофайла.
 *
 * Свойства:
 *  — переживает уход приложения в фон (foreground notification + dataSync type);
 *  — переживает убийство процесса (WorkManager персистентен, START_STICKY-like);
 *  — сообщает прогресс через setProgress() и в БД (для живого UI);
 *  — при ошибке возвращает Result.retry() (до 3 попыток), потом Result.failure().
 *
 * Идемпотентен по sessionId — вызывается с уникальным workName = "transcribe_$sessionId".
 */
class TranscriptionWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    private val repo = SessionRepository(applicationContext)

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val sessionId = inputData.getString(KEY_SESSION_ID)
            ?: return@withContext Result.failure()
        val sourceUriStr = inputData.getString(KEY_SOURCE_URI)
            ?: return@withContext Result.failure()
        val model = inputData.getString(KEY_MODEL) ?: "v2"
        val sourceUri = Uri.parse(sourceUriStr)

        val session = repo.getById(sessionId) ?: return@withContext Result.failure()
        var engine: GigaAMEngine? = null
        val wakeLock = (applicationContext.getSystemService(Context.POWER_SERVICE) as PowerManager)
            .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "transcriber::transcription")
            .also { it.acquire(30 * 60 * 1000L) }
        try {
            setForeground(buildForegroundInfo(sessionId, "Подготовка…", 0, 0))
            repo.updateStatus(sessionId, TranscriptionStatus.TRANSCRIBING)

            // Движок и mel-экстрактор создаются внутри воркера — не зависят от Activity.
            val engine = GigaAMEngine(applicationContext).also { engine = it }
            val mel = MelSpectrogram(applicationContext).also { it.loadFilters("mel_filters.json") }
            if (!ModelStorage.isModelReady(applicationContext)) {
                repo.updateStatus(sessionId, TranscriptionStatus.ERROR, "Модель не скачана на устройстве")
                return@withContext Result.failure()
            }
            val loadResult = engine.loadModel(
                ModelStorage.modelFile(applicationContext, ModelStorage.ENCODER_MODEL),
                ModelStorage.modelFile(applicationContext, ModelStorage.DECODER_MODEL),
                ModelStorage.modelFile(applicationContext, ModelStorage.JOINT_MODEL)
            )
            if (loadResult !is GigaAMEngine.ModelLoadResult.Success) {
                engine.close()
                repo.updateStatus(
                    sessionId, TranscriptionStatus.ERROR,
                    "Не удалось загрузить модель: ${(loadResult as GigaAMEngine.ModelLoadResult.Failure).message}"
                )
                return@withContext Result.failure()
            }

            val info = AudioProcessor.inspectAudio(applicationContext, sourceUri)
            val chunks = ((info.durationUs + CHUNK_DURATION_US - 1) / CHUNK_DURATION_US).toInt()
            repo.updateProgress(sessionId, 0, chunks)

            // Pipeline: prefetch next chunk audio while transcribing current.
            var wasStopped = false
            val fullText = coroutineScope {
                val chunkTexts = ArrayList<String>(chunks)

                var nextAudio = async {
                    AudioProcessor.decodeAndResampleSegment(
                        applicationContext, sourceUri, 0L, minOf(CHUNK_DURATION_US, info.durationUs)
                    )
                }

                for (chunkIndex in 0 until chunks) {
                    if (isStopped) { wasStopped = true; break }

                    // Start prefetching next chunk — overlaps decode I/O with current transcribe.
                    if (chunkIndex + 1 < chunks) {
                        val nextStart = (chunkIndex + 1) * CHUNK_DURATION_US
                        val nextEnd = minOf(nextStart + CHUNK_DURATION_US, info.durationUs)
                        nextAudio = async {
                            AudioProcessor.decodeAndResampleSegment(applicationContext, sourceUri, nextStart, nextEnd)
                        }
                    }

                    setProgress(workDataOf(KEY_PROGRESS to chunkIndex + 1, KEY_TOTAL to chunks))
                    repo.updateProgress(sessionId, chunkIndex + 1, chunks)
                    setForeground(buildForegroundInfo(sessionId, "Фрагмент ${chunkIndex + 1}/$chunks", chunkIndex + 1, chunks))

                    val tDecode = System.currentTimeMillis()
                    val audio = nextAudio.await()
                    val tMel = System.currentTimeMillis()
                    val spec = mel.extractFeatures(audio)
                    val tInfer = System.currentTimeMillis()
                    val text = if (spec != null) engine.transcribe(spec.flatData, spec.seqLen).trim() else ""
                    val tDone = System.currentTimeMillis()
                    android.util.Log.i("TranscribeTiming", "chunk ${chunkIndex + 1}/$chunks: decode=${tMel - tDecode}ms mel=${tInfer - tMel}ms infer=${tDone - tInfer}ms total=${tDone - tDecode}ms")
                    chunkTexts.add(text)

                    val preview = chunkTexts.joinToString(" ").take(120).replace("\n", " ")
                    repo.updateTranscript(sessionId, preview, TranscriptionStatus.TRANSCRIBING)
                }

                chunkTexts.joinToString(" ")
            }.ifBlank { "В аудио не найдено речи" }

            if (wasStopped) {
                engine.close()
                repo.updateStatus(sessionId, TranscriptionStatus.INTERRUPTED, "Остановлено пользователем")
                return@withContext Result.success()
            }

            engine.close()

            repo.updateStatus(sessionId, TranscriptionStatus.SAVING)
            repo.finalizeTranscript(sessionId, fullText, TranscriptionStatus.COMPLETED)
            setForeground(buildForegroundInfo(sessionId, "Завершено", chunks, chunks))
            CompletionFeedback.play(applicationContext)
            Result.success()
        } catch (e: AudioProcessor.AudioProcessingException) {
            engine?.close()
            repo.updateStatus(sessionId, TranscriptionStatus.ERROR, "Аудио: ${e.message}")
            retryOrFailure(e)
        } catch (e: Exception) {
            engine?.close()
            repo.updateStatus(sessionId, TranscriptionStatus.ERROR, e.message ?: "Неизвестная ошибка")
            retryOrFailure(e)
        } finally {
            if (wakeLock.isHeld) wakeLock.release()
        }
    }

    private fun retryOrFailure(e: Exception): Result =
        if (runAttemptCount < MAX_ATTEMPTS) Result.retry() else Result.failure()

    private fun buildForegroundInfo(sessionId: String, label: String, current: Int, total: Int): ForegroundInfo {
        ensureChannel()
        val notification = buildNotification(sessionId, label, current, total)
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ForegroundInfo(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        } else {
            ForegroundInfo(NOTIFICATION_ID, notification)
        }
    }

    private fun buildNotification(sessionId: String, label: String, current: Int, total: Int): Notification {
        val tapIntent = Intent(applicationContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(MainActivity.EXTRA_SESSION_ID, sessionId)
        }
        val pendingIntent = PendingIntent.getActivity(
            applicationContext, sessionId.hashCode(), tapIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val builder = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_mic_notification)
            .setContentTitle("Qaztribber · транскрибация")
            .setContentText(label)
            .setOngoing(true)
            .setColor(0xFFFF5F4D.toInt())
            .setContentIntent(pendingIntent)
            .setOnlyAlertOnce(true)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
        if (total > 0) {
            builder.setProgress(total, current.coerceAtLeast(0), false)
        }
        return builder.build()
    }

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (manager.getNotificationChannel(CHANNEL_ID) == null) {
                manager.createNotificationChannel(
                    NotificationChannel(CHANNEL_ID, "Транскрибация", NotificationManager.IMPORTANCE_LOW).apply {
                        description = "Прогресс фоновой расшифровки аудио"
                        setShowBadge(false)
                    }
                )
            }
        }
    }

    companion object {
        const val KEY_SESSION_ID = "sessionId"
        const val KEY_SOURCE_URI = "sourceUri"
        const val KEY_MODEL = "model"
        const val KEY_PROGRESS = "progress"
        const val KEY_TOTAL = "total"
        const val KEY_USER_ID = "userId"

        const val CHANNEL_ID = "transcription"
        const val NOTIFICATION_ID = 4202
        const val MAX_ATTEMPTS = 3
        private val CHUNK_DURATION_US = SegmentationConfig.CHUNK_DURATION_US

        /** Ставит задачу транскрибации. Идемпотентна по sessionId. */
        fun enqueue(
            context: Context,
            sessionId: String,
            sourceUri: Uri,
            model: String,
            userId: String
        ) {
            val request = OneTimeWorkRequestBuilder<TranscriptionWorker>()
                .setInputData(
                    workDataOf(
                        KEY_SESSION_ID to sessionId,
                        KEY_SOURCE_URI to sourceUri.toString(),
                        KEY_MODEL to model,
                        KEY_USER_ID to userId
                    )
                )
                .build()
            WorkManager.getInstance(context).enqueueUniqueWork(
                "transcribe_$sessionId",
                androidx.work.ExistingWorkPolicy.REPLACE,
                request
            )
        }

        /** Отменяет фоновую задачу сессии. */
        fun cancel(context: Context, sessionId: String) {
            WorkManager.getInstance(context).cancelUniqueWork("transcribe_$sessionId")
        }
    }
}
