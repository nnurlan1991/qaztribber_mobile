package com.example.transcriber

class CTCDecoder(private val vocab: List<String>) {
    private val blankId = vocab.size

    fun decode(logits: Array<FloatArray>): String {
        // logits shape: [Time, VocabSize + 1]
        val timeSteps = logits.size
        if (timeSteps == 0) return ""
        require(logits.all { it.size == vocab.size + 1 }) {
            "Размер словаря не соответствует выходу ONNX-модели"
        }

        val indices = IntArray(timeSteps)
        for (t in 0 until timeSteps) {
            val stepLogits = logits[t]
            var maxIdx = 0
            var maxVal = stepLogits[0]
            for (v in 1 until stepLogits.size) {
                if (stepLogits[v] > maxVal) {
                    maxVal = stepLogits[v]
                    maxIdx = v
                }
            }
            indices[t] = maxIdx
        }

        // Apply CTC greedy decoding
        val decodedIndices = mutableListOf<Int>()
        var prevIndex = -1
        for (idx in indices) {
            if (idx != blankId) {
                if (idx != prevIndex) {
                    decodedIndices.add(idx)
                }
            }
            prevIndex = idx
        }

        val sb = StringBuilder()
        for (idx in decodedIndices) {
            if (idx in vocab.indices) {
                sb.append(vocab[idx])
            }
        }
        return sb.toString().trim()
    }
}
