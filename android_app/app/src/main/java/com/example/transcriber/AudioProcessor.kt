package com.example.transcriber

import android.content.Context
import android.media.AudioFormat
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import java.nio.ByteBuffer
import java.nio.ByteOrder

object AudioProcessor {
    private const val TARGET_SAMPLE_RATE = 16_000
    private const val TIMEOUT_US = 10_000L
    private const val MAX_DURATION_US = 3 * 60 * 60 * 1_000_000L

    data class AudioInfo(val durationUs: Long)

    /**
     * Reads only container metadata. It is deliberately called before any decoding so files
     * beyond the product limit are refused without allocating audio buffers.
     */
    fun inspectAudio(context: Context, uri: Uri): AudioInfo {
        val extractor = MediaExtractor()
        try {
            extractor.setDataSource(context, uri, null)
            val trackIndex = (0 until extractor.trackCount).firstOrNull { index ->
                extractor.getTrackFormat(index).getString(MediaFormat.KEY_MIME)?.startsWith("audio/") == true
            } ?: throw AudioProcessingException("В выбранном файле нет аудиодорожки")
            val inputFormat = extractor.getTrackFormat(trackIndex)
            val durationUs = inputFormat.getLongOrDefault(MediaFormat.KEY_DURATION, 0L)
            require(durationUs > 0) { "Не удалось определить длительность файла" }
            require(durationUs <= MAX_DURATION_US) { "Файл длиннее 3 часов" }
            return AudioInfo(durationUs)
        } catch (error: AudioProcessingException) {
            throw error
        } catch (error: Exception) {
            throw AudioProcessingException(error.message ?: "Не удалось прочитать файл", error)
        } finally {
            extractor.release()
        }
    }

    /** Decodes one bounded time range; callers use it in short pieces to avoid OOM on long files. */
    fun decodeAndResampleSegment(context: Context, uri: Uri, startUs: Long, endUs: Long): FloatArray {
        require(startUs >= 0 && endUs > startUs) { "Некорректный диапазон аудио" }
        val extractor = MediaExtractor()
        var codec: MediaCodec? = null
        try {
            extractor.setDataSource(context, uri, null)
            val trackIndex = (0 until extractor.trackCount).firstOrNull { index ->
                extractor.getTrackFormat(index).getString(MediaFormat.KEY_MIME)?.startsWith("audio/") == true
            } ?: throw AudioProcessingException("В выбранном файле нет аудиодорожки")
            val inputFormat = extractor.getTrackFormat(trackIndex)
            val durationUs = inputFormat.getLongOrDefault(MediaFormat.KEY_DURATION, 0L)
            require(durationUs > 0 && durationUs <= MAX_DURATION_US) { "Файл длиннее 3 часов или его длительность не определена" }
            val mime = inputFormat.getString(MediaFormat.KEY_MIME)
                ?: throw AudioProcessingException("Не определён тип аудио")

            extractor.selectTrack(trackIndex)
            extractor.seekTo(startUs, MediaExtractor.SEEK_TO_PREVIOUS_SYNC)
            codec = MediaCodec.createDecoderByType(mime).apply {
                configure(inputFormat, null, null, 0)
                start()
            }

            var outputSampleRate = inputFormat.getIntegerOrDefault(MediaFormat.KEY_SAMPLE_RATE, TARGET_SAMPLE_RATE)
            var outputChannels = inputFormat.getIntegerOrDefault(MediaFormat.KEY_CHANNEL_COUNT, 1)
            var pcmEncoding = AudioFormat.ENCODING_PCM_16BIT
            val samples = FloatCollector()
            val info = MediaCodec.BufferInfo()
            var inputEnded = false
            var outputEnded = false

            while (!outputEnded) {
                if (!inputEnded) {
                    val inputIndex = codec.dequeueInputBuffer(TIMEOUT_US)
                    if (inputIndex >= 0) {
                        val input = requireNotNull(codec.getInputBuffer(inputIndex))
                        input.clear()
                        val size = extractor.readSampleData(input, 0)
                        val sampleTimeUs = extractor.sampleTime
                        if (size < 0 || (sampleTimeUs >= endUs && sampleTimeUs > startUs)) {
                            codec.queueInputBuffer(inputIndex, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            inputEnded = true
                        } else {
                            codec.queueInputBuffer(inputIndex, 0, size, sampleTimeUs, 0)
                            extractor.advance()
                        }
                    }
                }

                when (val outputIndex = codec.dequeueOutputBuffer(info, TIMEOUT_US)) {
                    MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        val format = codec.outputFormat
                        outputSampleRate = format.getIntegerOrDefault(MediaFormat.KEY_SAMPLE_RATE, outputSampleRate)
                        outputChannels = format.getIntegerOrDefault(MediaFormat.KEY_CHANNEL_COUNT, outputChannels)
                        pcmEncoding = format.getIntegerOrDefault(MediaFormat.KEY_PCM_ENCODING, AudioFormat.ENCODING_PCM_16BIT)
                    }
                    MediaCodec.INFO_TRY_AGAIN_LATER -> Unit
                    else -> if (outputIndex >= 0) {
                        codec.getOutputBuffer(outputIndex)?.let { buffer ->
                            if (info.size > 0 && info.presentationTimeUs >= startUs && info.presentationTimeUs < endUs) {
                                samples.add(decodePcm(buffer, info, outputChannels, pcmEncoding))
                            }
                        }
                        codec.releaseOutputBuffer(outputIndex, false)
                        outputEnded = info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0
                    }
                }
            }

            val mono = samples.toArray()
            if (mono.isEmpty()) throw AudioProcessingException("Не удалось прочитать часть аудио")
            return if (outputSampleRate == TARGET_SAMPLE_RATE) mono else resample(mono, outputSampleRate, TARGET_SAMPLE_RATE)
        } catch (error: AudioProcessingException) {
            throw error
        } catch (error: Exception) {
            throw AudioProcessingException(error.message ?: "Не удалось декодировать файл", error)
        } finally {
            try { codec?.stop() } catch (_: Exception) { }
            codec?.release()
            extractor.release()
        }
    }

