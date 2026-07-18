package com.example.transcriber.ui

import android.content.Intent
import android.media.MediaPlayer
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.transcriber.FileStorage
import com.example.transcriber.TranscriptionStatus
import com.example.transcriber.db.SessionEntity
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SessionDetailScreen(
    session: SessionEntity?,
    transcriptText: String,
    filesExist: Boolean,
    onBack: () -> Unit,
    onDelete: () -> Unit,
    onNewRecording: () -> Unit,
    onRenameSession: (String, String) -> Unit = { _, _ -> },
    onRetryTranscription: () -> Unit = {},
    sessionNumber: Int = 0
) {
    val context = LocalContext.current
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showRenameDialog by remember { mutableStateOf(false) }
    var showFilesDialog by remember { mutableStateOf(false) }
    val c = MaterialTheme.colorScheme

    if (session == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = c.primary)
        }
        return
    }

    val status = session.statusEnum
    val audioFile = remember(session.id, filesExist) {
        if (!filesExist) null
        else com.example.transcriber.AudioCompressor.playableAudioFile(context, session.id)
    }

    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        QazTopBar(title = com.example.transcriber.ui.t("session_title"), onBack = onBack) {
            IconButton(onClick = { showRenameDialog = true }) {
                Icon(Icons.Default.Edit, "Переименовать", tint = c.onSurfaceVariant)
            }
            IconButton(onClick = { showDeleteDialog = true }) {
                Icon(Icons.Default.Delete, "Удалить", tint = c.onSurfaceVariant)
            }
        }
        Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
        Spacer(Modifier.height(12.dp))

        MetaCard(session, filesExist, sessionNumber)

        Spacer(Modifier.height(12.dp))

        // Встроенный аудио-плеер
        if (audioFile != null) {
            AudioPlayerCard(audioFile)
            Spacer(Modifier.height(12.dp))
        }

        // Текст / статус
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = c.surfaceVariant,
            modifier = Modifier.weight(1f).fillMaxWidth()
        ) {
            when {
                status == TranscriptionStatus.ERROR -> {
                    Box(Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
                        Text(session.errorMessage ?: "Ошибка обработки", color = c.onSurfaceVariant)
                    }
                }
                status in TranscriptionStatus.ACTIVE_SET -> {
                    Box(Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(color = c.primary)
                            Spacer(Modifier.height(12.dp))
                            Text(
                                if (status == TranscriptionStatus.TRANSCRIBING && session.progressTotal > 0)
                                    "${status.label} · ${session.progressCurrent}/${session.progressTotal}"
                                else status.label,
                                color = c.onSurfaceVariant
                            )
                        }
                    }
                }
                !filesExist && status == TranscriptionStatus.COMPLETED -> {
                    Box(Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
                        Text("Файл удалён с вашего устройства", color = c.onSurfaceVariant)
                    }
                }
                transcriptText.isNotEmpty() -> {
                    SelectionContainer {
                        Text(
                            transcriptText, color = c.onSurface, fontSize = 15.sp,
                            modifier = Modifier.padding(16.dp).verticalScroll(rememberScrollState())
                        )
                    }
                }
                else -> {
                    Box(Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
                        Text(com.example.transcriber.ui.t("session_no_text"), color = c.onSurfaceVariant)
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        // Действия — кнопки в один ряд
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            ActionChip(Icons.Default.ContentCopy, "Копировать", Modifier.weight(1f)) {
                val clip = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                clip.setPrimaryClip(android.content.ClipData.newPlainText("transcript", transcriptText))
                showGoldToast(context, "Скопировано", android.widget.Toast.LENGTH_SHORT)
            }
            ActionChip(Icons.Default.Share, "Текст", Modifier.weight(1f)) {
                val send = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, transcriptText)
                }
                context.startActivity(Intent.createChooser(send, "Поделиться текстом"))
            }
            ActionChip(Icons.Default.Folder, "Папка", Modifier.weight(1f), enabled = filesExist) {
                showFilesDialog = true
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            ActionChip(Icons.Default.Description, "Gemini", Modifier.weight(1f)) {
                val clip = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                clip.setPrimaryClip(android.content.ClipData.newPlainText("transcription", transcriptText))
                showGoldToast(context, "Текст скопирован. Вставьте в Gemini", android.widget.Toast.LENGTH_LONG)
                context.startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse("https://gemini.google.com/gem/1JBgcHx9CZmalO7WdJlQ2JBl9yUgAnKde?usp=sharing")))
            }
            ActionChip(Icons.Default.Description, "Новая запись", Modifier.weight(1f)) { onNewRecording() }
        }
        // Пункт 3: кнопка «Транскрибировать заново» — повторный запуск с текущей моделью.
        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth()) {
            ActionChip(Icons.Default.Refresh, "Транскрибировать заново", Modifier.fillMaxWidth(), enabled = filesExist) {
                onRetryTranscription()
            }
        }
        }
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text(com.example.transcriber.ui.t("session_delete")) },
            text = { Text("Файлы аудио и текста будут удалены безвозвратно. Запись в журнале останется с пометкой «файл удалён».") },
            confirmButton = {
                TextButton(onClick = { showDeleteDialog = false; onDelete() }) { Text(com.example.transcriber.ui.t("session_delete_files"), color = c.error) }
            },
            dismissButton = { TextButton(onClick = { showDeleteDialog = false }) { Text(com.example.transcriber.ui.t("cancel")) } }
        )
    }

    if (showRenameDialog) {
        RenameSessionDialog(
            initialName = session.displayName
                ?: com.example.transcriber.ui.t("session_default_prefix") + " " + sessionNumber,
            onConfirm = { newName ->
                onRenameSession(session.id, newName)
                showRenameDialog = false
            },
            onDismiss = { showRenameDialog = false }
        )
    }

    if (showFilesDialog) {
        SessionFilesDialog(
            sessionId = session.id,
            onDismiss = { showFilesDialog = false }
        )
    }
}

