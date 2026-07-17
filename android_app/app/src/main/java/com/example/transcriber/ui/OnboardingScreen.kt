package com.example.transcriber.ui

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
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
import com.example.transcriber.ModelStorage

/**
 * Экран онбординга — показывается при первом запуске, если ни одна модель не скачана.
 *
 * Объясняет пользователю, что для работы нужны языковые модели, которые будут
 * храниться на устройстве и обрабатывать речь локально (без интернета).
 */
@Composable
fun OnboardingScreen(
    smallModelState: DownloadState,
    largeModelState: DownloadState,
    smallProgress: Float, smallDownloaded: Long, smallTotal: Long, smallSpeed: Long, smallEta: Long,
    largeProgress: Float, largeDownloaded: Long, largeTotal: Long, largeSpeed: Long, largeEta: Long,
    errorMessage: String?,
    isSmallDownloaded: Boolean,
    isLargeDownloaded: Boolean,
    isModelLoading: Boolean,
    onDownloadSmall: () -> Unit,
    onDownloadLarge: () -> Unit,
    onCancel: () -> Unit,
    onRetry: () -> Unit,
    onContinue: () -> Unit
) {
    val c = MaterialTheme.colorScheme
    Column(
        Modifier.fillMaxSize().statusBarsPadding().padding(20.dp)
    ) {
        Spacer(Modifier.height(20.dp))
        Surface(shape = CircleShape, color = c.primary.copy(alpha = 0.12f)) {
            Icon(Icons.Default.CloudDownload, null, tint = c.primary, modifier = Modifier.size(48.dp).padding(12.dp))
        }
        Spacer(Modifier.height(16.dp))
        Text("Добро пожаловать!", style = MaterialTheme.typography.headlineMedium, color = c.onBackground)
        Spacer(Modifier.height(8.dp))
        Text(
            "Для распознавания речи QazTribber использует языковые модели. " +
            "Они будут храниться на вашем устройстве и обрабатывать речь локально — " +
            "без интернета и передачи данных на сервер.",
            color = c.onSurfaceVariant, fontSize = 14.sp, lineHeight = 20.sp
        )
        Spacer(Modifier.height(20.dp))

        // Карточка малой модели
        ModelDownloadCard(
            title = "220M · Быстрая",
            subtitle = "Повседневная запись · 305 МБ",
            isDownloaded = isSmallDownloaded,
            state = smallModelState,
            progress = smallProgress,
            downloadedBytes = smallDownloaded,
            totalBytes = smallTotal,
            speedBps = smallSpeed,
            etaSec = smallEta,
            errorMessage = errorMessage,
            onDownload = onDownloadSmall,
            onCancel = onCancel,
            onRetry = onRetry
        )
        Spacer(Modifier.height(12.dp))

        // Карточка большой модели
        ModelDownloadCard(
            title = "600M · Точная",
            subtitle = "Максимальная точность · 797 МБ",
            isDownloaded = isLargeDownloaded,
            state = largeModelState,
            progress = largeProgress,
            downloadedBytes = largeDownloaded,
            totalBytes = largeTotal,
            speedBps = largeSpeed,
            etaSec = largeEta,
            errorMessage = errorMessage,
            onDownload = onDownloadLarge,
            onCancel = onCancel,
            onRetry = onRetry
        )

        Spacer(Modifier.height(16.dp))
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = c.surfaceVariant,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.GraphicEq, null, tint = c.onSurfaceVariant, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(10.dp))
                Text(
                    "Можно скачать одну или обе модели. Хранилище: ~1.1 ГБ",
                    color = c.onSurfaceVariant, fontSize = 12.sp
                )
            }
        }

        Spacer(Modifier.height(20.dp))
        Button(
            onClick = onContinue,
            enabled = (isSmallDownloaded || isLargeDownloaded) && !isModelLoading,
            modifier = Modifier.fillMaxWidth().height(52.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = c.primary, contentColor = c.onPrimary)
        ) {
            if (isModelLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    color = c.onPrimary,
                    strokeWidth = 2.dp
                )
                Spacer(Modifier.width(8.dp))
                Text("Загрузка модели…", fontSize = 15.sp, fontWeight = FontWeight.Bold)
            } else {
                Text("Продолжить", fontSize = 15.sp, fontWeight = FontWeight.Bold)
            }
        }
        Spacer(Modifier.height(8.dp))
        if (!isSmallDownloaded && !isLargeDownloaded) {
            Text(
                "Скачайте хотя бы одну модель, чтобы продолжить",
                color = c.onSurfaceVariant, fontSize = 12.sp,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp)
            )
        }
    }
}

@Composable
private fun ModelDownloadCard(
    title: String,
    subtitle: String,
    isDownloaded: Boolean,
    state: DownloadState,
    progress: Float,
    downloadedBytes: Long,
    totalBytes: Long,
    speedBps: Long,
    etaSec: Long,
    errorMessage: String?,
    onDownload: () -> Unit,
    onCancel: () -> Unit,
    onRetry: () -> Unit
) {
    val c = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = c.surface,
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            if (isDownloaded) Color(0xFF2E7D32).copy(alpha = 0.3f) else c.onSurface.copy(alpha = 0.15f)
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(shape = CircleShape, color = if (isDownloaded) Color(0xFF2E7D32).copy(alpha = 0.15f) else c.primary.copy(alpha = 0.12f)) {
                    if (isDownloaded) {
                        Icon(Icons.Default.Check, null, tint = Color(0xFF2E7D32), modifier = Modifier.size(22.dp).padding(4.dp))
                    } else {
                        Icon(Icons.Default.GraphicEq, null, tint = c.primary, modifier = Modifier.size(22.dp).padding(4.dp))
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(title, fontWeight = FontWeight.Bold, color = c.onSurface, fontSize = 15.sp)
                    Text(subtitle, color = c.onSurfaceVariant, fontSize = 12.sp)
                }
                if (isDownloaded) {
                    Surface(shape = RoundedCornerShape(8.dp), color = Color(0xFF2E7D32).copy(alpha = 0.15f)) {
                        Text("✓ Готова", color = Color(0xFF2E7D32), fontSize = 11.sp, fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
                    }
                }
            }
            if (!isDownloaded) {
                Spacer(Modifier.height(10.dp))
                if (state == DownloadState.IDLE || state == DownloadState.ERROR || state == DownloadState.CANCELLED) {
                    Surface(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable(onClick = onDownload),
                        shape = RoundedCornerShape(10.dp),
                        color = c.primary,
                        border = androidx.compose.foundation.BorderStroke(1.dp, c.primary)
                    ) {
                        Row(
                            Modifier.padding(vertical = 11.dp).fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.CloudDownload, null, tint = c.onPrimary, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Скачать", color = c.onPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                } else {
                    DownloadStatusPanel(
                        state = state,
                        progress = progress,
                        downloadedBytes = downloadedBytes,
                        totalBytes = totalBytes,
                        speedBps = speedBps,
                        etaSec = etaSec,
                        errorMessage = errorMessage,
                        onCancel = onCancel,
                        onRetry = onRetry
                    )
                }
            }
        }
    }
}
