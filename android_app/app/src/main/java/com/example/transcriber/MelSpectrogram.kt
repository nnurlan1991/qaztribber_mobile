package com.example.transcriber

import android.content.Context
import org.json.JSONArray
import java.io.BufferedReader
import java.io.InputStreamReader

class MelSpectrogram(private val context: Context) {
    private val nFft = 320
    private val winLength = 320
    private val hopLength = 160
    private val nMels = 64
    private val nFreqs = nFft / 2 + 1 // 161

    private val hannWindow = FloatArray(winLength)
    private val dftCos = Array(nFreqs) { FloatArray(winLength) }
    private val dftSin = Array(nFreqs) { FloatArray(winLength) }
    
    // melFilters[f][m] where f in 0..160, m in 0..63
    private var melFilters: Array<FloatArray>? = null

    init {
        // 1. Initialize periodic Hann Window
        for (i in 0 until winLength) {
            hannWindow[i] = 0.5f * (1.0f - Math.cos(2.0 * Math.PI * i / winLength).toFloat())
        }

        // 2. Precalculate DFT Cosine and Sine tables
        for (k in 0 until nFreqs) {
            for (n in 0 until winLength) {
                dftCos[k][n] = Math.cos(2.0 * Math.PI * k * n / nFft.toDouble()).toFloat()
                dftSin[k][n] = Math.sin(2.0 * Math.PI * k * n / nFft.toDouble()).toFloat()
            }
        }
    }

    fun loadFilters(vocabFileName: String = "mel_filters.json") {
        try {
            context.assets.open(vocabFileName).use { inputStream ->
                BufferedReader(InputStreamReader(inputStream, "UTF-8")).use { reader ->
                    val content = reader.readText()
                    val jsonArray = JSONArray(content)
                    val filters = Array(nFreqs) { FloatArray(nMels) }
                    for (f in 0 until nFreqs) {
                        val rowArray = jsonArray.getJSONArray(f)
                        for (m in 0 until nMels) {
                            filters[f][m] = rowArray.getDouble(m).toFloat()
                        }
                    }
                    melFilters = filters
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun extractFeatures(audioData: FloatArray): FlatSpectrogram? {
        val filters = melFilters ?: return null
        
        // Number of samples
        val numSamples = audioData.size
        if (numSamples < winLength) return null

        // Number of frames (center = false)
        val seqLen = (numSamples - winLength) / hopLength + 1
        if (seqLen <= 0) return null

        val flatData = FloatArray(nMels * seqLen)
        val framePower = FloatArray(nFreqs)

        for (t in 0 until seqLen) {
            val offset = t * hopLength

            // 1. Apply Hann Window
            val windowed = FloatArray(winLength)
            for (n in 0 until winLength) {
                windowed[n] = audioData[offset + n] * hannWindow[n]
            }

            // 2. Compute DFT (Power Spectrogram)
            for (k in 0 until nFreqs) {
                var real = 0f
                var imag = 0f
                val cosRow = dftCos[k]
                val sinRow = dftSin[k]
                for (n in 0 until winLength) {
                    val wVal = windowed[n]
                    real += wVal * cosRow[n]
                    imag -= wVal * sinRow[n]
                }
                framePower[k] = real * real + imag * imag
            }

            // 3. Apply Mel Filters + Clamp + Log Scale
            // Output shape is [nMels, seqLen].
            // Flat index for row-major [nMels, seqLen] is: mel * seqLen + time
            for (m in 0 until nMels) {
                var melVal = 0f
                for (f in 0 until nFreqs) {
                    melVal += framePower[f] * filters[f][m]
                }
                
                // SpecScaler: ln(clamp(val, 1e-9, 1e9))
                if (melVal < 1e-9f) melVal = 1e-9f
                else if (melVal > 1e9f) melVal = 1e9f
                
                val logVal = Math.log(melVal.toDouble()).toFloat()
                flatData[m * seqLen + t] = logVal
            }
        }

        return FlatSpectrogram(flatData, seqLen)
    }

    data class FlatSpectrogram(
        val flatData: FloatArray,
        val seqLen: Int
    )
}
