package com.example.transcriber

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import android.content.Context
import org.json.JSONArray
import java.io.File
import java.io.IOException
import java.io.InputStreamReader
import java.nio.FloatBuffer

/** Owns one ONNX session. All expensive calls must be made off the main thread. */
class GigaAMEngine(context: Context) {
    private val appContext = context.applicationContext
    private val environment = OrtEnvironment.getEnvironment()
    private var session: OrtSession? = null
    private var decoder: CTCDecoder? = null

    @Synchronized
    fun loadModel(modelFileName: String, vocabFileName: String): ModelLoadResult {
        return try {
            val vocabulary = loadVocabulary(vocabFileName)
            val modelFile = copyAssetToCache(modelFileName)
            val newSession = environment.createSession(modelFile.absolutePath, OrtSession.SessionOptions())

            val inputs = newSession.inputNames
            require("features" in inputs && "feature_lengths" in inputs) {
                "Неподдерживаемая ONNX-модель: ожидаются входы features и feature_lengths"
            }

            session?.close()
            session = newSession
            decoder = CTCDecoder(vocabulary)
            ModelLoadResult.Success(modelFile.length())
        } catch (error: Exception) {
            ModelLoadResult.Failure(error.message ?: "Не удалось открыть ONNX-модель")
        }
    }

    fun transcribe(flatFeatures: FloatArray, seqLen: Int): String {
        val currentSession = session ?: return "Модель не загружена"
        val currentDecoder = decoder ?: return "Декодер не инициализирован"
        if (flatFeatures.size != MEL_BANDS * seqLen || seqLen <= 0) {
            return "Некорректные параметры аудио"
        }

        return try {
            OnnxTensor.createTensor(
                environment,
                FloatBuffer.wrap(flatFeatures),
                longArrayOf(1, MEL_BANDS.toLong(), seqLen.toLong())
            ).use { featuresTensor ->
                OnnxTensor.createTensor(environment, longArrayOf(seqLen.toLong())).use { lengthsTensor ->
                    currentSession.run(
                        mapOf("features" to featuresTensor, "feature_lengths" to lengthsTensor)
                    ).use { results ->
                        require(results.size() > 0) { "Модель не вернула результат" }
                        @Suppress("UNCHECKED_CAST")
                        val logits = (results[0].value as Array<Array<FloatArray>>).firstOrNull()
                            ?: return "Пустой результат модели"
                        currentDecoder.decode(logits)
                    }
                }
            }
        } catch (error: Exception) {
            "Ошибка инференса: ${error.message ?: "неизвестная ошибка"}"
        }
    }

    @Synchronized
    fun close() {
        session?.close()
        session = null
        decoder = null
    }

    private fun loadVocabulary(fileName: String): List<String> =
        appContext.assets.open(fileName).use { stream ->
            InputStreamReader(stream, Charsets.UTF_8).use { reader ->
                val values = JSONArray(reader.readText())
                List(values.length()) { index -> values.getString(index) }
            }
        }

    /**
     * AssetManager exposes APK assets as streams. Copying once to app cache lets ONNX Runtime
     * open the file itself instead of allocating a second 200–600 MB byte array in the heap.
     */
    private fun copyAssetToCache(fileName: String): File {
        val directory = File(appContext.cacheDir, "onnx-models").apply { mkdirs() }
        val destination = File(directory, fileName)
        val assetLength = try {
            appContext.assets.openFd(fileName).use { it.length }
        } catch (_: IOException) {
            null
        }
        if (destination.exists() && destination.length() > 0 &&
            (assetLength == null || destination.length() == assetLength)
        ) return destination

        val temporary = File(directory, "$fileName.part")
        appContext.assets.open(fileName).use { input ->
            temporary.outputStream().buffered().use { output -> input.copyTo(output, COPY_BUFFER_SIZE) }
        }
        if (!temporary.renameTo(destination)) {
            throw IOException("Не удалось подготовить файл модели")
        }
        return destination
    }
    sealed interface ModelLoadResult {
        data class Success(val bytes: Long) : ModelLoadResult
        data class Failure(val message: String) : ModelLoadResult
    }

    private companion object {
        const val MEL_BANDS = 64
        const val COPY_BUFFER_SIZE = 1024 * 1024
    }
}
