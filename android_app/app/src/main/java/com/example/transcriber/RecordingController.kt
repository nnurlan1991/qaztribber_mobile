package com.example.transcriber

import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Singleton-мост между UI, foreground-сервисом и логикой записи.
 *
 * В отличие от прежней версии, теперь:
 *  — стримит PCM сразу в файл (через [MicrophoneRecorder]), без OOM на длинных записях;
 *  — создаёт сессию в локальном Audit Log (Room) при старте;
 *  — при остановке применяет умный режим (см. [SegmentationConfig]):
 *      • < 5 мин → on-air: PCM читается в память, инференс сразу;
 *      • ≥ 5 мин → batch: PCM→WAV, ставится фоновая задача ([TranscriptionWorker]).
 */
object RecordingController {

    private const val TAG = "RecordingController"

    @Volatile
    var isRecording: Boolean = false
        private set

    @Volatile
    var activeSessionId: String? = null
        private set

    private var recorder: MicrophoneRecorder? = null
    private var amplitudeCallback: ((Float) -> Unit)? = null
    private var limitCallback: (() -> Unit)? = null

    /**
     * Запускает запись. [sessionId] должен быть заранее создан в БД через SessionRepository.
     */
    fun start(
        context: Context,
        sessionId: String,
        onAmplitudeChanged: (Float) -> Unit,
        onLimitReached: () -> Unit
    ) {
        check(!isRecording) { "Запись уже запущена" }
        amplitudeCallback = onAmplitudeChanged
        limitCallback = onLimitReached
        activeSessionId = sessionId

        val pcmFile = FileStorage.audioPcmFile(context, sessionId)
        val newRecorder = MicrophoneRecorder(
            outputFile = pcmFile,
            onAmplitudeChanged = { amplitude -> amplitudeCallback?.invoke(amplitude) },
            onLimitReached = {
                isRecording = false
                stopService(context)
                limitCallback?.invoke()
            }
        )
        recorder = newRecorder
        newRecorder.startRecording()
        isRecording = true

        val intent = Intent(context, RecordingService::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.startForegroundService(intent)
        } else {
            context.startService(intent)
        }
    }

    /**
     * Останавливает запись и возвращает результат согласно умному режиму.
     * НЕ выполняет инференс — это ответственность вызывающего (on-air) или воркера (batch).
     */
    fun stop(context: Context): RecordingResult? {
        if (!isRecording && recorder == null) return null
        isRecording = false
        val sessionId = activeSessionId
        val pcmFile = recorder?.stopRecording()
        recorder = null
        amplitudeCallback = null
        limitCallback = null
        stopService(context)
        activeSessionId = null

        if (sessionId == null || pcmFile == null || !pcmFile.exists()) {
            Log.w(TAG, "stop: нет данных (sessionId=$sessionId, pcmFile=$pcmFile)")
            return null
        }

        val durationMs = WavWriter.durationMs(pcmFile)
        return if (durationMs < SegmentationConfig.ON_AIR_THRESHOLD_MS) {
            // ON_AIR: читаем весь PCM в память (≤ ~9.6 МБ для 5 мин) и возвращаем для синхронного инференса.
            val samples = readPcmToFloats(pcmFile)
            // Сохраняем WAV для возможности прослушивания из истории.
            val wavFile = FileStorage.audioWavFile(context, sessionId)
            WavWriter.wrapPcmAsWav(pcmFile, wavFile)
            runCatching { pcmFile.delete() }
            RecordingResult.OnAir(samples, sessionId, durationMs)
        } else {
            // BATCH: оборачиваем в WAV, оставляем на диске для пост-обработки воркером.
            val wavFile = FileStorage.audioWavFile(context, sessionId)
            WavWriter.wrapPcmAsWav(pcmFile, wavFile)
            runCatching { pcmFile.delete() }
            RecordingResult.Batch(sessionId, wavFile, durationMs)
        }
    }

    /** Принудительно прерывает запись (например, при ошибке). */
    fun abort(context: Context) {
        isRecording = false
        runCatching { recorder?.stopRecording() }
        recorder = null
        amplitudeCallback = null
        limitCallback = null
        activeSessionId = null
        stopService(context)
    }

    private fun stopService(context: Context) {
        try {
            context.stopService(Intent(context, RecordingService::class.java))
        } catch (_: Exception) { }
    }

    private fun readPcmToFloats(pcmFile: File): FloatArray {
        val bytes = pcmFile.readBytes()
        val samples = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
        return FloatArray(samples.remaining()) { samples.get() / 32768f }
    }
}
