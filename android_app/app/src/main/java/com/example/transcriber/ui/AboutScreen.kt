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
 * Пункт 6 ТЗ: Экран «О приложении».
 * Информация о разработчике (ТОО «Aidi-labs»), модели GigaAM Multilingual от Sber
 * и юридический дисклеймер согласно лицензии MIT.
 */
@Composable
fun AboutScreen(onBack: () -> Unit) {
    val c = MaterialTheme.colorScheme
    Column(
        Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState()).padding(18.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, "Назад", tint = c.onSurface) }
            Text("О приложении", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.padding(start = 8.dp))
        }

        Spacer(Modifier.height(24.dp))

        // Логотип / иконка
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = c.primaryContainer,
                modifier = Modifier.size(96.dp)
            ) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("QT", fontSize = 36.sp, fontWeight = FontWeight.Bold, color = c.onPrimaryContainer)
                }
            }
        }

        Spacer(Modifier.height(16.dp))
        Text("QazTriber", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = c.onSurface,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp))
        Text("Офлайн-распознавание речи", fontSize = 14.sp, color = c.onSurfaceVariant,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp))
        Text("Версия 2.0", fontSize = 12.sp, color = c.onSurfaceVariant,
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
        AboutSectionCard("Используемая модель") {
            Text("GigaAM Multilingual", fontWeight = FontWeight.SemiBold, color = c.onSurface, fontSize = 14.sp)
            Spacer(Modifier.height(4.dp))
            Text(
                "Приложение использует open-source модель GigaAM Multilingual от Sber " +
                "(Сбер) для распознавания речи. Модель поддерживает русский, казахский " +
                "и другие языки, работает полностью локально на устройстве без передачи " +
                "данных на внешние серверы. Модели сконвертированы в формат ONNX с " +
                "INT8-квантованием для эффективного выполнения через ONNX Runtime.",
                color = c.onSurfaceVariant, fontSize = 13.sp, lineHeight = 19.sp
            )
        }

        Spacer(Modifier.height(12.dp))

        // Раздел: Лицензия
        AboutSectionCard("Лицензия и благодарности") {
            Text("MIT License", fontWeight = FontWeight.SemiBold, color = c.onSurface, fontSize = 14.sp)
            Spacer(Modifier.height(4.dp))
            Text(
                "Модель GigaAM Multilingual распространяется по лицензии MIT.\n\n" +
                "Copyright (c) Sber AI.\n\n" +
                "Permission is hereby granted, free of charge, to any person obtaining a copy " +
                "of this software and associated documentation files (the \"Software\"), to deal " +
                "in the Software without restriction, including without limitation the rights " +
                "to use, copy, modify, merge, publish, distribute, sublicense, and/or sell " +
                "copies of the Software, and to permit persons to whom the Software is " +
                "furnished to do so, subject to the following conditions:\n\n" +
                "The above copyright notice and this permission notice shall be included in all " +
                "copies or substantial portions of the Software.\n\n" +
                "THE SOFTWARE IS PROVIDED \"AS IS\", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR " +
                "IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY, " +
                "FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE " +
                "AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER " +
                "LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM, " +
                "OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE " +
                "SOFTWARE.",
                color = c.onSurfaceVariant, fontSize = 11.sp, lineHeight = 16.sp
            )
        }

        Spacer(Modifier.height(16.dp))

        // Технологии
        AboutSectionCard("Использованные технологии") {
            TechItem("Kotlin + Jetpack Compose", "UI-фреймворк и язык разработки")
            TechItem("ONNX Runtime", "Локальный инференс моделей ИИ")
            TechItem("GigaAM Multilingual (Sber)", "Модель распознавания речи, MIT")
            TechItem("Firebase Auth", "Аутентификация пользователей")
            TechItem("Room + WorkManager", "Хранение данных и фоновые задачи")
        }

        Spacer(Modifier.height(24.dp))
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
