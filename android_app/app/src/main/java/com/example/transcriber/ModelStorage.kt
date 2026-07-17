package com.example.transcriber

import android.content.Context
import java.io.File

/**
 * Слой работы с файлами моделей на диске устройства.
 *
 * Модели хранятся в app-specific files storage (не требует runtime-разрешений,
 * переживает backup, удаляется вместе с приложением):
 *   <filesDir>/models/small_model.onnx
 *   <filesDir>/models/large_model.onnx
 *
 * Файлы мелких ассетов (vocab.json, mel_filters.json) остаются в APK assets.
 */
object ModelStorage {

    const val SMALL_MODEL = "small_model.onnx"
    const val LARGE_MODEL = "large_model.onnx"
    const val BASE_URL = "https://qaztribber.aidi-lab.kz/models/"

    fun modelsDir(context: Context): File =
        File(context.filesDir, "models").apply { mkdirs() }

    fun modelFile(context: Context, name: String): File =
        File(modelsDir(context), name)

    fun isModelDownloaded(context: Context, name: String): Boolean =
        modelFile(context, name).let { it.exists() && it.length() > MIN_MODEL_BYTES }

    fun modelSizeBytes(context: Context, name: String): Long =
        modelFile(context, name).takeIf { it.exists() }?.length() ?: 0L

    fun deleteModel(context: Context, name: String): Boolean =
        modelFile(context, name).delete()

    fun totalModelsSize(context: Context): Long =
        modelSizeBytes(context, SMALL_MODEL) + modelSizeBytes(context, LARGE_MODEL)

    /** Проверка, есть ли хотя бы одна скачанная модель. */
    fun hasAnyModel(context: Context): Boolean =
        isModelDownloaded(context, SMALL_MODEL) || isModelDownloaded(context, LARGE_MODEL)

    /** Временный .part-файл для докачки. */
    fun partFile(context: Context, name: String): File =
        File(modelsDir(context), "$name.part")

    private const val MIN_MODEL_BYTES = 1_000_000L // < 1 МБ — считаем битым
}
