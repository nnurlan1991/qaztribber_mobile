package com.example.transcriber.ui

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.transcriber.TranscriptionStatus
import com.example.transcriber.db.SessionEntity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HistoryScreen(
    sessions: List<SessionEntity>,
    isLoading: Boolean,
    filesExist: (String) -> Boolean,
    onOpenSession: (String) -> Unit,
    onDeleteSession: (String) -> Unit,
    onBack: () -> Unit,
    onNewRecording: () -> Unit,
    onOpenMore: () -> Unit = {},
    onOpenSettings: () -> Unit = {}
) {
    val c = MaterialTheme.colorScheme
    var pendingDelete by remember { mutableStateOf<SessionEntity?>(null) }
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        QazTopBar(title = com.example.transcriber.ui.t("history_title"), onBack = onBack)
        Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
        Spacer(Modifier.height(8.dp))
        when {
            isLoading -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = c.primary)
                }
            }
            sessions.isEmpty() -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Surface(shape = RoundedCornerShape(32.dp), color = c.primaryContainer.copy(alpha = 0.15f)) {
                            Icon(Icons.Default.Assignment, null, tint = c.primary, modifier = Modifier.padding(20.dp).size(48.dp))
                        }
                        Spacer(Modifier.height(16.dp))
                        Text(com.example.transcriber.ui.t("history_empty"), color = c.onSurface, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                        Spacer(Modifier.height(4.dp))
                        Text(com.example.transcriber.ui.t("history_empty_desc"), color = c.onSurfaceVariant, fontSize = 13.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                        Spacer(Modifier.height(20.dp))
                        QazGoldButton(text = com.example.transcriber.ui.t("record_start"), onClick = onNewRecording, icon = Icons.Default.Mic)
                    }
                }
            }
            else -> {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(sessions, key = { it.id }) { session ->
                        SessionCard(
                            session,
                            filesExist(session.id),
                            onClick = { onOpenSession(session.id) },
                            onDelete = { pendingDelete = session }
                        )
                    }
                }
            }
        }
        }
        QazBottomBar(active = HomeNav.History, onHistory = { }, onMore = onOpenMore, onSettings = onOpenSettings)
    }

    // Диалог подтверждения удаления
    pendingDelete?.let { session ->
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text(com.example.transcriber.ui.t("history_delete")) },
            text = { Text(com.example.transcriber.ui.t("history_delete_text")) },
            confirmButton = {
                androidx.compose.material3.TextButton(onClick = {
                    onDeleteSession(session.id)
                    pendingDelete = null
                }) { Text(com.example.transcriber.ui.t("delete"), color = c.error) }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = { pendingDelete = null }) { Text(com.example.transcriber.ui.t("cancel")) }
            }
        )
    }
}

@Composable
private fun SessionCard(
    session: SessionEntity,
    filesExist: Boolean,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    val c = MaterialTheme.colorScheme
    val status = session.statusEnum
    QazGlassCard(modifier = Modifier.fillMaxWidth(), onClick = onClick) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Surface(shape = CircleShape, color = statusColor(status, c).copy(alpha = 0.15f)) {
                Icon(
                    if (session.sourceType == "MIC") Icons.Default.Mic else Icons.Default.Description,
                    null, tint = statusColor(status, c),
                    modifier = Modifier.size(22.dp).padding(4.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    session.originalFilename ?: if (session.sourceType == "MIC") "Запись с микрофона" else "Аудиофайл",
                    fontWeight = FontWeight.SemiBold, color = c.onSurface,
                    maxLines = 1, overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                val preview = when {
                    !filesExist && status == TranscriptionStatus.COMPLETED -> "Файл удалён с вашего устройства"
                    session.transcriptPreview.isNotEmpty() -> session.transcriptPreview
                    status == TranscriptionStatus.ERROR -> session.errorMessage ?: "Ошибка обработки"
                    else -> status.label
                }
                Text(preview, color = c.onSurfaceVariant, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(2.dp))
                Text(
                    "${formatDate(session.createdAt)} · ${formatDurationMs(session.durationMs)}",
                    color = c.onSurfaceVariant, fontSize = 11.sp
                )
            }
            Spacer(Modifier.width(8.dp))
            StatusBadge(status, c)
            IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Default.Delete, "Удалить", tint = c.onSurfaceVariant, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun StatusBadge(status: TranscriptionStatus, c: androidx.compose.material3.ColorScheme) {
    Surface(shape = RoundedCornerShape(8.dp), color = statusColor(status, c).copy(alpha = 0.15f)) {
        Text(
            status.label, fontSize = 10.sp, fontWeight = FontWeight.Bold,
            color = statusColor(status, c),
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

private fun statusColor(status: TranscriptionStatus, c: androidx.compose.material3.ColorScheme): Color = when (status) {
    TranscriptionStatus.COMPLETED -> Color(0xFF2E7D32)
    TranscriptionStatus.ERROR, TranscriptionStatus.INTERRUPTED -> Color(0xFFC62828)
    TranscriptionStatus.RECORDING -> Color(0xFFFF5F4D)
    else -> c.primary
}

private fun formatDate(ts: Long): String =
    SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault()).format(Date(ts))

private fun formatDurationMs(ms: Long): String {
    val s = ms / 1000
    return if (s >= 3600) "%d:%02d:%02d".format(s / 3600, (s / 60) % 60, s % 60)
    else "%d:%02d".format(s / 60, s % 60)
}

@Suppress("unused")
private fun unusedKeepImports() {
    listOf(Icons.Default.Folder)
}
