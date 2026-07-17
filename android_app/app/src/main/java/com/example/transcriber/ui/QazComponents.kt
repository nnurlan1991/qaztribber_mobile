package com.example.transcriber.ui

import androidx.compose.animation.core.EaseInOutQuad
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Stitch gold shimmer → shadow gradient used for metallic surfaces. */
val GoldBrush = Brush.linearGradient(listOf(Color(0xFFE6CA65), Color(0xFF996515)))
val GoldButtonBrush = Brush.linearGradient(
    listOf(Color(0xFFFEE179), Color(0xFFE6CA65), Color(0xFF715D00))
)

/** Glass card: translucent surface with subtle gold border — matches Stitch dark theme. */
@Composable
fun QazGlassCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val c = MaterialTheme.colorScheme
    val isDark = c.background.luminance() < 0.5f
    val cardColor = if (isDark) c.surface.copy(alpha = 0.4f) else c.surface.copy(alpha = 0.85f)
    val borderColor = if (isDark) c.primary.copy(alpha = 0.1f) else c.primary.copy(alpha = 0.08f)
    val m = if (onClick != null) modifier.clickable(onClick = onClick) else modifier
    Surface(
        modifier = m,
        shape = RoundedCornerShape(12.dp),
        color = cardColor,
        border = BorderStroke(1.dp, borderColor)
    ) { content() }
}

/** Luxury card from Stitch light theme: warm off-white with gold tint border. */
@Composable
fun QazLuxuryCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val c = MaterialTheme.colorScheme
    val isDark = c.background.luminance() < 0.5f
    val bg = if (isDark) c.surfaceVariant.copy(alpha = 0.5f) else Color(0xFFF5F3F1)
    val m = if (onClick != null) modifier.clickable(onClick = onClick) else modifier
    Surface(
        modifier = m,
        shape = RoundedCornerShape(12.dp),
        color = bg,
        border = BorderStroke(1.dp, c.primary.copy(alpha = 0.1f))
    ) { content() }
}

