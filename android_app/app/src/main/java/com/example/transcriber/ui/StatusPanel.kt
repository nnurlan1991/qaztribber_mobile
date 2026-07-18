package com.example.transcriber.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.transcriber.TranscriptionStatus

/**
 * Единая строка состояния транскрибации (задача 5).
 *
 * Показывает текущий этап обработки даже при записи с микрофона:
 * запись → буферизация → отправка → транскрибация → сохранение → завершено/ошибка.
 *
 * Анимированно появляется/исчезает в зависимости от [visible].
 */
@Composable
fun StatusPanel(
    status: TranscriptionStatus,
    message: String?,
    progressCurrent: Int,
    progressTotal: Int,
    visible: Boolean,
    onStop: (() -> Unit)? = null,
    onClick: (() -> Unit)? = null
) {
    AnimatedVisibility(visible = visible, enter = fadeIn(), exit = fadeOut()) {
        val c = MaterialTheme.colorScheme
        val color = statusColor(status, c)
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = c.surface,
            border = androidx.compose.foundation.BorderStroke(1.dp, color.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth().then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)
        ) {
            Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatusIcon(status, color)
                    Column(Modifier.weight(1f)) {
                        Text(
                            status.label,
                            color = c.onSurface,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp
                        )
                        if (!message.isNullOrEmpty()) {
                            Text(
                                message,
                                color = c.onSurfaceVariant,
                                fontSize = 12.sp,
                                maxLines = 1
                            )
                        }
                    }
                    if (status in TranscriptionStatus.ACTIVE_SET && onStop != null) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = color,
                            modifier = Modifier.clip(RoundedCornerShape(10.dp)).clickable { onStop() }
                        ) {
                            Row(
                                Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Stop, "Остановить", tint = c.onPrimary, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Стоп", color = c.onPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
                if (status == TranscriptionStatus.TRANSCRIBING && progressTotal > 0) {
                    Spacer(Modifier.height(8.dp))
                    val progress = (progressCurrent.toFloat() / progressTotal).coerceIn(0f, 1f)
                    LinearProgressIndicator(
                        progress = progress,
                        modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)),
                        color = color,
                        trackColor = color.copy(alpha = 0.15f)
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "$progressCurrent / $progressTotal фрагментов",
                        color = c.onSurfaceVariant,
                        fontSize = 11.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun StatusIcon(status: TranscriptionStatus, color: Color) {
    when (status) {
        TranscriptionStatus.RECORDING -> PulsingDot(color)
        TranscriptionStatus.COMPLETED ->
            Box(Modifier.size(20.dp).clip(CircleShape).background(color.copy(alpha = 0.15f)), contentAlignment = Alignment.Center) {
                Icon(Icons.Default.Check, null, tint = color, modifier = Modifier.size(16.dp))
            }
        TranscriptionStatus.ERROR, TranscriptionStatus.INTERRUPTED ->
            Box(Modifier.size(20.dp).clip(CircleShape).background(color.copy(alpha = 0.15f)), contentAlignment = Alignment.Center) {
                Icon(Icons.Default.Error, null, tint = color, modifier = Modifier.size(16.dp))
            }
        TranscriptionStatus.SAVING ->
            Box(Modifier.size(20.dp).clip(CircleShape).background(color.copy(alpha = 0.15f)), contentAlignment = Alignment.Center) {
                Icon(Icons.Default.Save, null, tint = color, modifier = Modifier.size(14.dp))
            }
        TranscriptionStatus.SENDING ->
            Box(Modifier.size(20.dp).clip(CircleShape).background(color.copy(alpha = 0.15f)), contentAlignment = Alignment.Center) {
                Icon(Icons.Default.Send, null, tint = color, modifier = Modifier.size(14.dp))
            }
        else -> CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = color)
    }
}

@Composable
private fun PulsingDot(color: Color) {
    val infiniteTransition = androidx.compose.animation.core.rememberInfiniteTransition(label = "pulse")
    val scale by androidx.compose.animation.core.animateFloatAsState(
        targetValue = 1f,
        animationSpec = androidx.compose.animation.core.infiniteRepeatable(
            animation = androidx.compose.animation.core.tween(800, easing = androidx.compose.animation.core.EaseInOutQuad),
            repeatMode = androidx.compose.animation.core.RepeatMode.Reverse
        ),
        label = "scale"
    )
    val size = (14f * scale.coerceIn(0.7f, 1f)).dp
    Box(Modifier.size(20.dp), contentAlignment = Alignment.Center) {
        Box(Modifier.size(size).clip(CircleShape).background(color))
    }
}

private fun statusColor(status: TranscriptionStatus, c: androidx.compose.material3.ColorScheme): Color = when (status) {
    TranscriptionStatus.RECORDING -> Color(0xFFFF5F4D)
    TranscriptionStatus.COMPLETED -> Color(0xFF2E7D32)
    TranscriptionStatus.ERROR, TranscriptionStatus.INTERRUPTED -> Color(0xFFC62828)
    TranscriptionStatus.SAVING -> Color(0xFF6A1B9A)
    TranscriptionStatus.SENDING -> Color(0xFF1565C0)
    else -> c.primary
}

@Suppress("unused")
private fun keepImports() { Icons.Default.GraphicEq }

/**
 * Развёрнутая карточка статуса — открывается по клику на StatusPanel.
 * Содержит кнопку «Стоп» для остановки транскрибации.
 */
@Composable
fun StatusDetailDialog(
    status: TranscriptionStatus,
    message: String?,
    progressCurrent: Int,
    progressTotal: Int,
    onDismiss: () -> Unit,
    onStop: (() -> Unit)? = null
) {
    val c = MaterialTheme.colorScheme
    val color = statusColor(status, c)
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {},
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                StatusIcon(status, color)
                Spacer(Modifier.width(10.dp))
                Text(status.label, fontWeight = FontWeight.Bold, color = c.onSurface)
            }
        },
        text = {
            Column {
                if (!message.isNullOrEmpty()) {
                    Text(message, color = c.onSurfaceVariant, fontSize = 13.sp)
                    Spacer(Modifier.height(8.dp))
                }
                if (status == TranscriptionStatus.TRANSCRIBING && progressTotal > 0) {
                    val progress = (progressCurrent.toFloat() / progressTotal).coerceIn(0f, 1f)
                    LinearProgressIndicator(
                        progress = progress,
                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                        color = color,
                        trackColor = color.copy(alpha = 0.15f)
                    )
                    Spacer(Modifier.height(6.dp))
                    Text("$progressCurrent / $progressTotal фрагментов", color = c.onSurfaceVariant, fontSize = 12.sp)
                    Spacer(Modifier.height(12.dp))
                }
                if (status in TranscriptionStatus.ACTIVE_SET && onStop != null) {
                    androidx.compose.material3.Button(
                        onClick = { onStop(); onDismiss() },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = color)
                    ) {
                        Icon(Icons.Default.Stop, null, tint = c.onPrimary, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Стоп", color = c.onPrimary, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    )
}
