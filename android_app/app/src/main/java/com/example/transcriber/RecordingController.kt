package com.example.transcriber

import android.content.Context
import android.content.Intent
import android.os.Build

/**
 * Singleton bridge between the UI and the foreground recording service.
 *
 * The [MicrophoneRecorder] lives here so it survives configuration changes and
 * keeps capturing audio while the app is backgrounded. [RecordingService] only
 * owns the foreground notification lifecycle and is started/stopped from here.
 */
object RecordingController {

    @Volatile
    var isRecording: Boolean = false
        private set

    private var recorder: MicrophoneRecorder? = null
    private var amplitudeCallback: ((Float) -> Unit)? = null
    private var limitCallback: (() -> Unit)? = null

    fun start(
        context: Context,
        onAmplitudeChanged: (Float) -> Unit,
        onLimitReached: () -> Unit
    ) {
        check(!isRecording) { "Запись уже запущена" }
        amplitudeCallback = onAmplitudeChanged
        limitCallback = onLimitReached

        val newRecorder = MicrophoneRecorder(
            onAmplitudeChanged = { amplitude -> amplitudeCallback?.invoke(amplitude) },
            onLimitReached = {
                isRecording = false
                stopService(context)
                limitCallback?.invoke()
            }
        )
        recorder = newRecorder
        newRecorder.startRecording()
        isRecording = true

        val intent = Intent(context, RecordingService::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.startForegroundService(intent)
        } else {
            context.startService(intent)
        }
    }

    fun stop(context: Context): FloatArray {
        isRecording = false
        val audioData = recorder?.stopRecording() ?: FloatArray(0)
        recorder = null
        amplitudeCallback = null
        limitCallback = null
        stopService(context)
        return audioData
    }

    private fun stopService(context: Context) {
        try {
            context.stopService(Intent(context, RecordingService::class.java))
        } catch (_: Exception) { }
    }
}
