package com.example.transcriber

import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import java.nio.ByteBuffer
import java.nio.ByteOrder

object AudioProcessor {

    fun decodeAndResample(context: Context, uri: Uri): FloatArray? {
        val extractor = MediaExtractor()
        try {
            extractor.setDataSource(context, uri, null)
        } catch (e: Exception) {
            e.printStackTrace()
            return null
        }

        var audioTrackIndex = -1
        var inputFormat: MediaFormat? = null
        for (i in 0 until extractor.trackCount) {
            val format = extractor.getTrackFormat(i)
            val mime = format.getString(MediaFormat.KEY_MIME) ?: ""
            if (mime.startsWith("audio/")) {
                audioTrackIndex = i
                inputFormat = format
                break
            }
        }

        if (audioTrackIndex == -1 || inputFormat == null) {
            extractor.release()
            return null
        }

        extractor.selectTrack(audioTrackIndex)

        val inputSampleRate = inputFormat.getInteger(MediaFormat.KEY_SAMPLE_RATE)
        val channelCount = inputFormat.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
        val mime = inputFormat.getString(MediaFormat.KEY_MIME) ?: ""

        val codec: MediaCodec
        try {
            codec = MediaCodec.createDecoderByType(mime)
            codec.configure(inputFormat, null, null, 0)
            codec.start()
        } catch (e: Exception) {
            e.printStackTrace()
            extractor.release()
            return null
        }

        val allBytes = mutableListOf<Byte>()
        val info = MediaCodec.BufferInfo()
        var isExtractorDone = false
        var isDecoderDone = false

        while (!isDecoderDone) {
            if (!isExtractorDone) {
                val inputBufferIndex = codec.dequeueInputBuffer(10000)
                if (inputBufferIndex >= 0) {
                    val inputBuffer = codec.getInputBuffer(inputBufferIndex) ?: continue
                    val sampleSize = extractor.readSampleData(inputBuffer, 0)
                    if (sampleSize < 0) {
                        codec.queueInputBuffer(inputBufferIndex, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                        isExtractorDone = true
                    } else {
                        val sampleTime = extractor.sampleTime
                        codec.queueInputBuffer(inputBufferIndex, 0, sampleSize, sampleTime, 0)
                        extractor.advance()
                    }
                }
            }

            val outputBufferIndex = codec.dequeueOutputBuffer(info, 10000)
            if (outputBufferIndex >= 0) {
                val outputBuffer = codec.getOutputBuffer(outputBufferIndex)
                if (outputBuffer != null && info.size > 0) {
                    val chunk = ByteArray(info.size)
                    outputBuffer.position(info.offset)
                    outputBuffer.get(chunk)
                    allBytes.addAll(chunk.toList())
                }
                codec.releaseOutputBuffer(outputBufferIndex, false)

                if ((info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                    isDecoderDone = true
                }
            } else if (outputBufferIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                // Format changed
            }
        }

        codec.stop()
        codec.release()
        extractor.release()

        // Convert byte array (PCM 16-bit) to float array
        val pcmData = allBytes.toByteArray()
        val shortBuffer = ByteBuffer.wrap(pcmData).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
        val pcmShorts = ShortArray(shortBuffer.remaining())
        shortBuffer.get(pcmShorts)

        // Convert Stereo/Multi-channel to Mono & Normalise to FloatArray [-1.0, 1.0]
        val monoPCM = if (channelCount == 1) {
            FloatArray(pcmShorts.size) { i -> pcmShorts[i] / 32768.0f }
        } else {
            val monoSize = pcmShorts.size / channelCount
            FloatArray(monoSize) { i ->
                var sum = 0f
                for (c in 0 until channelCount) {
                    sum += pcmShorts[i * channelCount + c]
                }
                (sum / channelCount) / 32768.0f
            }
        }

        // Resample monoPCM from inputSampleRate to 16000Hz
        return if (inputSampleRate == 16000) {
            monoPCM
        } else {
            resample(monoPCM, inputSampleRate, 16000)
        }
    }

    private fun resample(input: FloatArray, inputRate: Int, outputRate: Int): FloatArray {
        val ratio = inputRate.toDouble() / outputRate.toDouble()
        val outputSize = (input.size / ratio).toInt()
        val output = FloatArray(outputSize)

        for (i in 0 until outputSize) {
            val srcIndex = i * ratio
            val index = srcIndex.toInt()
            val fraction = srcIndex - index

            if (index >= input.size - 1) {
                output[i] = input[input.size - 1]
            } else {
                // Linear interpolation
                output[i] = (input[index] * (1 - fraction) + input[index + 1] * fraction).toFloat()
            }
        }
        return output
    }
}
