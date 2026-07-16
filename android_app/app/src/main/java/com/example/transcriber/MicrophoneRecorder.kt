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
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs

class MicrophoneRecorder(
    private val onAmplitudeChanged: (Float) -> Unit,
    private val onLimitReached: () -> Unit
) {
    private val lock = Any()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val output = ByteArrayOutputStream()
    private var recorder: AudioRecord? = null
    private var recordingJob: Job? = null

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

        synchronized(lock) { output.reset() }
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

    fun stopRecording(): FloatArray {
        isRecording = false
        try { recorder?.stop() } catch (_: IllegalStateException) { }
        recordingJob?.cancel()
        recordingJob = null
        recorder?.release()
        recorder = null

        val bytes = synchronized(lock) { output.toByteArray() }
        val samples = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
        return FloatArray(samples.remaining()) { samples.get() / 32768f }
    }

    private fun append(buffer: ShortArray, count: Int) {
        val byteBuffer = ByteBuffer.allocate(count * 2).order(ByteOrder.LITTLE_ENDIAN)
        var peak = 0f
        repeat(count) { index ->
            val sample = buffer[index]
            byteBuffer.putShort(sample)
            peak = maxOf(peak, abs(sample.toInt()) / 32768f)
        }
        synchronized(lock) { output.write(byteBuffer.array()) }
        onAmplitudeChanged(peak)
    }

    companion object {
        private const val SAMPLE_RATE = 16_000
        private const val CHANNEL_CONFIG = AudioFormat.CHANNEL_IN_MONO
        private const val ENCODING = AudioFormat.ENCODING_PCM_16BIT
        private const val MIN_BUFFER_BYTES = 4_096
        private const val MAX_RECORDING_SAMPLES = SAMPLE_RATE.toLong() * 3 * 60 * 60
    }
}
