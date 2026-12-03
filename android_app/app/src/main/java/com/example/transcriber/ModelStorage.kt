package com.example.transcriber

import android.content.Context
import java.io.File

/**
 * Слой работы с файлами моделей на диске устройства.
 *
 * Модель GigaAM-Multilingual-v2 (RNN-T) состоит из трёх ONNX-графов,
 * хранятся в app-specific files storage:
 *   <filesDir>/models/v2_encoder.onnx   — энкодер (mel-фичи -> проекции голов)
 *   <filesDir>/models/v2_decoder.onnx   — предикшн-LSTM RNN-T
 *   <filesDir>/models/v2_joint.onnx     — joint-сеть RNN-T
 *
 * Мелкие ассеты (tokens_e2e.json, lang_vectors.json, mel_filters.json) в APK assets.
 */
object ModelStorage {

    const val ENCODER_MODEL = "v2_encoder.onnx"
    const val DECODER_MODEL = "v2_decoder.onnx"
    const val JOINT_MODEL = "v2_joint.onnx"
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
        modelSizeBytes(context, ENCODER_MODEL) + modelSizeBytes(context, DECODER_MODEL) + modelSizeBytes(context, JOINT_MODEL)

    /** Все три графа скачаны — модель готова к загрузке. */
    fun isModelReady(context: Context): Boolean =
        isModelDownloaded(context, ENCODER_MODEL) && isModelDownloaded(context, DECODER_MODEL) && isModelDownloaded(context, JOINT_MODEL)

    /** Временный .part-файл для докачки. */
    fun partFile(context: Context, name: String): File =
        File(modelsDir(context), "$name.part")

    /** Удаление моделей прошлой версии (small/large GigaAM-Multilingual v1) и их .part-файлов. */
    fun cleanupLegacyModels(context: Context) {
        for (name in listOf("small_model.onnx", "large_model.onnx")) {
            modelFile(context, name).delete()
            partFile(context, name).delete()
        }
    }

    private const val MIN_MODEL_BYTES = 1_000_000L // < 1 МБ — считаем битым
}
