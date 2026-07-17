package com.example.transcriber.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Детальная статус-панель скачивания модели (для онбординга и настроек).
 *
 * Показывает: текущий этап, прогресс в %, скачано/всего, скорость, оставшееся время.
 */
enum class DownloadState { IDLE, CONNECTING, DOWNLOADING, VERIFYING, COMPLETED, ERROR, CANCELLED }

@Composable
fun DownloadStatusPanel(
    state: DownloadState,
    progress: Float,
    downloadedBytes: Long,
    totalBytes: Long,
    speedBps: Long,
    etaSec: Long,
    errorMessage: String?,
    onCancel: () -> Unit,
    onRetry: () -> Unit
) {
    val c = MaterialTheme.colorScheme
    val color = when (state) {
        DownloadState.COMPLETED -> Color(0xFF2E7D32)
        DownloadState.ERROR, DownloadState.CANCELLED -> Color(0xFFC62828)
        else -> c.primary
    }
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = c.surface,
        border = androidx.compose.foundation.BorderStroke(1.dp, color.copy(alpha = 0.3f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                when (state) {
                    DownloadState.CONNECTING, DownloadState.VERIFYING ->
                        CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = color)
                    DownloadState.DOWNLOADING ->
                        CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = color)
                    DownloadState.COMPLETED ->
                        Box(Modifier.size(18.dp).clip(CircleShape).background(color.copy(alpha = 0.15f)), contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.Check, null, tint = color, modifier = Modifier.size(14.dp))
                        }
                    DownloadState.ERROR, DownloadState.CANCELLED ->
                        Box(Modifier.size(18.dp).clip(CircleShape).background(color.copy(alpha = 0.15f)), contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.Error, null, tint = color, modifier = Modifier.size(14.dp))
                        }
                    DownloadState.IDLE ->
                        Icon(Icons.Default.Download, null, tint = c.onSurfaceVariant, modifier = Modifier.size(18.dp))
                }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        when (state) {
                            DownloadState.IDLE -> "Готово к скачиванию"
                            DownloadState.CONNECTING -> "Подключение к серверу…"
                            DownloadState.DOWNLOADING -> "Скачивание… ${(progress * 100).toInt()}%"
                            DownloadState.VERIFYING -> "Проверка целостности…"
                            DownloadState.COMPLETED -> "Модель готова"
                            DownloadState.ERROR -> "Ошибка"
                            DownloadState.CANCELLED -> "Отменено"
                        },
                        color = c.onSurface,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp
                    )
                    val detail = when (state) {
                        DownloadState.DOWNLOADING -> buildString {
                            append(formatBytes(downloadedBytes))
                            if (totalBytes > 0) append(" / ${formatBytes(totalBytes)}")
                            if (speedBps > 0) append(" · ${formatBytes(speedBps)}/с")
                            if (etaSec > 0) append(" · ~${formatEta(etaSec)}")
                        }
                        DownloadState.ERROR -> errorMessage ?: "Неизвестная ошибка"
                        DownloadState.COMPLETED -> formatBytes(downloadedBytes)
                        DownloadState.CANCELLED -> "Скачано ${formatBytes(downloadedBytes)} из ${formatBytes(totalBytes)}"
                        else -> ""
                    }
                    if (detail.isNotEmpty()) {
                        Text(detail, color = c.onSurfaceVariant, fontSize = 11.sp)
                    }
                }
                when (state) {
                    DownloadState.DOWNLOADING, DownloadState.CONNECTING, DownloadState.VERIFYING ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = color.copy(alpha = 0.15f),
                            modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable { onCancel() }
                        ) {
                            Row(Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                                Icon(Icons.Default.Close, "Отмена", tint = color, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Отмена", color = color, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    DownloadState.ERROR, DownloadState.CANCELLED ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = color.copy(alpha = 0.15f),
                            modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable { onRetry() }
                        ) {
                            Row(Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                                Icon(Icons.Default.Refresh, "Повторить", tint = color, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Повторить", color = color, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    else -> Unit
                }
            }
            if (state == DownloadState.DOWNLOADING && totalBytes > 0) {
                Spacer(Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = progress.coerceIn(0f, 1f),
                    modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)),
                    color = color,
                    trackColor = color.copy(alpha = 0.15f)
                )
            }
        }
    }
}

private fun formatBytes(bytes: Long): String = when {
    bytes >= 1_000_000_000 -> "%.2f ГБ".format(bytes / 1_000_000_000.0)
    bytes >= 1_000_000 -> "%.1f МБ".format(bytes / 1_000_000.0)
    bytes >= 1_000 -> "%.0f КБ".format(bytes / 1000.0)
    else -> "$bytes Б"
}

private fun formatEta(sec: Long): String = when {
    sec >= 3600 -> "%d:%02d:%02d".format(sec / 3600, (sec / 60) % 60, sec % 60)
    sec >= 60 -> "%d:%02d".format(sec / 60, sec % 60)
    else -> "${sec}с"
}
