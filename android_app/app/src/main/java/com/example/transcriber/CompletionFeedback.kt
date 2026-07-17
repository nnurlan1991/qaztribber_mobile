package com.example.transcriber

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log

/**
 * Премиальный финальный гонг с выразительной вибрацией — сигнал успешного
 * завершения длительной операции (транскрибация, скачивание модели).
 *
 * Гонг синтезируется через AudioTrack: сумма синусоидальных гармоник с
 * экспоненциальным затуханием — звучит как настоящий колокол.
 * Вибрация — нарастающий waveform-паттерн с максимальной амплитудой.
 */
object CompletionFeedback {

    private const val TAG = "CompletionFeedback"
    private const val SAMPLE_RATE = 44100
    private const val DURATION_SEC = 2.5

    /** Воспроизводит премиальный гонг + выразительную вибрацию. */
    fun play(context: Context) {
        playGong()
        vibrate(context)
    }

    /**
     * Синтез гонга: 5 гармоник с соотношениями частот настоящего колокола,
     * каждая со своим коэффициентом затухания (высокие частоты затухают быстрее).
     */
    private fun playGong() {
        Thread {
            try {
                val numSamples = (SAMPLE_RATE * DURATION_SEC).toInt()
                val buffer = ShortArray(numSamples)

                // Частоты гармоник (Гц) — аккорд G major с обертонами колокола
                val frequencies = doubleArrayOf(392.0, 494.0, 587.0, 784.0, 1175.0)
                // Амплитуды гармоник — убывают от основного тона
                val amplitudes = doubleArrayOf(1.0, 0.6, 0.45, 0.25, 0.12)
                // Коэффициенты затухания — высокие частоты затухают быстрее (ярче атака)
                val decays = doubleArrayOf(2.0, 3.0, 3.8, 5.0, 6.5)

                // Лёгкая атака: нарастание в первые 8 мс
                val attackSamples = (SAMPLE_RATE * 0.008).toInt()

                for (i in 0 until numSamples) {
                    val t = i.toDouble() / SAMPLE_RATE
                    var sample = 0.0
                    for (h in frequencies.indices) {
                        sample += amplitudes[h] * Math.sin(2 * Math.PI * frequencies[h] * t) *
                            Math.exp(-decays[h] * t)
                    }
                    // Применяем атаку для мягкого начала
                    val env = if (i < attackSamples) i.toDouble() / attackSamples else 1.0
                    // Нормализация и общий уровень громкости
                    val value = sample * env * Short.MAX_VALUE * 0.35
                    buffer[i] = value.toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                }

                val audioTrack = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setSampleRate(SAMPLE_RATE)
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(buffer.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()

                audioTrack.write(buffer, 0, buffer.size)
                // Громкость на максимум
                audioTrack.setVolume(1.0f)
                audioTrack.play()
                // Ждём завершения воспроизведения + небольшой запас
                Thread.sleep((DURATION_SEC * 1000).toLong() + 150)
                audioTrack.release()
            } catch (e: Exception) {
                Log.w(TAG, "Gong synthesis failed: ${e.message}")
                // Fallback на системный тон
                try {
                    val tg = android.media.ToneGenerator(AudioManager.STREAM_NOTIFICATION, 100)
                    tg.startTone(android.media.ToneGenerator.TONE_PROP_BEEP2, 200)
                    Thread.sleep(220)
                    tg.release()
                } catch (_: Exception) { }
            }
        }.start()
    }

    /**
     * Выразительная вибрация: нарастающий waveform-паттерн с максимальной
     * амплитудой — три пульса с усилением от среднего к максимальному.
     * Требует разрешения VIBRATE в манифесте.
     */
    private fun vibrate(context: Context) {
        try {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)
                    ?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            if (vibrator == null) {
                Log.w(TAG, "Vibrator service unavailable")
                return
            }
            if (!vibrator.hasVibrator()) {
                Log.w(TAG, "Device has no vibrator")
                return
            }

            // Нарастающий паттерн: тихий → средний → сильный пульс.
            val timings = longArrayOf(0, 120, 60, 180, 80, 280)
            val amplitudes = intArrayOf(0, 120, 0, 200, 0, 255)

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createWaveform(timings, amplitudes, -1))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(timings, -1)
            }
            Log.d(TAG, "Vibration triggered (sdk=${Build.VERSION.SDK_INT})")
        } catch (e: Exception) {
            Log.e(TAG, "Vibrate failed", e)
        }
    }
}
