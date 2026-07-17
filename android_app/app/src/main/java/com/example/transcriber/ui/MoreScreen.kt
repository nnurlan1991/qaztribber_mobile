package com.example.transcriber.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.filled.Compress
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun MoreScreen(
    onBack: () -> Unit,
    onOpenAbout: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenHistory: () -> Unit
) {
    val c = MaterialTheme.colorScheme
    Column(
        modifier = Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState())
    ) {
        QazTopBar(title = com.example.transcriber.ui.t("nav_more"), onBack = onBack)
        Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            QazSectionHeader(icon = Icons.Default.Delete, title = com.example.transcriber.ui.t("more_storage"))
            MoreCard(Icons.Default.Delete, com.example.transcriber.ui.t("more_clean_tracks"), com.example.transcriber.ui.t("more_clean_tracks_desc"), onClick = { })
            Spacer(Modifier.height(8.dp))
            MoreCard(Icons.Default.Compress, com.example.transcriber.ui.t("more_optimize"), com.example.transcriber.ui.t("more_optimize_desc"), onClick = { })

            Spacer(Modifier.height(24.dp))
            QazSectionHeader(icon = Icons.Default.Info, title = com.example.transcriber.ui.t("more_info"))
            MoreCard(Icons.Default.Info, com.example.transcriber.ui.t("more_about"), com.example.transcriber.ui.t("more_about_desc"), onClick = onOpenAbout)
            Spacer(Modifier.height(8.dp))
            MoreCard(Icons.Default.Notifications, com.example.transcriber.ui.t("more_updates"), com.example.transcriber.ui.t("more_updates_desc"), onClick = { })

            Spacer(Modifier.height(24.dp))
        }
        Spacer(Modifier.weight(1f))
        QazBottomBar(active = HomeNav.More, onHistory = onOpenHistory, onMore = { }, onSettings = onOpenSettings)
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
