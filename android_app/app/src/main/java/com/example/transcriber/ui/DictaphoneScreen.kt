package com.example.transcriber.ui

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import com.example.transcriber.DictaphoneScanner
import com.example.transcriber.TranscriberApp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun DictaphoneScreen(
    onPick: (Uri) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var recordings by remember { mutableStateOf<List<DictaphoneScanner.RecordingEntry>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }

    // Сохранённая папка диктофона в SharedPreferences — запоминается навсегда
    val prefs = remember { context.getSharedPreferences("qaztribber_settings", android.content.Context.MODE_PRIVATE) }
    var safTreeUri by remember {
        mutableStateOf<Uri?>(prefs.getString("dictaphone_folder_uri", null)?.let { runCatching { Uri.parse(it) }.getOrNull() })
    }
    // Человекочитаемое имя выбранной папки
    var folderName by remember { mutableStateOf<String?>(null) }

    fun updateFolderName(uri: Uri?) {
        folderName = uri?.lastPathSegment?.let { seg ->
            // lastPathSegment для tree URI выглядит как "primary:Music/VoiceRecorder"
            seg.substringAfterLast(':').ifBlank { seg }
        }
    }

    val pickTree = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) {
            // Сохраняем разрешения на дерево (чтобы читать файлы после перезапуска).
            try {
                val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION
                context.contentResolver.takePersistableUriPermission(uri, flags)
            } catch (_: SecurityException) { }
            // Сохраняем URI в prefs — запоминаем навсегда
            prefs.edit().putString("dictaphone_folder_uri", uri.toString()).apply()
            safTreeUri = uri
            updateFolderName(uri)
            isLoading = true
            scope.launch { refreshAsync(context, safTreeUri) { recordings = it; isLoading = false } }
        }
    }

    // Загружаем имя папки при первом открытии
    LaunchedEffect(safTreeUri) {
        updateFolderName(safTreeUri)
    }

    LaunchedEffect(Unit) {
        refreshAsync(context, safTreeUri) { recordings = it; isLoading = false }
    }

    val c = MaterialTheme.colorScheme
    Column(Modifier.fillMaxSize().statusBarsPadding().padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, "Назад", tint = c.onSurface) }
            Text("Записи диктофона", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.padding(start = 8.dp))
            Spacer(Modifier.weight(1f))
            IconButton(onClick = {
                isLoading = true
                scope.launch { refreshAsync(context, safTreeUri) { recordings = it; isLoading = false } }
            }) { Icon(Icons.Default.Refresh, "Обновить", tint = c.onSurface) }
        }
        Spacer(Modifier.height(8.dp))

        // Карточка текущей папки + кнопка выбора/смены
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = c.surface),
            shape = RoundedCornerShape(14.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            Row(
                Modifier.padding(14.dp).fillMaxWidth().clickable { pickTree.launch(null) },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.Folder, null, tint = c.primary, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        if (safTreeUri != null) "Папка диктофона" else "Папка не выбрана",
                        fontWeight = FontWeight.SemiBold, color = c.onSurface, fontSize = 14.sp
                    )
                    if (folderName != null) {
                        Text(folderName!!, color = c.onSurfaceVariant, fontSize = 12.sp,
                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                    } else {
                        Text("Нажмите, чтобы выбрать папку с записями", color = c.onSurfaceVariant, fontSize = 12.sp)
                    }
                }
                Spacer(Modifier.width(8.dp))
                Surface(shape = RoundedCornerShape(8.dp), color = c.primary.copy(alpha = 0.12f)) {
                    Text(
                        if (safTreeUri != null) "Изменить" else "Выбрать",
                        fontSize = 11.sp, fontWeight = FontWeight.Bold, color = c.primary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }
        }
        Spacer(Modifier.height(12.dp))

        when {
            isLoading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = c.primary)
            }
            safTreeUri == null && recordings.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.GraphicEq, null, tint = c.onSurfaceVariant, modifier = Modifier.size(56.dp))
                    Spacer(Modifier.height(12.dp))
                    Text("Выберите папку диктофона", color = c.onSurfaceVariant, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(4.dp))
                    Text("Папка сохранится для следующих запусков", color = c.onSurfaceVariant, fontSize = 13.sp)
                }
            }
            recordings.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.GraphicEq, null, tint = c.onSurfaceVariant, modifier = Modifier.size(56.dp))
                    Spacer(Modifier.height(12.dp))
                    Text("Записи не найдены", color = c.onSurfaceVariant, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(4.dp))
                    Text("Проверьте содержимое выбранной папки", color = c.onSurfaceVariant, fontSize = 13.sp)
                }
            }
            else -> LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(recordings, key = { it.uri.toString() }) { entry ->
                    RecordingCard(entry) { onPick(entry.uri) }
                }
            }
        }
    }
}

@Composable
private fun RecordingCard(entry: DictaphoneScanner.RecordingEntry, onClick: () -> Unit) {
    val c = MaterialTheme.colorScheme
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = c.surface),
        shape = RoundedCornerShape(18.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Surface(shape = CircleShape, color = c.primary.copy(alpha = 0.12f)) {
                Icon(Icons.Default.GraphicEq, null, tint = c.primary, modifier = Modifier.size(22.dp).padding(4.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    entry.displayName,
                    fontWeight = FontWeight.SemiBold, color = c.onSurface,
                    maxLines = 1, overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    buildString {
                        append(formatDate(entry.dateAddedSec * 1000))
                        if (entry.durationMs > 0) append(" · ${formatDurationMs(entry.durationMs)}")
                        append(" · ${formatSize(entry.sizeBytes)}")
                    },
                    color = c.onSurfaceVariant, fontSize = 12.sp
                )
            }
            Spacer(Modifier.width(8.dp))
            Surface(shape = RoundedCornerShape(8.dp), color = c.surfaceVariant) {
                Text(entry.source, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = c.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
            }
        }
    }
}

private suspend fun refreshAsync(
    context: android.content.Context,
    safTreeUri: Uri?,
    onResult: (List<DictaphoneScanner.RecordingEntry>) -> Unit
) = withContext(Dispatchers.IO) {
    val list = DictaphoneScanner.scanAll(context, safTreeUri)
    onResult(list)
}

private fun formatDate(ts: Long): String =
    SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault()).format(Date(ts))

private fun formatDurationMs(ms: Long): String {
    val s = ms / 1000
    return if (s >= 3600) "%d:%02d:%02d".format(s / 3600, (s / 60) % 60, s % 60)
    else "%d:%02d".format(s / 60, s % 60)
}

private fun formatSize(bytes: Long): String = when {
    bytes >= 1_000_000 -> "%.1f МБ".format(bytes / 1_000_000.0)
    bytes >= 1_000 -> "%d КБ".format(bytes / 1000)
    else -> "$bytes Б"
}

@Suppress("unused")
private fun keepAppImport() { TranscriberApp.get() }