/**
 * Встроенный аудио-плеер: Play/Pause, полоса прогресса, время, кнопка Share.
 */
@Composable
private fun AudioPlayerCard(audioFile: File) {
    val c = MaterialTheme.colorScheme
    val context = LocalContext.current

    var mediaPlayer by remember { mutableStateOf<MediaPlayer?>(null) }
    var isPlaying by remember { mutableStateOf(false) }
    var currentPosition by remember { mutableStateOf(0) }
    var duration by remember { mutableStateOf(0) }

    // Инициализация плеера
    var playerError by remember { mutableStateOf(false) }
    LaunchedEffect(audioFile) {
        if (mediaPlayer == null && audioFile != null) {
            playerError = false
            runCatching {
                MediaPlayer().apply {
                    setDataSource(audioFile.absolutePath)
                    prepare()
                    duration = this.duration
                    setOnCompletionListener {
                        isPlaying = false
                        currentPosition = 0
                        seekTo(0)
                    }
                }
            }.onSuccess { mp -> mediaPlayer = mp }
             .onFailure { playerError = true }
        }
    }

    // Обновление позиции во время воспроизведения
    LaunchedEffect(isPlaying) {
        while (isPlaying) {
            mediaPlayer?.let { currentPosition = it.currentPosition }
            kotlinx.coroutines.delay(200)
        }
    }

    // Освобождение ресурсов
    DisposableEffect(audioFile) {
        onDispose {
            mediaPlayer?.release()
            mediaPlayer = null
            isPlaying = false
        }
    }

    if (playerError) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = c.surface),
            shape = RoundedCornerShape(16.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, c.onSurfaceVariant.copy(alpha = 0.2f))
        ) {
            Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.GraphicEq, null, tint = c.onSurfaceVariant, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text("Аудиофайл недоступен для воспроизведения", color = c.onSurfaceVariant, fontSize = 13.sp)
            }
        }
        return
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = c.surface),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, c.primary.copy(alpha = 0.3f))
    ) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                // Кнопка Play/Pause
                Surface(
                    shape = CircleShape,
                    color = c.primary,
                    modifier = Modifier.size(44.dp).clickable {
                        mediaPlayer?.let { mp ->
                            if (isPlaying) {
                                mp.pause()
                                isPlaying = false
                            } else {
                                mp.start()
                                isPlaying = true
                            }
                        }
                    }
                ) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Icon(
                            if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            "Play/Pause",
                            tint = c.onPrimary,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                Spacer(Modifier.width(12.dp))

                Column(Modifier.weight(1f)) {
                    // Полоса прогресса
                    Slider(
                        value = if (duration > 0) currentPosition.toFloat() / duration else 0f,
                        onValueChange = { fraction ->
                            mediaPlayer?.let { mp ->
                                val newPos = (fraction * duration).toInt()
                                mp.seekTo(newPos)
                                currentPosition = newPos
                            }
                        },
                        colors = SliderDefaults.colors(
                            thumbColor = c.primary,
                            activeTrackColor = c.primary,
                            inactiveTrackColor = c.onSurfaceVariant.copy(alpha = 0.2f)
                        )
                    )
                    // Время
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(formatTime(currentPosition), color = c.onSurfaceVariant, fontSize = 11.sp)
                        Text(formatTime(duration), color = c.onSurfaceVariant, fontSize = 11.sp)
                    }
                }

                Spacer(Modifier.width(8.dp))

                // Кнопка Share аудио
                IconButton(onClick = {
                    val uri = FileStorage.shareUri(context, audioFile)
                    val send = Intent(Intent.ACTION_SEND).apply {
                        type = "audio/*"
                        putExtra(Intent.EXTRA_STREAM, uri)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    context.startActivity(Intent.createChooser(send, "Поделиться аудио"))
                }) {
                    Icon(Icons.Default.Share, "Поделиться", tint = c.primary, modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}

@Composable
private fun MetaCard(session: SessionEntity, filesExist: Boolean, sessionNumber: Int) {
    val c = MaterialTheme.colorScheme
    Card(
        colors = CardDefaults.cardColors(containerColor = c.surface),
        shape = RoundedCornerShape(20.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, c.onSurface.copy(alpha = 0.15f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(14.dp)) {
            Text(
                session.displayTitle(sessionNumber, com.example.transcriber.ui.t("session_default_prefix")),
                fontWeight = FontWeight.Bold, color = c.onSurface
            )
            Spacer(Modifier.height(6.dp))
            MetaRow("Дата", SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault()).format(Date(session.createdAt)))
            MetaRow("Длительность", formatDurationMs(session.durationMs))
            MetaRow("Источник", when (session.sourceType) { "MIC" -> "Микрофон"; "FILE" -> "Файл"; "DICTAPHONE" -> "Диктофон"; else -> session.sourceType })
            MetaRow("Модель", if (session.modelUsed == "small") "Малая" else "Большая")
            MetaRow("Статус", session.statusEnum.label)
            if (!filesExist && session.statusEnum == TranscriptionStatus.COMPLETED) {
                Spacer(Modifier.height(4.dp))
                Surface(shape = RoundedCornerShape(8.dp), color = c.error.copy(alpha = 0.12f)) {
                    Text("Файл удалён с вашего устройства", color = c.error, fontSize = 12.sp,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                }
            }
        }
    }
}

@Composable
private fun MetaRow(key: String, value: String) {
    val c = MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(key, color = c.onSurfaceVariant, fontSize = 12.sp)
        Text(value, color = c.onSurface, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun ActionChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    val c = MaterialTheme.colorScheme
    Surface(
        modifier = modifier.clip(RoundedCornerShape(10.dp)).clickable(enabled = enabled, onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        color = if (enabled) c.surface else c.surfaceVariant,
        border = androidx.compose.foundation.BorderStroke(1.dp, if (enabled) c.primary.copy(alpha = 0.4f) else c.onSurfaceVariant.copy(alpha = 0.2f))
    ) {
        Row(
            Modifier.padding(vertical = 10.dp).fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, null, tint = if (enabled) c.primary else c.onSurfaceVariant, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text(
                label,
                color = if (enabled) c.primary else c.onSurfaceVariant,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private fun formatTime(ms: Int): String {
    val s = ms / 1000
    return "%d:%02d".format(s / 60, s % 60)
}

private fun formatDurationMs(ms: Long): String {
    val s = ms / 1000
    return if (s >= 3600) "%d:%02d:%02d".format(s / 3600, (s / 60) % 60, s % 60)
    else "%d:%02d".format(s / 60, s % 60)
}

/**
 * Диалог со списком файлов сессии внутри приложения.
 * Показывает все файлы сессии (audio.wav, audio.m4a, transcript.txt, meta.json)
 * с размером и кнопками «Открыть» и «Поделиться». Кнопка «назад» возвращает
 * в карточку сессии.
 */
@Composable
private fun SessionFilesDialog(
    sessionId: String,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val c = MaterialTheme.colorScheme
    val sessionDir = FileStorage.sessionDir(context, sessionId)
    val files = remember(sessionId) {
        sessionDir.listFiles()?.sortedByDescending { it.lastModified() } ?: emptyList()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {},
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Folder, null, tint = c.primary, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(8.dp))
                Text("Файлы сессии", fontWeight = FontWeight.Bold, color = c.onSurface)
            }
        },
        text = {
            Column {
                Text(
                    sessionDir.absolutePath,
                    color = c.onSurfaceVariant,
                    fontSize = 10.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(10.dp))
                if (files.isEmpty()) {
                    Text("Файлы не найдены", color = c.onSurfaceVariant, fontSize = 13.sp)
                } else {
                    files.forEach { file ->
                        FileRow(file = file, context = context)
                        Spacer(Modifier.height(4.dp))
                    }
                }
                Spacer(Modifier.height(10.dp))
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.align(Alignment.End)
                ) {
                    Text("Закрыть", color = c.primary, fontWeight = FontWeight.Bold)
                }
            }
        }
    )
}

@Composable
private fun FileRow(file: File, context: android.content.Context) {
    val c = MaterialTheme.colorScheme
    val extension = file.extension.lowercase()
    val icon = when (extension) {
        "wav", "m4a", "pcm" -> Icons.Default.GraphicEq
        "txt" -> Icons.Default.Description
        "json" -> Icons.Default.Description
        else -> Icons.Default.Description
    }
    val iconColor = when (extension) {
        "wav", "m4a", "pcm" -> c.primary
        "txt" -> Color(0xFF2E7D32)
        "json" -> Color(0xFF6A1B9A)
        else -> c.onSurfaceVariant
    }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        color = c.surfaceVariant.copy(alpha = 0.4f)
    ) {
        Row(
            Modifier.padding(10.dp).fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, null, tint = iconColor, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    file.name,
                    color = c.onSurface,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    formatFileSize(file.length()),
                    color = c.onSurfaceVariant,
                    fontSize = 10.sp
                )
            }
            // Кнопка «Открыть»
            IconButton(onClick = {
                openFileExternally(context, file)
            }, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Default.Folder, "Открыть", tint = c.primary, modifier = Modifier.size(16.dp))
            }
            // Кнопка «Поделиться»
            IconButton(onClick = {
                shareFile(context, file)
            }, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Default.Share, "Поделиться", tint = c.primary, modifier = Modifier.size(16.dp))
            }
        }
    }
}

