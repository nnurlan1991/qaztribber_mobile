package com.example.transcriber.ui

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.HourglassEmpty
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Экран ожидания одобрения администратором.
 *
 * Показывается когда пользователь авторизован, но Firestore `users/{uid}.approved == false`.
 * В реальном времени слушает [AuthManager.approved] через addSnapshotListener:
 * как только администратор approve'ит в Telegram-боте или VPS admin panel,
 * StateFlow обновится и TranscriberRoot автоматически перейдёт к онбордингу/главному экрану.
 *
 * Кнопка «Выйти» возвращает на AuthScreen.
 */
@Composable
fun PendingApprovalScreen(
    email: String,
    onSignOut: () -> Unit
) {
    val c = MaterialTheme.colorScheme

    // Лёгкая пульсация иконки — визуальный сигнал «ждём».
    val infinite = rememberInfiniteTransition(label = "pendingPulse")
    val pulse by infinite.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseScale"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        QazLogo(size = 64.dp)
        Spacer(Modifier.height(20.dp))

        Surface(
            shape = CircleShape,
            color = c.primary.copy(alpha = 0.12f),
            modifier = Modifier
                .size(96.dp)
                .scale(pulse)
        ) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Icon(
                    Icons.Default.HourglassEmpty,
                    contentDescription = null,
                    tint = c.primary,
                    modifier = Modifier.size(48.dp)
                )
            }
        }

        Spacer(Modifier.height(24.dp))
        Text(
            t("auth_pending_title"),
            style = MaterialTheme.typography.headlineSmall,
            color = c.onSurface,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )

        Spacer(Modifier.height(10.dp))
        Text(
            t("auth_pending_desc"),
            color = c.onSurfaceVariant,
            fontSize = 13.sp,
            lineHeight = 19.sp,
            textAlign = TextAlign.Center
        )

        if (email.isNotBlank()) {
            Spacer(Modifier.height(12.dp))
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = c.surfaceVariant.copy(alpha = 0.5f)
            ) {
                Text(
                    email,
                    color = c.onSurface,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                )
            }
        }

        Spacer(Modifier.height(32.dp))

        QazOutlinedButton(
            text = t("auth_pending_signout"),
            onClick = onSignOut,
            icon = Icons.Default.Logout,
            modifier = Modifier.fillMaxWidth()
        )
    }
}
