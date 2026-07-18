package com.example.transcriber.ui

import android.widget.Toast
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.transcriber.FileStorage

@Composable
fun MoreScreen(
    onBack: () -> Unit,
    onOpenAbout: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenRecord: () -> Unit = {}
) {
    val c = MaterialTheme.colorScheme
    val context = LocalContext.current
    var showCleanAudioDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxSize().statusBarsPadding()
    ) {
        QazTopBar(title = com.example.transcriber.ui.t("nav_more"), onBack = onBack)
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            QazSectionHeader(icon = Icons.Default.Delete, title = com.example.transcriber.ui.t("more_storage"))
            MoreCard(Icons.Default.Delete, com.example.transcriber.ui.t("more_clean_tracks"), com.example.transcriber.ui.t("more_clean_tracks_desc")) {
                showCleanAudioDialog = true
            }

            Spacer(Modifier.height(24.dp))
            QazSectionHeader(icon = Icons.Default.Info, title = com.example.transcriber.ui.t("more_info"))
            MoreCard(Icons.Default.Info, com.example.transcriber.ui.t("more_about"), com.example.transcriber.ui.t("more_about_desc"), onClick = onOpenAbout)
            Spacer(Modifier.height(8.dp))
            MoreCard(Icons.Default.Notifications, com.example.transcriber.ui.t("more_updates"), com.example.transcriber.ui.t("more_updates_desc"), onClick = { })
        }
        QazBottomBar(active = HomeNav.More, onRecord = onOpenRecord, onHistory = onOpenHistory, onMore = { }, onSettings = onOpenSettings)
    }

    if (showCleanAudioDialog) {
        AlertDialog(
            onDismissRequest = { showCleanAudioDialog = false },
            title = { Text(com.example.transcriber.ui.t("settings_delete_all_audio")) },
            text = { Text(com.example.transcriber.ui.t("settings_delete_all_audio_text")) },
            confirmButton = {
                TextButton(onClick = {
                    showCleanAudioDialog = false
                    val count = FileStorage.deleteAllAudio(context)
                    showGoldToast(context, "Удалено файлов: $count", Toast.LENGTH_SHORT)
                }) { Text(com.example.transcriber.ui.t("delete"), color = c.error) }
            },
            dismissButton = {
                TextButton(onClick = { showCleanAudioDialog = false }) { Text(com.example.transcriber.ui.t("cancel")) }
            }
        )
    }
}

@Composable
private fun MoreCard(icon: ImageVector, title: String, subtitle: String, onClick: () -> Unit) {
    val c = MaterialTheme.colorScheme
    QazGlassCard(modifier = Modifier.fillMaxWidth(), onClick = onClick) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Surface(shape = RoundedCornerShape(10.dp), color = c.primary.copy(alpha = 0.08f)) {
                Icon(icon, null, tint = c.primary, modifier = Modifier.padding(10.dp).size(24.dp))
            }
            Spacer(Modifier.size(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, color = c.onSurface, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                Text(subtitle, color = c.onSurfaceVariant, fontSize = 12.sp, modifier = Modifier.padding(top = 2.dp))
            }
            Icon(
                Icons.Default.ChevronRight,
                null,
                tint = c.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
