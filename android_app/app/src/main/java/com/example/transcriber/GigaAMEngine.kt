package com.example.transcriber

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import android.content.Context
import org.json.JSONArray
import java.io.InputStreamReader
import java.nio.FloatBuffer

/** Owns one ONNX session. All expensive calls must be made off the main thread. */
class GigaAMEngine(context: Context) {
    private val appContext = context.applicationContext
    private val environment = OrtEnvironment.getEnvironment()
    private var session: OrtSession? = null
    private var decoder: CTCDecoder? = null

    @Synchronized
    fun loadModel(modelFile: java.io.File, vocabFileName: String): ModelLoadResult {
        return try {
            android.util.Log.i("GigaAMEngine", "loadModel: ${modelFile.absolutePath} (${modelFile.length()} bytes)")
            val vocabulary = loadVocabulary(vocabFileName)
            android.util.Log.i("GigaAMEngine", "Vocabulary loaded: ${vocabulary.size} tokens")
            require(modelFile.exists() && modelFile.length() > 0) {
                "Файл модели не найден или пустой"
            }
            android.util.Log.i("GigaAMEngine", "Creating OrtSession...")
            val newSession = environment.createSession(modelFile.absolutePath, OrtSession.SessionOptions())
            android.util.Log.i("GigaAMEngine", "OrtSession created successfully")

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

    sealed interface ModelLoadResult {
        data class Success(val bytes: Long) : ModelLoadResult
        data class Failure(val message: String) : ModelLoadResult
    }

    private companion object {
        const val MEL_BANDS = 64
    }
}
