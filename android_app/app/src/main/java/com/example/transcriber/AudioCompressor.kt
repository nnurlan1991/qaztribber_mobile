package com.example.transcriber

import android.content.Context
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import android.util.Log
import java.io.File
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Конвертация WAV → AAC/M4A через MediaCodec (нативный Android API).
 *
 * WAV (16 kHz, 16-bit, mono) = ~32 КБ/с = 1.92 МБ/мин
 * AAC (32 kbps)               = ~4  КБ/с = 0.24 МБ/мин  → в 8 раз меньше
 *
 * После конвертации WAV удаляется, остаётся компактный .m4a.
 * Плеер (MediaPlayer) поддерживает AAC нативно.
 */
object AudioCompressor {

    private const val TAG = "AudioCompressor"
    private const val AAC_BITRATE = 32_000 // 32 kbps — достаточно для речи
    private const val TIMEOUT_US = 10_000L

    /**
     * Конвертирует WAV в AAC/M4A. Возвращает путь к .m4a или null при ошибке.
     * WAV удаляется после успешной конвертации.
     */
    fun compressWavToAac(context: Context, sessionId: String): File? {
        val wavFile = FileStorage.audioWavFile(context, sessionId)
        if (!wavFile.exists()) return null

        val m4aFile = File(wavFile.parentFile, "audio.m4a")
        if (m4aFile.exists()) {
            // Уже сконвертировано — удаляем WAV если ещё есть
            wavFile.delete()
            return m4aFile
        }

        return try {
            val wavInfo = readWavHeader(wavFile)
            val encoder = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC)
            val format = MediaFormat.createAudioFormat(
                MediaFormat.MIMETYPE_AUDIO_AAC,
                wavInfo.sampleRate,
                wavInfo.channels
            ).apply {
                setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
                setInteger(MediaFormat.KEY_BIT_RATE, AAC_BITRATE)
                setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 8192)
            }
            encoder.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            encoder.start()

