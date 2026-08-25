package com.example.transcriber

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import ai.onnxruntime.providers.NNAPIFlags
import android.content.Context
import android.util.Log
import org.json.JSONArray
import java.io.InputStreamReader
import java.nio.FloatBuffer
import java.util.EnumSet

/** Owns one ONNX session. All expensive calls must be made off the main thread. */
class GigaAMEngine(context: Context) {
    private val appContext = context.applicationContext
    private val environment = OrtEnvironment.getEnvironment()
    private var session: OrtSession? = null
    private var decoder: CTCDecoder? = null

    @Synchronized
    fun loadModel(modelFile: java.io.File, vocabFileName: String): ModelLoadResult {
        return try {
            Log.i(TAG, "loadModel: ${modelFile.absolutePath} (${modelFile.length()} bytes)")
            val vocabulary = loadVocabulary(vocabFileName)
            Log.i(TAG, "Vocabulary loaded: ${vocabulary.size} tokens")
            require(modelFile.exists() && modelFile.length() > 0) {
                "Файл модели не найден или пустой"
            }

            val cpuCores = Runtime.getRuntime().availableProcessors()
            Log.i(TAG, "Device CPU cores: $cpuCores")

            val userChoice = InferenceConfig.getUserChoice(appContext)
            val provider = when (userChoice) {
                InferenceConfig.Provider.AUTO ->
                    InferenceConfig.getResolved(appContext) ?: InferenceConfig.resolveAuto(appContext)
                else -> userChoice
            }
            Log.i(TAG, "Inference provider: $provider (user choice: $userChoice)")

            val newSession = createSessionWithProvider(modelFile, provider, cpuCores)
            Log.i(TAG, "OrtSession created. Inputs: ${newSession.inputNames}")

            val inputs = newSession.inputNames
            require("features" in inputs && "feature_lengths" in inputs) {
                "Неподдерживаемая ONNX-модель: ожидаются входы features и feature_lengths"
            }

            session?.close()
            session = newSession
            decoder = CTCDecoder(vocabulary)
            ModelLoadResult.Success(modelFile.length())
        } catch (error: Exception) {
            Log.e(TAG, "loadModel failed: ${error.message}")
            ModelLoadResult.Failure(error.message ?: "Не удалось открыть ONNX-модель")
        }
    }

    private fun createSessionWithProvider(
        modelFile: java.io.File,
        provider: InferenceConfig.Provider,
        cpuCores: Int
    ): OrtSession {
        val opts = buildBaseOptions(cpuCores)

        when (provider) {
            InferenceConfig.Provider.XNNPACK -> {
                opts.addXnnpack(mapOf("intra_op_num_threads" to cpuCores.toString()))
                Log.i(TAG, "XNNPACK EP enabled (threads=$cpuCores)")
            }
            InferenceConfig.Provider.NNAPI -> {
                // CPU_DISABLED: NPU must handle all ops — no silent fallback to nnapi-reference.
                // Если NPU не справляется — session creation упадёт → fallback на XNNPACK.
                opts.addNnapi(EnumSet.of(NNAPIFlags.CPU_DISABLED, NNAPIFlags.USE_FP16))
                Log.i(TAG, "NNAPI EP enabled (CPU_DISABLED + FP16, NPU-only)")
            }
            InferenceConfig.Provider.CPU_ONLY -> {
                Log.i(TAG, "CPU-only EP (default ORT)")
            }
            InferenceConfig.Provider.AUTO -> {
                opts.addXnnpack(mapOf("intra_op_num_threads" to cpuCores.toString()))
            }
        }

        return try {
            environment.createSession(modelFile.absolutePath, opts)
        } catch (e: Exception) {
            if (provider == InferenceConfig.Provider.NNAPI) {
                Log.w(TAG, "NNAPI failed (${e.message}), falling back to XNNPACK")
                InferenceConfig.cacheResolved(appContext, InferenceConfig.Provider.XNNPACK)
                val fbOpts = buildBaseOptions(cpuCores).apply {
                    addXnnpack(mapOf("intra_op_num_threads" to cpuCores.toString()))
                }
                environment.createSession(modelFile.absolutePath, fbOpts)
            } else {
                throw e
            }
        }
    }

    private fun buildBaseOptions(cpuCores: Int) = OrtSession.SessionOptions().apply {
        setOptimizationLevel(OrtSession.SessionOptions.OptLevel.ALL_OPT)
        setIntraOpNumThreads(cpuCores)
        setInterOpNumThreads(2)
        setMemoryPatternOptimization(true)
    }

    fun transcribe(flatFeatures: FloatArray, seqLen: Int): String {
        val currentSession = session ?: return "Модель не загружена"
        val currentDecoder = decoder ?: return "Декодер не инициализирован"
        if (flatFeatures.size != MEL_BANDS * seqLen || seqLen <= 0) {
            return "Некорректные параметры аудио"
        }

        return try {
            val t0 = System.currentTimeMillis()
            OnnxTensor.createTensor(
                environment,
                FloatBuffer.wrap(flatFeatures),
                longArrayOf(1, MEL_BANDS.toLong(), seqLen.toLong())
            ).use { featuresTensor ->
                OnnxTensor.createTensor(environment, longArrayOf(seqLen.toLong())).use { lengthsTensor ->
                    currentSession.run(
                        mapOf("features" to featuresTensor, "feature_lengths" to lengthsTensor)
                    ).use { results ->
                        val t1 = System.currentTimeMillis()
                        android.util.Log.i("GigaAMEngine", "inference: seqLen=$seqLen, ${t1 - t0}ms")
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
        const val TAG = "GigaAMEngine"
        const val MEL_BANDS = 64
    }
}
