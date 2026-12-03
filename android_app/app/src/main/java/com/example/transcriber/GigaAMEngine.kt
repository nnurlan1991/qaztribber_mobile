package com.example.transcriber

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import ai.onnxruntime.providers.NNAPIFlags
import android.content.Context
import android.util.Log
import org.json.JSONArray
import org.json.JSONObject
import java.io.InputStreamReader
import java.nio.FloatBuffer
import java.util.EnumSet

/**
 * GigaAM-Multilingual-v2 (RNN-T): три ONNX-графа.
 *
 *  encoder:  audio_signal [1, 64, T] + length [1] + language_vector [1, 32]
 *            -> encoded_len [1], head_outputs [2, 1, T', 320] (проекции joint)
 *  decoder:  x [1,1] + hi/ci [L,1,P] -> dec [1,1,P], ho, co  (предикшн-LSTM)
 *  joint:    enc [1,1,320] + dec [1,1,P] -> joint [1,1,1, V+1] (log_softmax)
 *
 * Жадный RNN-T-декод — здесь (по кадрам, blank => следующий кадр, иначе эмит
 * токена и новый предикшн; не более 10 токенов на кадр). e2e-голова даёт текст
 * с пунктуацией и заглавными.
 */
class GigaAMEngine(context: Context) {
    private val appContext = context.applicationContext
    private val environment = OrtEnvironment.getEnvironment()
    private var encoderSession: OrtSession? = null
    private var decoderSession: OrtSession? = null
    private var jointSession: OrtSession? = null
    private var e2ePieces: List<String> = emptyList()
    private var blankId: Int = 0
    private var langVector: FloatArray = FloatArray(0)
    private var lstmLayers: Int = 0
    private var predHidden: Int = 0