            val muxer = MediaMuxer(m4aFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            var muxerTrackIndex = -1
            var muxerStarted = false

            val inputBuffers = encoder.inputBuffers
            val outputBuffers = encoder.outputBuffers
            val bufferInfo = MediaCodec.BufferInfo()

            val pcmData = readPcmFromWav(wavFile, wavInfo)
            val chunkSize = 8192
            var inputIndex = 0

            while (true) {
                // Подача PCM на вход энкодера
                if (inputIndex < pcmData.size) {
                    val inputBufferIndex = encoder.dequeueInputBuffer(TIMEOUT_US)
                    if (inputBufferIndex >= 0) {
                        val inputBuffer = inputBuffers[inputBufferIndex]
                        inputBuffer.clear()
                        val len = minOf(chunkSize, pcmData.size - inputIndex)
                        inputBuffer.put(pcmData, inputIndex, len)
                        val pts = (inputIndex.toLong() * 1_000_000L) / (wavInfo.sampleRate * wavInfo.channels * 2)
                        encoder.queueInputBuffer(inputBufferIndex, 0, len, pts, 0)
                        inputIndex += len
                    }
                } else {
                    // EOS
                    val inputBufferIndex = encoder.dequeueInputBuffer(TIMEOUT_US)
                    if (inputBufferIndex >= 0) {
                        encoder.queueInputBuffer(inputBufferIndex, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                    }
                }

                // Чтение закодированного AAC
                val outputBufferIndex = encoder.dequeueOutputBuffer(bufferInfo, TIMEOUT_US)
                when {
                    outputBufferIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        val newFormat = encoder.outputFormat
                        muxerTrackIndex = muxer.addTrack(newFormat)
                        muxer.start()
                        muxerStarted = true
                    }
                    outputBufferIndex >= 0 -> {
                        val outputBuffer = outputBuffers[outputBufferIndex]
                        if (bufferInfo.size > 0 && muxerStarted) {
                            outputBuffer.position(bufferInfo.offset)
                            outputBuffer.limit(bufferInfo.offset + bufferInfo.size)
                            muxer.writeSampleData(muxerTrackIndex, outputBuffer, bufferInfo)
                        }
                        encoder.releaseOutputBuffer(outputBufferIndex, false)
                        if (bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) break
                    }
                }
            }

            encoder.stop()
            encoder.release()
            if (muxerStarted) {
                muxer.stop()
                muxer.release()
            }

            // Удаляем WAV после успешной конвертации
            wavFile.delete()
            Log.i(TAG, "Compressed: ${wavFile.name} → ${m4aFile.name} (${m4aFile.length()} bytes)")
            m4aFile
        } catch (e: Exception) {
            Log.e(TAG, "Compression failed for $sessionId", e)
            // Оставляем WAV если конвертация не удалась
            m4aFile.takeIf { it.exists() }?.delete()
            null
        }
    }

    /** Читает заголовок WAV. */
    private data class WavInfo(val sampleRate: Int, val channels: Int, val dataOffset: Int, val dataSize: Int)

    private fun readWavHeader(file: File): WavInfo {
        val raf = RandomAccessFile(file, "r")
        try {
            val header = ByteArray(44)
            raf.readFully(header)
            val sampleRate = ByteBuffer.wrap(header, 24, 4).order(ByteOrder.LITTLE_ENDIAN).int
            val channels = ByteBuffer.wrap(header, 22, 2).order(ByteOrder.LITTLE_ENDIAN).short.toInt()
            // Поиск chunk "data"
            var offset = 12
            while (offset < header.size - 8) {
                val chunkId = String(header, offset, 4)
                val chunkSize = ByteBuffer.wrap(header, offset + 4, 4).order(ByteOrder.LITTLE_ENDIAN).int
                if (chunkId == "data") {
                    return WavInfo(sampleRate, channels, offset + 8, chunkSize)
                }
                offset += 8 + chunkSize
            }
            // Fallback
            return WavInfo(sampleRate, channels, 44, (file.length() - 44).toInt())
        } finally {
            raf.close()
        }
    }

    /** Читает PCM-данные из WAV. */
    private fun readPcmFromWav(file: File, info: WavInfo): ByteArray {
        val raf = RandomAccessFile(file, "r")
        try {
            raf.seek(info.dataOffset.toLong())
            val size = if (info.dataSize > 0) info.dataSize else (file.length() - info.dataOffset).toInt()
            val data = ByteArray(size)
            raf.readFully(data)
            return data
        } finally {
            raf.close()
        }
    }

    /** Возвращает аудиофайл для воспроизведения: .m4a если есть, иначе .wav. */
    fun playableAudioFile(context: Context, sessionId: String): File? {
        val m4a = File(FileStorage.sessionDir(context, sessionId), "audio.m4a")
        if (m4a.exists()) return m4a
        val wav = FileStorage.audioWavFile(context, sessionId)
        if (wav.exists()) return wav
        val pcm = FileStorage.audioPcmFile(context, sessionId)
        if (pcm.exists()) return pcm
        return null
    }

    /**
     * Конвертирует все WAV-файлы всех сессий в AAC.
     * Вызывать в фоне (WorkManager или coroutine на Dispatchers.IO).
     * Возвращает количество сконвертированных файлов.
     */
    fun compressAllWav(context: Context): Int {
        val sessionsDir = FileStorage.sessionsDir(context)
        if (!sessionsDir.exists()) return 0
        var count = 0
        sessionsDir.listFiles()?.forEach { sessionDir ->
            if (sessionDir.isDirectory) {
                val sessionId = sessionDir.name
                val wav = FileStorage.audioWavFile(context, sessionId)
                val m4a = File(sessionDir, "audio.m4a")
                if (wav.exists() && !m4a.exists()) {
                    compressWavToAac(context, sessionId)?.let { count++ }
                }
            }
        }
        return count
    }
}
