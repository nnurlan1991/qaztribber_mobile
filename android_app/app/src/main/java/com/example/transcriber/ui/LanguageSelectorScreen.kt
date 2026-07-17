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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun LanguageSelectorScreen(
    onSelected: (AppLanguage) -> Unit
) {
    val c = MaterialTheme.colorScheme
    Column(
        Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(80.dp))
        QazLogo(size = 72.dp)
        Spacer(Modifier.height(20.dp))
        Text("Qaztribber", style = MaterialTheme.typography.headlineMedium, color = c.primary, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Text("Тілді таңдаңыз · Выберите язык", color = c.onSurfaceVariant, fontSize = 14.sp)
        Spacer(Modifier.height(40.dp))

        AppLanguage.entries.forEach { lang ->
            LanguageOption(
                nativeName = lang.nativeName,
                subtitle = when (lang) {
                    AppLanguage.RU -> "Русский язык интерфейса"
                    AppLanguage.KK -> "Қазақша интерфейс тілі"
                },
                onClick = { onSelected(lang) }
            )
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun LanguageOption(nativeName: String, subtitle: String, onClick: () -> Unit) {
    val c = MaterialTheme.colorScheme
    QazGlassCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick
    ) {
        Row(
            Modifier.padding(18.dp).fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(shape = CircleShape, color = c.primary.copy(alpha = 0.1f)) {
                Text(
                    nativeName.take(2),
                    color = c.primary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    modifier = Modifier.padding(10.dp)
                )
            }
            Spacer(Modifier.size(14.dp))
            Column(Modifier.weight(1f)) {
                Text(nativeName, color = c.onSurface, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                Text(subtitle, color = c.onSurfaceVariant, fontSize = 12.sp, modifier = Modifier.padding(top = 2.dp))
            }
            Surface(shape = CircleShape, color = c.primary.copy(alpha = 0.1f)) {
                Icon(Icons.Default.Check, null, tint = c.primary, modifier = Modifier.padding(6.dp).size(18.dp))
            }
        }
    }
}
