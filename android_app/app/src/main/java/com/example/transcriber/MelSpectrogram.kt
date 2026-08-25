package com.example.transcriber

import android.content.Context
import org.json.JSONArray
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

    fun loadFilters(fileName: String = "mel_filters.json"): Boolean = try {
        context.assets.open(fileName).use { inputStream ->
            InputStreamReader(inputStream, Charsets.UTF_8).use { reader ->
                val source = JSONArray(reader.readText())
                require(source.length() == nFreqs) { "Некорректный mel-фильтр" }
                melFilters = Array(nFreqs) { frequency ->
                    val row = source.getJSONArray(frequency)
                    require(row.length() == nMels) { "Некорректный mel-фильтр" }
                    FloatArray(nMels) { mel -> row.getDouble(mel).toFloat() }
                }
            }
        }
        // Initialize native FFT path if .so loaded
        val filters = melFilters
        if (nativeLoaded && filters != null) {
            val flat = FloatArray(nFreqs * nMels)
            for (f in 0 until nFreqs) {
                for (m in 0 until nMels) {
                    flat[f * nMels + m] = filters[f][m]
                }
            }
            nativeInit(flat, nFreqs, nMels)
        }
        true
    } catch (_: Exception) {
        melFilters = null
        false
    }

    fun extractFeatures(audioData: FloatArray): FlatSpectrogram? {
        // Use native FFT+NEON path if available, fall back to Kotlin DFT
        if (nativeLoaded) {
            val result = nativeExtractFeatures(audioData)
            if (result != null) {
                val seqLen = result.size / nMels
                return FlatSpectrogram(result, seqLen)
            }
        }
        return extractFeaturesKotlin(audioData)
    }

    fun extractFeaturesKotlin(audioData: FloatArray): FlatSpectrogram? {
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

            // Compute DFT directly from the windowed samples; avoids one allocation per frame.
            for (k in 0 until nFreqs) {
                var real = 0f
                var imag = 0f
                val cosRow = dftCos[k]
                val sinRow = dftSin[k]
                for (n in 0 until winLength) {
                    val wVal = audioData[offset + n] * hannWindow[n]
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

    companion object {
        private val nativeLoaded: Boolean = try {
            System.loadLibrary("mel_native")
            true
        } catch (_: UnsatisfiedLinkError) {
            false
        }

        @JvmStatic private external fun nativeInit(melFiltersFlat: FloatArray, nFreqs: Int, nMels: Int): Boolean
        @JvmStatic private external fun nativeExtractFeatures(audioData: FloatArray): FloatArray?
        @JvmStatic private external fun nativeRelease()
    }
}
