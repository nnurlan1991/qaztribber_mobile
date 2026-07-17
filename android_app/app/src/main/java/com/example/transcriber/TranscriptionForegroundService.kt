package com.example.transcriber

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat

/**
 * Foreground service для удержания устройства активным во время скачивания моделей
 * и транскрибации. Показывает постоянное системное уведомление с текущим этапом.
 *
 * Пункт 4 ТЗ: wake lock + foreground notification.
 */
class TranscriptionForegroundService : Service() {

    companion object {
        const val CHANNEL_ID = "transcription_service"
        const val NOTIFICATION_ID = 1001

        const val ACTION_START = "com.example.transcriber.ACTION_START"
        const val ACTION_STOP = "com.example.transcriber.ACTION_STOP"
        const val EXTRA_STAGE = "stage"
        const val EXTRA_PROGRESS = "progress" // 0..100, -1 = без полосы

        private var wakeLock: PowerManager.WakeLock? = null

        /** Запускает foreground-сервис с указанным этапом. [progress] 0..100 или -1. */
        fun start(context: Context, stage: String, progress: Int = -1) {
            val intent = Intent(context, TranscriptionForegroundService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_STAGE, stage)
                putExtra(EXTRA_PROGRESS, progress)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        /** Обновляет текст и полосу прогресса уведомления. [progress] 0..100 или -1. */
        fun updateStage(context: Context, stage: String, progress: Int = -1) {
            val intent = Intent(context, TranscriptionForegroundService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_STAGE, stage)
                putExtra(EXTRA_PROGRESS, progress)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        /** Останавливает сервис и освобождает wake lock. */
        fun stop(context: Context) {
            val intent = Intent(context, TranscriptionForegroundService::class.java).apply {
                action = ACTION_STOP
            }
            context.startService(intent)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                releaseWakeLock()
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_START -> {
                val stage = intent.getStringExtra(EXTRA_STAGE) ?: "Обработка…"
                val progress = intent.getIntExtra(EXTRA_PROGRESS, -1)
                // ВАЖНО: startForeground вызывается первым, до любых других операций
                startForegroundCompat(stage, progress)
                acquireWakeLock()
            }
        }
        return START_STICKY
    }

    private fun acquireWakeLock() {
        // Не пересоздаём WakeLock на каждом updateStage — только если ещё не удерживается.
        if (wakeLock?.isHeld == true) return
        val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
        if (wakeLock == null) {
            wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "QazTriber::TranscriptionLock").apply {
                setReferenceCounted(false)
            }
        }
        wakeLock?.acquire(60 * 60 * 1000L) // 1 час
    }

    private fun releaseWakeLock() {
        wakeLock?.let { if (it.isHeld) it.release() }
        wakeLock = null
    }

    private fun startForegroundCompat(stage: String, progress: Int) {
        createChannel()
        val notification = buildNotification(stage, progress)
        // Тип берётся из манифеста (foregroundServiceType="dataSync")
        startForeground(NOTIFICATION_ID, notification)
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(NotificationManager::class.java)
            if (nm.getNotificationChannel(CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "Транскрибация",
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = "Ход скачивания моделей и распознавания речи"
                    setShowBadge(false)
                }
                nm.createNotificationChannel(channel)
            }
        }
    }

    private fun buildNotification(stage: String, progress: Int): Notification {
        val launchIntent = packageManager.getLaunchIntentForPackage(packageName)
        val pendingIntent = launchIntent?.let {
            PendingIntent.getActivity(
                this, 0, it,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
        }
        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("QazTriber")
            .setContentText(stage)
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setOngoing(true)
            .setContentIntent(pendingIntent)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setOnlyAlertOnce(true)
        if (progress in 0..100) {
            builder.setProgress(100, progress, false)
        }
        return builder.build()
    }

    override fun onDestroy() {
        releaseWakeLock()
        super.onDestroy()
    }
}
