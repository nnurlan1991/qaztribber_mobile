package com.example.transcriber

/**
 * Параметры умной сегментации аудиопотока (задача 1).
 *
 * Записи короче [ON_AIR_THRESHOLD_MS] обрабатываются мгновенно (on-air):
 * PCM читается в память и инференсится сразу после остановки.
 *
 * Записи длиннее порога уходят в BATCH-режим: PCM-файл оборачивается в WAV
 * и ставится фоновая задача (TranscriptionWorker) на пост-обработку по чанкам.
 */
object SegmentationConfig {
    const val ON_AIR_THRESHOLD_MS = 5L * 60 * 1000          // 5 минут
    const val CHUNK_DURATION_US = 20_000_000L               // 20 секунд на чанк инференса
    val CHUNK_SAMPLES: Int = (MicrophoneRecorder.SAMPLE_RATE * (CHUNK_DURATION_US / 1_000_000L)).toInt()
}

/** Результат остановки записи. Оркестратор решает, какой режим применить. */
sealed class RecordingResult {
    /** Короткая запись (< порога) — данные в памяти, инференс on-air. */
    data class OnAir(val samples: FloatArray, val sessionId: String, val durationMs: Long) : RecordingResult()
    /** Длинная запись (≥ порога) — PCM/WAV-файл на диске, нужна пост-обработка. */
    data class Batch(val sessionId: String, val wavFile: java.io.File, val durationMs: Long) : RecordingResult()
}
