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
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.transcriber.AuthManager
import com.example.transcriber.ModelStorage

/**
 * Экран личного кабинета: информация о пользователе, управление моделями
 * (скачать/удалить), удаление аккаунта.
 */
@Composable
fun AccountScreen(
    user: AuthManager.User?,
    isSmallDownloaded: Boolean,
    isLargeDownloaded: Boolean,
    smallModelSize: Long,
    largeModelSize: Long,
    smallModelState: DownloadState,
    largeModelState: DownloadState,
    smallProgress: Float, smallDownloaded: Long, smallTotal: Long, smallSpeed: Long, smallEta: Long,
    largeProgress: Float, largeDownloaded: Long, largeTotal: Long, largeSpeed: Long, largeEta: Long,
    errorMessage: String?,
    onDownloadSmall: () -> Unit,
    onDownloadLarge: () -> Unit,
    onCancelDownload: () -> Unit,
    onRetryDownload: () -> Unit,
    onDeleteSmall: () -> Unit,
    onDeleteLarge: () -> Unit,
    onSignOut: () -> Unit,
    onDeleteAccount: () -> Unit,
    onBack: () -> Unit
) {
    val c = MaterialTheme.colorScheme
    var showDeleteAccountDialog by remember { mutableStateOf(false) }
    var showDeleteSmallDialog by remember { mutableStateOf(false) }
    var showDeleteLargeDialog by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize().statusBarsPadding().padding(18.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, "Назад", tint = c.onSurface) }
            Text("Аккаунт", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.padding(start = 8.dp))
        }
        Spacer(Modifier.height(20.dp))

        // Профиль пользователя
        Card(
            colors = CardDefaults.cardColors(containerColor = c.surface),
            shape = RoundedCornerShape(20.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, c.onSurface.copy(alpha = 0.15f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Surface(shape = CircleShape, color = c.primary.copy(alpha = 0.12f)) {
                    Icon(Icons.Default.Person, null, tint = c.primary, modifier = Modifier.size(28.dp).padding(6.dp))
                }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        user?.email ?: "Анонимный пользователь",
                        fontWeight = FontWeight.Bold, color = c.onSurface, fontSize = 15.sp
                    )
                    Spacer(Modifier.height(2.dp))
                    val provider = when (user?.provider) {
                        "google" -> "Вход через Google"
                        "email" -> "Вход через Email"
                        else -> "Без авторизации"
                    }
                    Text(provider, color = c.onSurfaceVariant, fontSize = 12.sp)
                    if (user != null) {
                        Text("UID: ${user.id.take(12)}…", color = c.onSurfaceVariant, fontSize = 11.sp)
                    }
                }
            }
        }

        Spacer(Modifier.height(24.dp))
        Text("Языковые модели", color = c.primary, fontWeight = FontWeight.Bold, fontSize = 12.sp, letterSpacing = 1.sp)
        Spacer(Modifier.height(8.dp))

        // Малая модель
        ModelManagementCard(
            title = "220M · Быстрая",
            subtitle = "Повседневная запись",
            isDownloaded = isSmallDownloaded,
            sizeBytes = smallModelSize,
            state = smallModelState,
            progress = smallProgress, downloadedBytes = smallDownloaded, totalBytes = smallTotal,
            speedBps = smallSpeed, etaSec = smallEta,
            errorMessage = errorMessage,
            onDownload = onDownloadSmall,
            onCancel = onCancelDownload,
            onRetry = onRetryDownload,
            onDelete = { showDeleteSmallDialog = true }
        )
        Spacer(Modifier.height(10.dp))

        // Большая модель
        ModelManagementCard(
            title = "600M · Точная",
            subtitle = "Максимальная точность",
            isDownloaded = isLargeDownloaded,
            sizeBytes = largeModelSize,
            state = largeModelState,
            progress = largeProgress, downloadedBytes = largeDownloaded, totalBytes = largeTotal,
            speedBps = largeSpeed, etaSec = largeEta,
            errorMessage = errorMessage,
            onDownload = onDownloadLarge,
            onCancel = onCancelDownload,
            onRetry = onRetryDownload,
            onDelete = { showDeleteLargeDialog = true }
        )

        Spacer(Modifier.height(24.dp))

        // Кнопка выхода
        OutlinedButton(
            onClick = onSignOut,
            modifier = Modifier.fillMaxWidth().height(48.dp),
            shape = RoundedCornerShape(12.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, c.onSurfaceVariant.copy(alpha = 0.3f))
        ) {
            Text("Выйти из аккаунта", color = c.onSurface, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        }

        Spacer(Modifier.height(12.dp))

        // Удаление аккаунта
        Surface(
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { showDeleteAccountDialog = true },
            shape = RoundedCornerShape(12.dp),
            color = c.error.copy(alpha = 0.08f),
            border = androidx.compose.foundation.BorderStroke(1.dp, c.error.copy(alpha = 0.3f))
        ) {
            Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.DeleteForever, null, tint = c.error, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("Удалить аккаунт", fontWeight = FontWeight.SemiBold, color = c.error, fontSize = 14.sp)
                    Text("Все данные будут удалены безвозвратно", color = c.error.copy(alpha = 0.7f), fontSize = 12.sp)
                }
            }
        }
    }

    // Диалог удаления аккаунта
    if (showDeleteAccountDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteAccountDialog = false },
            title = { Text("Удалить аккаунт?") },
            text = {
                Text("Ваш аккаунт Firebase будет удалён. Локальные сессии и модели останутся на устройстве. " +
                     "Это действие необратимо.")
            },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteAccountDialog = false
                    onDeleteAccount()
                }) { Text("Удалить навсегда", color = c.error) }
            },
            dismissButton = { TextButton(onClick = { showDeleteAccountDialog = false }) { Text("Отмена") } }
        )
    }
    if (showDeleteSmallDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteSmallDialog = false },
            title = { Text("Удалить модель 220M?") },
            text = { Text("Файл модели (${formatMb(smallModelSize)}) будет удалён для освобождения места.") },
            confirmButton = {
                TextButton(onClick = { showDeleteSmallDialog = false; onDeleteSmall() }) {
                    Text("Удалить", color = c.error)
                }
            },
            dismissButton = { TextButton(onClick = { showDeleteSmallDialog = false }) { Text("Отмена") } }
        )
    }
    if (showDeleteLargeDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteLargeDialog = false },
            title = { Text("Удалить модель 600M?") },
            text = { Text("Файл модели (${formatMb(largeModelSize)}) будет удалён для освобождения места.") },
            confirmButton = {
                TextButton(onClick = { showDeleteLargeDialog = false; onDeleteLarge() }) {
                    Text("Удалить", color = c.error)
                }
            },
            dismissButton = { TextButton(onClick = { showDeleteLargeDialog = false }) { Text("Отмена") } }
        )
    }
}

