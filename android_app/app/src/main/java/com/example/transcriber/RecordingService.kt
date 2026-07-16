package com.example.transcriber

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Foreground service that keeps microphone capture alive while the app is
 * backgrounded and shows a pulsing notification so the user always knows
 * recording is in progress.
 *
 * The actual [MicrophoneRecorder] is owned by [RecordingController]; this
 * service only manages the persistent notification lifecycle.
 */
class RecordingService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var pulseJob: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val notification = buildNotification(pulseOn = true)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
        startPulsing()
        return START_STICKY
    }

    override fun onDestroy() {
        pulseJob?.cancel()
        scope.cancel()
        super.onDestroy()
    }

    private fun startPulsing() {
        pulseJob?.cancel()
        pulseJob = scope.launch {
            var on = true
            while (true) {
                delay(PULSE_INTERVAL_MS)
                on = !on
                val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                manager.notify(NOTIFICATION_ID, buildNotification(pulseOn = on))
            }
        }
    }

    private fun buildNotification(pulseOn: Boolean): Notification {
        val tapIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            this, 0, tapIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val title = if (pulseOn) "● Идёт запись" else "Идёт запись…"
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_mic_notification)
            .setContentTitle(title)
            .setContentText("Qaztribber записывает аудио · до 3 часов")
            .setOngoing(true)
            .setColor(if (pulseOn) CORAL_RED else CORAL_RED_DIM)
            .setColorized(true)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(pendingIntent)
            .setOnlyAlertOnce(true)
            .build()
    }

    private fun createChannel() {
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Запись аудио",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Уведомление о фоновой записи с микрофона"
            setShowBadge(false)
        }
        manager.createNotificationChannel(channel)
    }

    private companion object {
        const val CHANNEL_ID = "recording"
        const val NOTIFICATION_ID = 4201
        const val PULSE_INTERVAL_MS = 800L
        const val CORAL_RED = 0xFFFF5F4D.toInt()
        const val CORAL_RED_DIM = 0xFFB33A2E.toInt()
    }
}