    @Synchronized
    fun loadModel(encoderFile: java.io.File, decoderFile: java.io.File, jointFile: java.io.File): ModelLoadResult {
        return try {
            Log.i(TAG, "loadModel: encoder=${encoderFile.length()}B decoder=${decoderFile.length()}B joint=${jointFile.length()}B")
            require(encoderFile.exists() && encoderFile.length() > 0) { "Файл модели не найден или пустой" }
            require(decoderFile.exists() && decoderFile.length() > 0) { "Файл decoder-модели не найден или пустой" }
            require(jointFile.exists() && jointFile.length() > 0) { "Файл joint-модели не найден или пустой" }

            e2ePieces = loadPieces("tokens_e2e.json")
            blankId = e2ePieces.size
            val langVectors = JSONObject(
                appContext.assets.open("lang_vectors.json").use { stream ->
                    InputStreamReader(stream, Charsets.UTF_8).readText()
                }
            )
            val auto = langVectors.getJSONArray("auto")
            langVector = FloatArray(auto.length()) { i -> auto.getDouble(i).toFloat() }

            val cpuCores = Runtime.getRuntime().availableProcessors()
            val userChoice = InferenceConfig.getUserChoice(appContext)
            val provider = when (userChoice) {
                InferenceConfig.Provider.AUTO ->
                    InferenceConfig.getResolved(appContext) ?: InferenceConfig.resolveAuto(appContext)
                else -> userChoice
            }
            Log.i(TAG, "Inference provider: $provider (user choice: $userChoice)")

            val newEncoder = createSessionWithProvider(encoderFile, provider, cpuCores)
            val newDecoder = createSessionWithProvider(decoderFile, InferenceConfig.Provider.CPU_ONLY, cpuCores)
            val newJoint = createSessionWithProvider(jointFile, InferenceConfig.Provider.CPU_ONLY, cpuCores)

            // Размерности LSTM-состояний из метаданных графа decoder: hi [L, batch, P]
            val hiInfo = newDecoder.getInputInfo().entries.first { it.key == "hi" }.value
            val hiShape = (hiInfo.info as ai.onnxruntime.TensorInfo).shape
            require(hiShape.size == 3 && hiShape[0] > 0 && hiShape[2] > 0) { "Неизвестная форма LSTM-состояния" }
            lstmLayers = hiShape[0].toInt()
            predHidden = hiShape[2].toInt()

            encoderSession?.close()
            decoderSession?.close()
            jointSession?.close()
            encoderSession = newEncoder
            decoderSession = newDecoder
            jointSession = newJoint
            ModelLoadResult.Success(encoderFile.length())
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
        val encoder = encoderSession ?: return "Модель не загружена"
        val decoder = decoderSession ?: return "Модель не загружена"
        val joint = jointSession ?: return "Модель не загружена"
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
                    OnnxTensor.createTensor(
                        environment,
                        FloatBuffer.wrap(langVector),
                        longArrayOf(1, langVector.size.toLong())
                    ).use { langTensor ->
                        encoder.run(
                            mapOf(
                                "audio_signal" to featuresTensor,
                                "length" to lengthsTensor,
                                "language_vector" to langTensor
                            )
                        ).use { encResults ->
                            val encodedLen = (encResults[0].value as LongArray)[0].toInt()
                            // head_outputs: [heads=2, batch=1, frames, joint]; голова 0 = e2e
                            val headOutputs = encResults[1].value as Array<Array<Array<FloatArray>>>
                            val frames = headOutputs[0][0]
                            greedyDecode(decoder, joint, frames, encodedLen).also {
                                Log.i(TAG, "inference: seqLen=$seqLen frames=${frames.size} ${System.currentTimeMillis() - t0}ms")
                            }
                        }
                    }
                }
            }
        } catch (error: Exception) {
            "Ошибка инференса: ${error.message ?: "неизвестная ошибка"}"
        }
    }

    /** Жадный RNN-T: blank -> следующий кадр (предикшн кешируется); иначе эмит + новый предикшн. */
    private fun greedyDecode(
        decoder: OrtSession,
        joint: OrtSession,
        frames: Array<FloatArray>,
        encodedLen: Int
    ): String {
        // Свежий предикшн: embed(blank) == нулевой эмбеддинг, LSTM-состояния нулевые
        var state = runDecoder(decoder, blankId, null, null)
        val tokens = ArrayList<Int>(64)
        var t = 0
        var repeats = 0
        val limit = encodedLen.coerceAtMost(frames.size)

        while (t < limit) {
            val logits = runJoint(joint, frames[t], state.g)
            val token = argmax(logits)
            if (token == blankId) {
                t++
                repeats = 0
                continue
            }
            tokens.add(token)
            repeats++
            state = runDecoder(decoder, token, state.ho, state.co)
            if (repeats >= MAX_SYMBOLS_PER_FRAME) {
                t++
                repeats = 0
            }
        }
        return detokenize(tokens)
    }

    private class DecoderState(val g: FloatArray, val ho: FloatArray, val co: FloatArray)

    private fun runDecoder(decoder: OrtSession, token: Int, ho: FloatArray?, co: FloatArray?): DecoderState {
        val hi = ho ?: FloatArray(lstmLayers * predHidden)
        val ci = co ?: FloatArray(lstmLayers * predHidden)
        OnnxTensor.createTensor(environment, arrayOf(longArrayOf(token.toLong()))).use { xTensor ->
            OnnxTensor.createTensor(
                environment, FloatBuffer.wrap(hi),
                longArrayOf(lstmLayers.toLong(), 1, predHidden.toLong())
            ).use { hiTensor ->
                OnnxTensor.createTensor(
                    environment, FloatBuffer.wrap(ci),
                    longArrayOf(lstmLayers.toLong(), 1, predHidden.toLong())
                ).use { ciTensor ->
                    decoder.run(mapOf("x" to xTensor, "hi" to hiTensor, "ci" to ciTensor)).use { results ->
                        // dec [1,1,P], ho [L,1,P], co [L,1,P]
                        val g = flatten(results[0].value as Array<Array<FloatArray>>)
                        val ho2 = flatten(results[1].value as Array<Array<Array<FloatArray>>>)
                        val co2 = flatten(results[2].value as Array<Array<Array<FloatArray>>>)
                        return DecoderState(g, ho2, co2)
                    }
                }
            }
        }
    }

    private fun runJoint(joint: OrtSession, frame: FloatArray, g: FloatArray): FloatArray {
        OnnxTensor.createTensor(
            environment, FloatBuffer.wrap(frame),
            longArrayOf(1, 1, frame.size.toLong())
        ).use { encTensor ->
            OnnxTensor.createTensor(
                environment, FloatBuffer.wrap(g),
                longArrayOf(1, 1, g.size.toLong())
            ).use { decTensor ->
                joint.run(mapOf("enc" to encTensor, "dec" to decTensor)).use { results ->
                    // joint [1, 1, 1, V+1]
                    return (results[0].value as Array<Array<Array<FloatArray>>>)[0][0][0]
                }
            }
        }
    }

    private fun argmax(logits: FloatArray): Int {
        var best = 0
        var bestVal = logits[0]
        for (i in 1 until logits.size) {
            if (logits[i] > bestVal) {
                bestVal = logits[i]
                best = i
            }
        }
        return best
    }

    private fun detokenize(ids: List<Int>): String = RnntText.decode(e2ePieces, ids)

    private fun flatten(nested: Array<Array<FloatArray>>): FloatArray {
        val rows = nested[0]
        val width = rows[0].size
        val out = FloatArray(nested.size * width)
        var idx = 0
        for (batch in nested) {
            for (v in batch[0]) {
                out[idx++] = v
            }
        }
        return out
    }

    private fun flatten(nested: Array<Array<Array<FloatArray>>>): FloatArray {
        var count = 0
        for (layer in nested) for (batch in layer) count += batch[0].size
        val out = FloatArray(count)
        var idx = 0
        for (layer in nested) for (batch in layer) for (v in batch[0]) out[idx++] = v
        return out
    }

    @Synchronized
    fun close() {
        encoderSession?.close()
        decoderSession?.close()
        jointSession?.close()
        encoderSession = null
        decoderSession = null
        jointSession = null
        e2ePieces = emptyList()
    }

    private fun loadPieces(fileName: String): List<String> =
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
        const val MAX_SYMBOLS_PER_FRAME = 10
    }
}

/** SentencePiece-детокенизация RNN-T токенов: склейка pieces, ▁ → пробел, спец-токены <...> отбрасываются. */
internal object RnntText {
    fun decode(pieces: List<String>, ids: List<Int>): String {
        val sb = StringBuilder()
        for (id in ids) {
            if (id < 0 || id >= pieces.size) continue
            val piece = pieces[id]
            if (piece.length > 1 && piece.startsWith("<") && piece.endsWith(">")) continue
            sb.append(piece)
        }
        return sb.toString().replace('\u2581', ' ').trim()
    }
}