@Composable
private fun ModelManagementCard(
    title: String,
    subtitle: String,
    isDownloaded: Boolean,
    sizeBytes: Long,
    state: DownloadState,
    progress: Float, downloadedBytes: Long, totalBytes: Long,
    speedBps: Long, etaSec: Long,
    errorMessage: String?,
    onDownload: () -> Unit,
    onCancel: () -> Unit,
    onRetry: () -> Unit,
    onDelete: () -> Unit
) {
    val c = MaterialTheme.colorScheme
    Card(
        colors = CardDefaults.cardColors(containerColor = c.surface),
        shape = RoundedCornerShape(18.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            if (isDownloaded) Color(0xFF2E7D32).copy(alpha = 0.3f) else c.onSurface.copy(alpha = 0.15f)
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(shape = CircleShape, color = if (isDownloaded) Color(0xFF2E7D32).copy(alpha = 0.15f) else c.primary.copy(alpha = 0.12f)) {
                    Icon(Icons.Default.GraphicEq, null, tint = if (isDownloaded) Color(0xFF2E7D32) else c.primary, modifier = Modifier.size(22.dp).padding(4.dp))
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(title, fontWeight = FontWeight.SemiBold, color = c.onSurface, fontSize = 14.sp)
                    Text(
                        if (isDownloaded) "$subtitle · ${formatMb(sizeBytes)}" else subtitle,
                        color = c.onSurfaceVariant, fontSize = 12.sp
                    )
                }
                if (isDownloaded) {
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Default.Delete, "Удалить", tint = c.onSurfaceVariant, modifier = Modifier.size(20.dp))
                    }
                }
            }
            if (!isDownloaded) {
                Spacer(Modifier.height(10.dp))
                if (state == DownloadState.IDLE || state == DownloadState.ERROR || state == DownloadState.CANCELLED) {
                    OutlinedButton(
                        onClick = onDownload,
                        modifier = Modifier.fillMaxWidth().height(42.dp),
                        shape = RoundedCornerShape(10.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, c.primary.copy(alpha = 0.4f))
                    ) {
                        Icon(Icons.Default.CloudDownload, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Скачать", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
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

private fun formatMb(bytes: Long): String = when {
    bytes >= 1_000_000_000 -> "%.2f ГБ".format(bytes / 1_000_000_000.0)
    bytes >= 1_000_000 -> "%.0f МБ".format(bytes / 1_000_000.0)
    else -> "$bytes Б"
}