/** Section header: uppercase label with leading icon, matching Stitch `label-sm` style. */
@Composable
fun QazSectionHeader(
    icon: ImageVector? = null,
    title: String,
    modifier: Modifier = Modifier
) {
    val c = MaterialTheme.colorScheme
    Row(modifier = modifier.padding(bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        if (icon != null) {
            Icon(icon, null, tint = c.primary, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(
            title.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = c.onSurfaceVariant,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 1.5.sp
        )
    }
}

/** Gold gradient button with 3D shadow effect — matches Stitch `gold-button-3d`. */
@Composable
fun QazGoldButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null
) {
    val c = MaterialTheme.colorScheme
    val scale by animateFloatAsState(if (enabled) 1f else 0.95f, label = "goldBtn")
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .scale(scale),
        shape = RoundedCornerShape(12.dp),
        color = Color.Transparent,
        shadowElevation = if (enabled) 8.dp else 0.dp
    ) {
        Box(
            Modifier.background(GoldButtonBrush),
            contentAlignment = Alignment.Center
        ) {
            Row(
                Modifier.padding(horizontal = 24.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                if (icon != null) {
                    Icon(icon, null, tint = Color(0xFF221B00), modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                }
                Text(
                    text,
                    color = Color(0xFF221B00),
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    letterSpacing = 0.5.sp
                )
            }
        }
    }
}

/** Outlined button with gold border — secondary action style. */
@Composable
fun QazOutlinedButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null
) {
    val c = MaterialTheme.colorScheme
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(enabled = enabled, onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = Color.Transparent,
        border = BorderStroke(1.dp, c.primary.copy(alpha = 0.3f))
    ) {
        Row(
            Modifier.padding(horizontal = 24.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(icon, null, tint = c.primary, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
            }
            Text(text, color = c.primary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
        }
    }
}

/** Language selector pills: KZ / RU / KZ+RU — matches Stitch Home. */
@Composable
fun QazLanguageSelector(
    selected: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val c = MaterialTheme.colorScheme
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(28.dp),
        color = c.surfaceVariant.copy(alpha = 0.5f),
        border = BorderStroke(1.dp, c.outlineVariant.copy(alpha = 0.2f))
    ) {
        Row(Modifier.padding(6.dp)) {
            listOf("KZ" to "kz", "RU" to "ru", "KZ+RU" to "mixed").forEach { (label, value) ->
                val isActive = selected == value
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .clickable { onSelect(value) },
                    shape = RoundedCornerShape(20.dp),
                    color = if (isActive) c.primaryContainer else Color.Transparent
                ) {
                    Text(
                        label,
                        color = if (isActive) c.onPrimaryContainer else c.onSurfaceVariant,
                        fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
            }
        }
    }
}

/** Top app bar: logo + wordmark + trailing actions — matches Stitch header. */
@Composable
fun QazTopBar(
    title: String = "Qaztribber",
    onBack: (() -> Unit)? = null,
    actions: @Composable () -> Unit = {}
) {
    val c = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = c.surface.copy(alpha = 0.85f),
        shadowElevation = 2.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (onBack != null) {
                IconButton(onClick = onBack) {
                    Icon(Icons.Default.ArrowBack, "Назад", tint = c.onSurface)
                }
                Spacer(Modifier.width(8.dp))
            } else {
                QazLogo(size = 32.dp)
                Spacer(Modifier.width(10.dp))
            }
            Text(
                title,
                style = MaterialTheme.typography.titleLarge,
                color = c.primary,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                modifier = Modifier.weight(1f)
            )
            actions()
        }
    }
}

/** Gold gradient divider line — matches Stitch `divider-gradient`. */
@Composable
fun QazGoldDivider(modifier: Modifier = Modifier) {
    val c = MaterialTheme.colorScheme
    Box(
        modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(
                Brush.horizontalGradient(
                    listOf(Color.Transparent, c.primary.copy(alpha = 0.25f), Color.Transparent)
                )
            )
    )
}

/** Large centered gold record button with pulsing halo — matches Stitch Home centerpiece. */
@Composable
fun QazGoldRecordButton(
    isRecording: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = MaterialTheme.colorScheme
    val pulse by animateFloatAsState(
        targetValue = if (isRecording) 1.2f else 1f,
        animationSpec = infiniteRepeatable(tween(1200, easing = EaseInOutQuad), RepeatMode.Reverse),
        label = "halo"
    )
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        // Pulsing halo
        Box(
            Modifier
                .size(160.dp)
                .scale(if (isRecording) pulse else 1f)
                .clip(CircleShape)
                .background(c.primaryContainer.copy(alpha = if (isRecording) 0.15f else 0.08f))
                .blur(8.dp)
        )
        // Gold button
        Surface(
            modifier = Modifier
                .size(96.dp)
                .clip(CircleShape)
                .clickable(enabled = enabled, onClick = onClick),
            shape = CircleShape,
            color = Color.Transparent,
            shadowElevation = if (enabled) 12.dp else 0.dp
        ) {
            Box(
                Modifier
                    .background(GoldBrush)
                    .border(1.dp, Color.White.copy(alpha = 0.2f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    if (isRecording) Icons.Default.Stop
                    else Icons.Default.Mic,
                    if (isRecording) "Остановить запись" else "Начать запись",
                    tint = Color(0xFF221B00),
                    modifier = Modifier.size(36.dp)
                )
            }
        }
    }
}

/** Helper: luminance check for dark/light detection. */
fun Color.luminance(): Float {
    val r = red; val g = green; val b = blue
    return 0.299f * r + 0.587f * g + 0.114f * b
}

/**
 * Диалог переименования сессии. Поле предзаполнено текущим именем;
 * пустой ввод → сброс к нумерации по умолчанию.
 */
@Composable
fun RenameSessionDialog(
    initialName: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val c = MaterialTheme.colorScheme
    var name by remember { mutableStateOf(initialName) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(t("session_rename"), fontWeight = FontWeight.Bold) },
        text = {
            Column {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(t("session_name_hint")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    t("session_name_empty_hint"),
                    color = c.onSurfaceVariant,
                    fontSize = 11.sp
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(name.trim()) }) {
                Text(t("session_save"), color = c.primary, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(t("cancel")) }
        }
    )
}
