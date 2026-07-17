package com.example.transcriber.ui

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Экран «О приложении» с информацией о локальной работе и конфиденциальности.
 */
@Composable
fun AboutScreen(onBack: () -> Unit) {
    val c = MaterialTheme.colorScheme
    Column(
        Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState())
    ) {
        QazTopBar(title = com.example.transcriber.ui.t("about_title"), onBack = onBack)
        Column(Modifier.padding(horizontal = 18.dp, vertical = 8.dp)) {
        Spacer(Modifier.height(16.dp))

        // Логотип / иконка
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            QazLogo(size = 96.dp)
        }

        Spacer(Modifier.height(16.dp))
        Text("QazTriber", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = c.onSurface,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp))
        Text(com.example.transcriber.ui.t("about_subtitle"), fontSize = 14.sp, color = c.onSurfaceVariant,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp))
        Text(com.example.transcriber.ui.t("about_version"), fontSize = 12.sp, color = c.onSurfaceVariant,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp))

        Spacer(Modifier.height(24.dp))

        // Раздел: Разработчик
        AboutSectionCard("Разработчик") {
            Text("ТОО «Aidi-labs»", fontWeight = FontWeight.SemiBold, color = c.onSurface, fontSize = 14.sp)
            Spacer(Modifier.height(4.dp))
            Text(
                "Приложение разработано компанией ТОО «Aidi-labs» для высокоточного " +
                "офлайн-распознавания речи и транскрибации аудиозаписей на русском, " +
                "казахском и других языках.",
                color = c.onSurfaceVariant, fontSize = 13.sp, lineHeight = 19.sp
            )
        }

        Spacer(Modifier.height(12.dp))

        // Раздел: Технология
        AboutSectionCard("Распознавание речи") {
            Text("Локальная обработка", fontWeight = FontWeight.SemiBold, color = c.onSurface, fontSize = 14.sp)
            Spacer(Modifier.height(4.dp))
            Text(
                "Речь обрабатывается на устройстве без передачи аудио на внешние серверы. " +
                "Доступны русский, казахский и смешанная речь.",
                color = c.onSurfaceVariant, fontSize = 13.sp, lineHeight = 19.sp
            )
        }

        Spacer(Modifier.height(12.dp))

        // Технологии
        AboutSectionCard("Принципы приложения") {
            TechItem("Конфиденциальность", "Аудио и расшифровки остаются на вашем устройстве")
            TechItem("Работа офлайн", "После подготовки моделей интернет для распознавания не нужен")
            TechItem("Надёжность", "Записи и фоновые задачи восстанавливаются после перезапуска")
        }

        Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun AboutSectionCard(title: String, content: @Composable () -> Unit) {
    val c = MaterialTheme.colorScheme
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = c.surface),
        shape = RoundedCornerShape(20.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, c.onSurface.copy(alpha = 0.15f))
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(title, color = c.primary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            Spacer(Modifier.height(8.dp))
            content()
        }
    }
}

@Composable
private fun TechItem(name: String, desc: String) {
    val c = MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Text(name, fontWeight = FontWeight.SemiBold, color = c.onSurface, fontSize = 13.sp)
        Text(desc, color = c.onSurfaceVariant, fontSize = 12.sp)
    }
}
