package com.example.transcriber

import java.io.File
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Утилиты для работы с raw PCM 16-bit mono 16kHz и конвертации в WAV.
 *
 * Микрофон пишет именно PCM (ShortArray → little-endian байты). Для пост-обработки
 * удобнее WAV — MediaExtractor/MediaCodec понимают его без декодера. Поэтому
 * длинные (BATCH) записи оборачиваются в WAV-заголовок после остановки записи,
 * а короткие (ON_AIR) остаются в памяти как FloatArray.
 */
object WavWriter {

    private const val SAMPLE_RATE = 16_000
    private const val CHANNELS = 1
    private const val BITS_PER_SAMPLE = 16
    private const val HEADER_SIZE = 44

    /** Дописывает 44-байтный WAV-заголовок к уже существующему raw-PCM файлу. */
    fun wrapPcmAsWav(pcmFile: File, wavFile: File = File(pcmFile.parentFile, "audio.wav")): File {
        val dataLength = pcmFile.length()
        val totalSize = dataLength + HEADER_SIZE

        // WAV-формат требует little-endian. RandomAccessFile пишет big-endian,
        // поэтому используем ByteBuffer с явным указанием byte order.
        val header = ByteBuffer.allocate(HEADER_SIZE).order(ByteOrder.LITTLE_ENDIAN)
        // RIFF header
        header.put("RIFF".toByteArray())
        header.putInt((totalSize - 8).toInt())
        header.put("WAVE".toByteArray())
        // fmt chunk
        header.put("fmt ".toByteArray())
        header.putInt(16)                            // subchunk1 size
        header.putShort(1)                           // audio format = PCM
        header.putShort(CHANNELS.toShort())
        header.putInt(SAMPLE_RATE)
        header.putInt(SAMPLE_RATE * CHANNELS * BITS_PER_SAMPLE / 8) // byte rate
        header.putShort((CHANNELS * BITS_PER_SAMPLE / 8).toShort()) // block align
        header.putShort(BITS_PER_SAMPLE.toShort())
        // data chunk
        header.put("data".toByteArray())
        header.putInt(dataLength.toInt())

        val raf = RandomAccessFile(wavFile, "rw")
        try {
            raf.seek(0)
            raf.write(header.array())
            // Скопировать PCM-данные после заголовка
            raf.seek(HEADER_SIZE.toLong())
            pcmFile.inputStream().use { input ->
                val buffer = ByteArray(64 * 1024)
                while (true) {
                    val read = input.read(buffer)
                    if (read <= 0) break
                    raf.write(buffer, 0, read)
                }
            }
        } finally {
            raf.close()
        }
        return wavFile
    }

    /**
     * Считает количество сэмплов (frames) в PCM-файле.
     * Используется для разбиения длинной записи на чанки по 20 с.
     */
    fun pcmSampleCount(pcmFile: File): Long =
        if (pcmFile.exists()) pcmFile.length() / (BITS_PER_SAMPLE / 8) else 0L

    /** Длительность PCM/WAV в миллисекундах. */
    fun durationMs(file: File): Long {
        if (!file.exists()) return 0L
        val dataBytes = if (file.name.endsWith(".wav")) file.length() - HEADER_SIZE else file.length()
        val dataBytesSafe = dataBytes.coerceAtLeast(0)
        val samples = dataBytesSafe / (BITS_PER_SAMPLE / 8)
        return samples * 1000L / SAMPLE_RATE
    }
}