private fun openFileExternally(context: android.content.Context, file: File) {
    runCatching {
        val uri = FileStorage.shareUri(context, file)
        val mimeType = when (file.extension.lowercase()) {
            "wav" -> "audio/wav"
            "m4a" -> "audio/mp4"
            "pcm" -> "audio/wav"
            "txt" -> "text/plain"
            "json" -> "application/json"
            else -> "*/*"
        }
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, mimeType)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Открыть ${file.name}"))
    }.onFailure {
        showGoldToast(context, "Не удалось открыть файл", android.widget.Toast.LENGTH_SHORT)
    }
}

private fun shareFile(context: android.content.Context, file: File) {
    runCatching {
        val uri = FileStorage.shareUri(context, file)
        val mimeType = when (file.extension.lowercase()) {
            "wav" -> "audio/wav"
            "m4a" -> "audio/mp4"
            "pcm" -> "audio/wav"
            "txt" -> "text/plain"
            "json" -> "application/json"
            else -> "*/*"
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Поделиться ${file.name}"))
    }.onFailure {
        showGoldToast(context, "Не удалось поделиться файлом", android.widget.Toast.LENGTH_SHORT)
    }
}

private fun formatFileSize(bytes: Long): String = when {
    bytes >= 1_000_000 -> "%.1f МБ".format(bytes / 1_000_000.0)
    bytes >= 1_000 -> "%.0f КБ".format(bytes / 1000.0)
    else -> "$bytes Б"
}
