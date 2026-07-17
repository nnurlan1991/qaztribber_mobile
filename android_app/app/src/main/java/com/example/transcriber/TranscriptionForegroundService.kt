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

        private var wakeLock: PowerManager.WakeLock? = null

        /** Запускает foreground-сервис с указанным этапом. */
        fun start(context: Context, stage: String) {
            val intent = Intent(context, TranscriptionForegroundService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_STAGE, stage)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        /** Обновляет текст уведомления (без перезапуска сервиса). */
        fun updateStage(context: Context, stage: String) {
            val intent = Intent(context, TranscriptionForegroundService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_STAGE, stage)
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
                // ВАЖНО: startForeground вызывается первым, до любых других операций
                startForegroundCompat(stage)
                acquireWakeLock()
            }
        }
        return START_STICKY
    }

    private fun acquireWakeLock() {
        // Продлеваем WakeLock при каждом вызове — чтобы long-running операции
        // (скачивание 800МБ, транскрибация) не прерывались при выключении экрана.
        wakeLock?.let { if (it.isHeld) it.release() }
        val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
        wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "QazTriber::TranscriptionLock").apply {
            setReferenceCounted(false)
            acquire(60 * 60 * 1000L) // 1 час
        }
    }

    private fun releaseWakeLock() {
        wakeLock?.let { if (it.isHeld) it.release() }
        wakeLock = null
    }

    private fun startForegroundCompat(stage: String) {
        createChannel()
        val notification = buildNotification(stage)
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

    private fun buildNotification(stage: String): Notification {
        val launchIntent = packageManager.getLaunchIntentForPackage(packageName)
        val pendingIntent = launchIntent?.let {
            PendingIntent.getActivity(
                this, 0, it,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
        }
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("QazTriber")
            .setContentText(stage)
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setOngoing(true)
            .setContentIntent(pendingIntent)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    override fun onDestroy() {
        releaseWakeLock()
        super.onDestroy()
    }
}
