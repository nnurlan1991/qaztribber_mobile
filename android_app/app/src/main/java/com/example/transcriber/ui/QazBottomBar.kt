package com.example.transcriber.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

enum class HomeNav { Record, History, More, Settings }

@Composable
fun QazBottomBar(
    active: HomeNav,
    onRecord: () -> Unit = {},
    onHistory: () -> Unit,
    onMore: () -> Unit = {},
    onSettings: () -> Unit
) {
    val c = MaterialTheme.colorScheme
    Surface(
        color = c.surface.copy(alpha = 0.92f),
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        shadowElevation = 8.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            NavItem(HomeNav.Record, com.example.transcriber.ui.t("nav_record"), Icons.Default.Mic, active, onRecord)
            NavItem(HomeNav.History, com.example.transcriber.ui.t("nav_history"), Icons.Default.History, active, onHistory)
            NavItem(HomeNav.More, com.example.transcriber.ui.t("nav_more"), Icons.Default.Menu, active, onMore)
            NavItem(HomeNav.Settings, com.example.transcriber.ui.t("nav_settings"), Icons.Default.Settings, active, onSettings)
        }
    }
}

@Composable
private fun NavItem(
    destination: HomeNav,
    label: String,
    icon: ImageVector,
    active: HomeNav,
    onClick: () -> Unit
) {
    val c = MaterialTheme.colorScheme
    val selected = active == destination
    val scale by animateFloatAsState(if (selected) 1f else 0.92f, label = "navScale")
    Column(
        modifier = Modifier
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 4.dp)
            .scale(scale),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = if (selected) c.primaryContainer.copy(alpha = 0.5f) else Color.Transparent
        ) {
            Icon(
                icon,
                label,
                tint = if (selected) c.primary else c.onSurfaceVariant,
                modifier = Modifier.padding(8.dp).size(22.dp)
            )
        }
        Text(
            label,
            color = if (selected) c.primary else c.onSurfaceVariant,
            fontSize = 10.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
        )
    }
}

private val Color = androidx.compose.ui.graphics.Color
