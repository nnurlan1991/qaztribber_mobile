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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.transcriber.ModelStorage

/**
 * Экран онбординга — показывается при первом запуске, если ни одна модель не скачана.
 *
 * Объясняет пользователю, что для работы нужны языковые модели, которые будут
 * храниться на устройстве и обрабатывать речь локально (без интернета).
 *
 * Обе модели можно качать **параллельно**. Кнопка «Продолжить» активна сразу —
 * загрузка продолжится в фоне после перехода на Home.
 * Layout без вертикального скролла — всё помещается на одном экране.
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
    onCancelSmall: () -> Unit,
    onCancelLarge: () -> Unit,
    onRetrySmall: () -> Unit,
    onRetryLarge: () -> Unit,
    onContinue: () -> Unit
) {
    val c = MaterialTheme.colorScheme
    Column(
        Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 20.dp, vertical = 12.dp)
    ) {
        // Шапка: лого + иконка
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            QazLogo(size = 40.dp)
            Spacer(Modifier.width(10.dp))
            Surface(shape = CircleShape, color = c.primary.copy(alpha = 0.12f)) {
                Icon(Icons.Default.CloudDownload, null, tint = c.primary, modifier = Modifier.size(32.dp).padding(6.dp))
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            com.example.transcriber.ui.t("onboarding_welcome"),
            style = MaterialTheme.typography.titleLarge,
            color = c.onBackground,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(4.dp))
        Text(
            com.example.transcriber.ui.t("onboarding_desc"),
            color = c.onSurfaceVariant,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(12.dp))

        // Карточка малой модели
        ModelDownloadCard(
            title = com.example.transcriber.ui.t("model_small"),
            subtitle = com.example.transcriber.ui.t("onboarding_small_subtitle"),
            isDownloaded = isSmallDownloaded,
            state = smallModelState,
            progress = smallProgress,
            downloadedBytes = smallDownloaded,
            totalBytes = smallTotal,
            speedBps = smallSpeed,
            etaSec = smallEta,
            errorMessage = errorMessage,
            onDownload = onDownloadSmall,
            onCancel = onCancelSmall,
            onRetry = onRetrySmall
        )
        Spacer(Modifier.height(8.dp))

        // Карточка большой модели
        ModelDownloadCard(
            title = com.example.transcriber.ui.t("model_large"),
            subtitle = com.example.transcriber.ui.t("onboarding_large_subtitle"),
            isDownloaded = isLargeDownloaded,
            state = largeModelState,
            progress = largeProgress,
            downloadedBytes = largeDownloaded,
            totalBytes = largeTotal,
            speedBps = largeSpeed,
            etaSec = largeEta,
            errorMessage = errorMessage,
            onDownload = onDownloadLarge,
            onCancel = onCancelLarge,
            onRetry = onRetryLarge
        )

        Spacer(Modifier.weight(1f))

        // Подсказка про хранилище — компактная
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.GraphicEq, null, tint = c.onSurfaceVariant, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(6.dp))
            Text(
                com.example.transcriber.ui.t("onboarding_storage_hint"),
                color = c.onSurfaceVariant, fontSize = 10.sp, lineHeight = 13.sp
            )
        }

        Spacer(Modifier.height(8.dp))

        // Кнопка «Продолжить» — всегда активна (загрузка продолжится в фоне)
        QazGoldButton(
            text = if (isModelLoading) "Загрузка модели…" else "Продолжить",
            onClick = onContinue,
            enabled = !isModelLoading,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(6.dp))
        Text(
            "Можно продолжить сразу — модели докачаются в фоне",
            color = c.onSurfaceVariant.copy(alpha = 0.6f),
            fontSize = 10.sp,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center
        )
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
        shape = RoundedCornerShape(14.dp),
        color = c.surface,
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            if (isDownloaded) Color(0xFF2E7D32).copy(alpha = 0.3f) else c.onSurface.copy(alpha = 0.15f)
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(shape = CircleShape, color = if (isDownloaded) Color(0xFF2E7D32).copy(alpha = 0.15f) else c.primary.copy(alpha = 0.12f)) {
                    if (isDownloaded) {
                        Icon(Icons.Default.Check, null, tint = Color(0xFF2E7D32), modifier = Modifier.size(18.dp).padding(3.dp))
                    } else {
                        Icon(Icons.Default.GraphicEq, null, tint = c.primary, modifier = Modifier.size(18.dp).padding(3.dp))
                    }
                }
                Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f)) {
                    Text(title, fontWeight = FontWeight.Bold, color = c.onSurface, fontSize = 13.sp)
                    Text(subtitle, color = c.onSurfaceVariant, fontSize = 10.sp, maxLines = 1)
                }
                if (isDownloaded) {
                    Surface(shape = RoundedCornerShape(6.dp), color = Color(0xFF2E7D32).copy(alpha = 0.15f)) {
                        Text("✓", color = Color(0xFF2E7D32), fontSize = 11.sp, fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                    }
                }
            }
            if (!isDownloaded) {
                Spacer(Modifier.height(6.dp))
                if (state == DownloadState.IDLE || state == DownloadState.ERROR || state == DownloadState.CANCELLED) {
                    Surface(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).clickable(onClick = onDownload),
                        shape = RoundedCornerShape(8.dp),
                        color = c.primary,
                        border = androidx.compose.foundation.BorderStroke(1.dp, c.primary)
                    ) {
                        Row(
                            Modifier.padding(vertical = 7.dp).fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.CloudDownload, null, tint = c.onPrimary, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Скачать", color = c.onPrimary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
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
