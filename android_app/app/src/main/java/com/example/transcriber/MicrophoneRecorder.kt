package com.example.transcriber

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs

/**
 * Захват аудио с микрофона (16 кГц, моно, PCM 16-bit).
 *
 * В отличие от прежней версии, копившей весь PCM в ByteArrayOutputStream (риск OOM
 * на часовызаписях — до 345 МБ в heap), теперь стримит данные напрямую в файл
 * [outputFile] на диске. Память расходуется только на короткий read-буфер.
 *
 * Амплитуда для осциллограммы UI передаётся через [onAmplitudeChanged] по-прежнему.
 */
class MicrophoneRecorder(
    private val outputFile: File,
    private val onAmplitudeChanged: (Float) -> Unit,
    private val onLimitReached: () -> Unit
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var recorder: AudioRecord? = null
    private var recordingJob: Job? = null
    private var outputStream: BufferedOutputStream? = null

    @Volatile private var isRecording = false
    private var recordedSamples = 0L

    @SuppressLint("MissingPermission")
    fun startRecording() {
        check(!isRecording) { "Запись уже запущена" }
        val minBufferBytes = AudioRecord.getMinBufferSize(SAMPLE_RATE, CHANNEL_CONFIG, ENCODING)
        check(minBufferBytes > 0) { "Микрофон не поддерживает формат 16 kHz mono" }
        val bufferBytes = maxOf(minBufferBytes, MIN_BUFFER_BYTES)
        val newRecorder = AudioRecord(
            MediaRecorder.AudioSource.MIC,
            SAMPLE_RATE,
            CHANNEL_CONFIG,
            ENCODING,
            bufferBytes
        )
        check(newRecorder.state == AudioRecord.STATE_INITIALIZED) { "Не удалось инициализировать микрофон" }

        outputFile.parentFile?.mkdirs()
        if (outputFile.exists()) outputFile.delete()
        outputStream = BufferedOutputStream(FileOutputStream(outputFile), WRITE_BUFFER_BYTES)
        recordedSamples = 0L
        recorder = newRecorder
        newRecorder.startRecording()
        isRecording = true
        recordingJob = scope.launch {
            val buffer = ShortArray(bufferBytes / 2)
            while (isRecording) {
                val count = newRecorder.read(buffer, 0, buffer.size)
                if (count > 0) {
                    val remaining = (MAX_RECORDING_SAMPLES - recordedSamples).coerceAtLeast(0L)
                    val accepted = minOf(count.toLong(), remaining).toInt()
                    if (accepted > 0) {
                        append(buffer, accepted)
                        recordedSamples += accepted
                    }
                    if (recordedSamples >= MAX_RECORDING_SAMPLES) {
                        isRecording = false
                        try { newRecorder.stop() } catch (_: IllegalStateException) { }
                        onLimitReached()
                    }
                }
            }
        }
    }

    /** Завершает запись и закрывает файл. Возвращает итоговый PCM-файл. */
    fun stopRecording(): File {
        isRecording = false
        try { recorder?.stop() } catch (_: IllegalStateException) { }
        recordingJob?.cancel()
        recordingJob = null
        recorder?.release()
        recorder = null
        runCatching { outputStream?.flush() }
        runCatching { outputStream?.close() }
        outputStream = null
        return outputFile
    }

    /** Текущая длительность записи в миллисекундах (для UI-таймера и порога умного режима). */
    fun currentDurationMs(): Long = recordedSamples * 1000L / SAMPLE_RATE

    private fun append(buffer: ShortArray, count: Int) {
        val byteBuffer = ByteBuffer.allocate(count * 2).order(ByteOrder.LITTLE_ENDIAN)
        var peak = 0f
        repeat(count) { index ->
            val sample = buffer[index]
            byteBuffer.putShort(sample)
            peak = maxOf(peak, abs(sample.toInt()) / 32768f)
        }
        outputStream?.write(byteBuffer.array())
        onAmplitudeChanged(peak)
    }

    companion object {
        const val SAMPLE_RATE = 16_000
        private const val CHANNEL_CONFIG = AudioFormat.CHANNEL_IN_MONO
        private const val ENCODING = AudioFormat.ENCODING_PCM_16BIT
        private const val MIN_BUFFER_BYTES = 4_096
        private const val WRITE_BUFFER_BYTES = 64 * 1024
        const val MAX_RECORDING_SAMPLES = SAMPLE_RATE.toLong() * 3 * 60 * 60 // 3 часа
    }
}