    private fun decodePcm(buffer: ByteBuffer, info: MediaCodec.BufferInfo, channels: Int, encoding: Int): FloatArray {
        val data = buffer.duplicate().order(ByteOrder.LITTLE_ENDIAN)
        data.position(info.offset)
        data.limit(info.offset + info.size)
        val bytesPerSample = if (encoding == AudioFormat.ENCODING_PCM_FLOAT) 4 else 2
        val frames = info.size / (bytesPerSample * channels)
        val mono = FloatArray(frames)
        repeat(frames) { frame ->
            var sum = 0f
            repeat(channels) {
                sum += if (encoding == AudioFormat.ENCODING_PCM_FLOAT) data.float else data.short / 32768f
            }
            mono[frame] = (sum / channels).coerceIn(-1f, 1f)
        }
        return mono
    }

    private fun resample(input: FloatArray, inputRate: Int, outputRate: Int): FloatArray {
        require(inputRate > 0) { "Некорректная частота дискретизации" }
        val ratio = inputRate.toDouble() / outputRate
        val output = FloatArray((input.size / ratio).toInt().coerceAtLeast(1))
        for (index in output.indices) {
            val source = index * ratio
            val left = source.toInt().coerceAtMost(input.lastIndex)
            val right = (left + 1).coerceAtMost(input.lastIndex)
            output[index] = (input[left] * (1.0 - (source - left)) + input[right] * (source - left)).toFloat()
        }
        return output
    }

    private fun MediaFormat.getIntegerOrDefault(key: String, fallback: Int) = if (containsKey(key)) getInteger(key) else fallback
    private fun MediaFormat.getLongOrDefault(key: String, fallback: Long) = if (containsKey(key)) getLong(key) else fallback

    class AudioProcessingException(message: String, cause: Throwable? = null) : Exception(message, cause)

    private class FloatCollector {
        private val chunks = mutableListOf<FloatArray>()
        private var size = 0
        fun add(chunk: FloatArray) { chunks += chunk; size += chunk.size }
        fun toArray(): FloatArray {
            val result = FloatArray(size)
            var offset = 0
            chunks.forEach { chunk -> chunk.copyInto(result, offset); offset += chunk.size }
            return result
        }
    }
}
