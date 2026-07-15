package com.example.transcriber

import android.content.Context
import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import org.json.JSONArray
import java.io.BufferedReader
import java.io.InputStreamReader
import java.nio.FloatBuffer

class GigaAMEngine(private val context: Context) {
    private val env: OrtEnvironment = OrtEnvironment.getEnvironment()
    private var session: OrtSession? = null
    private var vocab: List<String> = emptyList()
    private var decoder: CTCDecoder? = null

    fun loadModel(modelFileName: String, vocabFileName: String) {
        // Load Vocabulary
        val vocabList = mutableListOf<String>()
        try {
            context.assets.open(vocabFileName).use { inputStream ->
                BufferedReader(InputStreamReader(inputStream, "UTF-8")).use { reader ->
                    val content = reader.readText()
                    val jsonArray = JSONArray(content)
                    for (i in 0 until jsonArray.length()) {
                        vocabList.add(jsonArray.getString(i))
                    }
                }
            }
            vocab = vocabList
            decoder = CTCDecoder(vocab)
        } catch (e: Exception) {
            e.printStackTrace()
        }

        // Load ONNX Session
        try {
            session?.close()
            val modelBytes = context.assets.open(modelFileName).use { it.readBytes() }
            session = env.createSession(modelBytes, OrtSession.SessionOptions())
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun transcribe(flatFeatures: FloatArray, seqLen: Int): String {
        val currentSession = session ?: return "Модель не загружена"
        val currentDecoder = decoder ?: return "Декодер не инициализирован"

        if (flatFeatures.isEmpty() || seqLen <= 0) return ""

        try {
            // Create inputs for standard feature-to-logits model:
            // features: [1, 64, seq_len]
            val featuresBuffer = FloatBuffer.wrap(flatFeatures)
            val featuresShape = longArrayOf(1, 64, seqLen.toLong())
            val featuresTensor = OnnxTensor.createTensor(env, featuresBuffer, featuresShape)

            // feature_lengths: [1] (Type Int64/Long)
            val lengthsTensor = OnnxTensor.createTensor(env, longArrayOf(seqLen.toLong()))

            val inputs = mapOf(
                "features" to featuresTensor,
                "feature_lengths" to lengthsTensor
            )

            currentSession.run(inputs).use { results ->
                if (results.size() > 0) {
                    val logProbsTensor = results[0]
                    // log_probs shape is [1, seq_len, vocab_size + 1]
                    // Returns 3D float array: Array<Array<FloatArray>>
                    @Suppress("UNCHECKED_CAST")
                    val logits3D = logProbsTensor.value as Array<Array<FloatArray>>
                    val logits2D = logits3D[0] // Get shape [seq_len, vocab_size + 1]
                    
                    return currentDecoder.decode(logits2D)
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
            return "Ошибка инференса: ${e.message}"
        }
        return ""
    }

    fun close() {
        session?.close()
        session = null
        env.close()
    }
}
