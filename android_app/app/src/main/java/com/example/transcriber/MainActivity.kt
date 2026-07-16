package com.example.transcriber

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.EaseInOutQuad
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val SMALL_MODEL = "small"
private const val LARGE_MODEL = "large"
private const val LIGHT_THEME = "light"
private const val DARK_THEME = "dark"

private val Manrope = FontFamily(
    Font(R.font.manrope, weight = FontWeight.Normal),
    Font(R.font.manrope, weight = FontWeight.Medium),
    Font(R.font.manrope, weight = FontWeight.SemiBold),
    Font(R.font.manrope, weight = FontWeight.Bold),
    Font(R.font.manrope, weight = FontWeight.ExtraBold),
)

class MainActivity : ComponentActivity() {
    private lateinit var gigaEngine: GigaAMEngine
    private lateinit var melExtractor: MelSpectrogram

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        gigaEngine = GigaAMEngine(this)
        melExtractor = MelSpectrogram(this)
        melExtractor.loadFilters("mel_filters.json")

        setContent {
            TranscriberApp(
                gigaEngine = gigaEngine,
                melExtractor = melExtractor
            )
        }
    }

    override fun onDestroy() {
        if (RecordingController.isRecording) RecordingController.stop(this)
        gigaEngine.close()
        super.onDestroy()
    }
}

@Composable
private fun QaztribberTheme(theme: String, content: @Composable () -> Unit) {
    val colors = if (theme == DARK_THEME) darkColorScheme(
        primary = Color(0xFFC63848), onPrimary = Color(0xFFFFFFFF),
        background = Color(0xFF131315), surface = Color(0xFF201F21),
        surfaceVariant = Color(0xFF353437),
        inverseSurface = Color(0xFFE5E1E4), inverseOnSurface = Color(0xFF131315),
        onBackground = Color(0xFFE5E1E4), onSurface = Color(0xFFE5E1E4),
        onSurfaceVariant = Color(0xFFC9B5B8)
    ) else lightColorScheme(
        primary = Color(0xFFB90A5A), onPrimary = Color(0xFFFFFFFF),
        background = Color(0xFFF9F9FF), surface = Color(0xFFFFFFFF),
        surfaceVariant = Color(0xFFF0EBEF),
        inverseSurface = Color(0xFF2D3039), inverseOnSurface = Color(0xFFEEF0FC),
        onBackground = Color(0xFF181C23), onSurface = Color(0xFF181C23),
        onSurfaceVariant = Color(0xFF594046)
    )
    val typography = MaterialTheme.typography.run {
        copy(
            displaySmall = displaySmall.copy(fontFamily = Manrope, fontWeight = FontWeight.ExtraBold),
            headlineLarge = headlineLarge.copy(fontFamily = Manrope, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.5).sp),
            headlineMedium = headlineMedium.copy(fontFamily = Manrope, fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp),
            titleLarge = titleLarge.copy(fontFamily = Manrope, fontWeight = FontWeight.Bold),
            titleMedium = titleMedium.copy(fontFamily = Manrope, fontWeight = FontWeight.SemiBold),
            bodyLarge = bodyLarge.copy(fontFamily = Manrope, lineHeight = 24.sp),
            bodyMedium = bodyMedium.copy(fontFamily = Manrope, lineHeight = 20.sp),
            bodySmall = bodySmall.copy(fontFamily = Manrope),
            labelLarge = labelLarge.copy(fontFamily = Manrope, fontWeight = FontWeight.SemiBold, letterSpacing = 0.5.sp),
            labelMedium = labelMedium.copy(fontFamily = Manrope, letterSpacing = 0.5.sp),
            labelSmall = labelSmall.copy(fontFamily = Manrope, letterSpacing = 0.5.sp)
        )
    }
    MaterialTheme(colorScheme = colors, typography = typography, content = content)
}

@Composable
fun TranscriberApp(
    gigaEngine: GigaAMEngine,
    melExtractor: MelSpectrogram
) {
    val context = LocalContext.current
    val preferences = remember { context.getSharedPreferences("qaztribber_settings", Context.MODE_PRIVATE) }
    var selectedModel by rememberSaveable { mutableStateOf(preferences.getString("model", SMALL_MODEL) ?: SMALL_MODEL) }
    var selectedTheme by rememberSaveable { mutableStateOf(preferences.getString("theme", LIGHT_THEME) ?: LIGHT_THEME) }
    var selectedLanguage by rememberSaveable { mutableStateOf(preferences.getString("lang", "mixed") ?: "mixed") }
    var showSettings by rememberSaveable { mutableStateOf(false) }
    var showTextOverlay by rememberSaveable { mutableStateOf(false) }
    var modelStatus by rememberSaveable { mutableStateOf("Модель не загружена") }
    var isModelLoading by rememberSaveable { mutableStateOf(false) }
    var isModelLoaded by rememberSaveable { mutableStateOf(false) }
    var isRecording by rememberSaveable { mutableStateOf(false) }
    var isTranscribing by rememberSaveable { mutableStateOf(false) }
    var transcriptionResult by rememberSaveable { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    val amplitudes = remember { mutableStateListOf<Float>().apply { repeat(32) { add(0.08f) } } }

    var pendingFileUri by remember { mutableStateOf<Uri?>(null) }
    var pendingFileDuration by rememberSaveable { mutableStateOf(0L) }
    var estimatedMinutes by rememberSaveable { mutableStateOf(0) }
    var benchmarkRatio by rememberSaveable { mutableStateOf(0f) }

    fun updateAmplitude(value: Float) {
        if (amplitudes.isNotEmpty()) amplitudes.removeAt(0)
        amplitudes.add(value.coerceIn(0.06f, 1f))
    }

    fun loadModel(model: String = selectedModel) {
        isModelLoading = true
        isModelLoaded = false
        modelStatus = if (model == SMALL_MODEL) "Загрузка 220M…" else "Загрузка 600M…"
        scope.launch {
            val file = if (model == SMALL_MODEL) "small_model.onnx" else "large_model.onnx"
            android.util.Log.i("Qaztribber", "Loading model: $file (model=$model)")
            val result = withContext(Dispatchers.IO) { gigaEngine.loadModel(file, "vocab.json") }
            isModelLoading = false
            when (result) {
                is GigaAMEngine.ModelLoadResult.Success -> {
                    isModelLoaded = true
                    modelStatus = if (model == SMALL_MODEL) "220M готова" else "600M готова"
                    android.util.Log.i("Qaztribber", "Model loaded: ${result.bytes} bytes")
                    scope.launch(Dispatchers.Default) {
                        val dummy = FloatArray(16000)
                        val t0 = System.currentTimeMillis()
                        val spec = melExtractor.extractFeatures(dummy)
                        if (spec != null) gigaEngine.transcribe(spec.flatData, spec.seqLen)
                        val elapsed = (System.currentTimeMillis() - t0) / 1000f
                        benchmarkRatio = if (elapsed > 0f) elapsed else 1f
                        android.util.Log.i("Qaztribber", "Benchmark: ${elapsed}s per 1s audio (ratio=$benchmarkRatio)")
                    }
                }
                is GigaAMEngine.ModelLoadResult.Failure -> {
                    modelStatus = "Не удалось загрузить: ${result.message}"
                    android.util.Log.e("Qaztribber", "Model load failed: ${result.message}")
                }
            }
        }
    }

    fun finishRecording() {
        isRecording = false
        isTranscribing = true
        transcriptionResult = "Распознаём запись…"
        scope.launch {
            val audioData = RecordingController.stop(context)
            transcriptionResult = runInference(audioData, gigaEngine, melExtractor)
            isTranscribing = false
        }
    }

    fun startRecording() {
        if (!isModelLoaded || isTranscribing) return
        transcriptionResult = ""
        try {
            RecordingController.start(context, ::updateAmplitude) { finishRecording() }
            isRecording = true
        } catch (error: IllegalStateException) {
            transcriptionResult = "Не удалось начать запись: ${error.message}"
        }
    }

    val requestPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { grants ->
        val mic = grants[Manifest.permission.RECORD_AUDIO] == true
        val notif = grants[Manifest.permission.POST_NOTIFICATIONS] != false
        if (mic) startRecording()
        else Toast.makeText(context, "Разрешите доступ к микрофону для записи", Toast.LENGTH_SHORT).show()
    }

    val selectAudio = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null && isModelLoaded) {
            scope.launch {
                val info = withContext(Dispatchers.IO) { runCatching { AudioProcessor.inspectAudio(context, uri) } }
                if (info.isFailure) {
                    transcriptionResult = "Файл не принят: ${info.exceptionOrNull()?.message ?: "не удалось прочитать"}"
                    return@launch
                }
                val durationUs = info.getOrThrow().durationUs
                val durationSec = durationUs / 1_000_000L
                val ratio = if (benchmarkRatio > 0f) benchmarkRatio else 1f
                val estSec = (durationSec * ratio).toInt()
                pendingFileUri = uri
                pendingFileDuration = durationUs
                estimatedMinutes = (estSec / 60).coerceAtLeast(1)
                transcriptionResult = ""
            }
        }
    }

    fun startFileTranscription() {
        val uri = pendingFileUri ?: return
        pendingFileUri = null
        isTranscribing = true
        transcriptionResult = "Подготовка…"
        scope.launch {
            transcriptionResult = transcribeAudioFile(context, uri, gigaEngine, melExtractor) { current, total ->
                transcriptionResult = "Фрагмент $current из $total…"
            }
            isTranscribing = false
        }
    }

    fun cancelPendingFile() {
        pendingFileUri = null
        pendingFileDuration = 0L
        estimatedMinutes = 0
    }

    fun requestNewRecording() {
        val micGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        if (!micGranted) {
            requestPermission.launch(arrayOf(Manifest.permission.RECORD_AUDIO, Manifest.permission.POST_NOTIFICATIONS))
        } else {
            startRecording()
        }
    }

    QaztribberTheme(selectedTheme) {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            if (showSettings) {
                SettingsScreen(
                    selectedModel = selectedModel,
                    selectedTheme = selectedTheme,
                    modelStatus = modelStatus,
                    isModelLoaded = isModelLoaded,
                    onBack = { showSettings = false },
                    onThemeSelected = { theme ->
                        selectedTheme = theme
                        preferences.edit().putString("theme", theme).apply()
                    },
                    onModelSelected = { model ->
                        if (model != selectedModel) {
                            selectedModel = model
                            isModelLoaded = false
                            isModelLoading = true
                            modelStatus = if (model == SMALL_MODEL) "Загрузка 220M…" else "Загрузка 600M…"
                            preferences.edit().putString("model", model).apply()
                            showSettings = false
                            loadModel(model)
                        }
                    },
                    onOpenLink = { url ->
                        val intent = android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(url))
                        context.startActivity(intent)
                    }
                )
            } else if (showTextOverlay && transcriptionResult.isNotEmpty() && !isTranscribing) {
                TextOverlay(
                    transcriptionResult = transcriptionResult,
                    onCopy = {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        clipboard.setPrimaryClip(ClipData.newPlainText("transcription", transcriptionResult))
                        Toast.makeText(context, "Текст скопирован", Toast.LENGTH_SHORT).show()
                    },
                    onNewRecording = {
                        showTextOverlay = false
                        transcriptionResult = ""
                        pendingFileUri = null
                        pendingFileDuration = 0L
                        estimatedMinutes = 0
                        isTranscribing = false
                    },
                    onOpenGemini = {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        clipboard.setPrimaryClip(ClipData.newPlainText("transcription", transcriptionResult))
                        Toast.makeText(context, "Текст скопирован. Вставьте его в Gemini", Toast.LENGTH_LONG).show()
                        val intent = android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse("https://gemini.google.com/gem/1JBgcHx9CZmalO7WdJlQ2JBl9yUgAnKde?usp=sharing"))
                        context.startActivity(intent)
                    },
                    onBack = { showTextOverlay = false }
                )
            } else {
                HomeScreen(
                    selectedModel = selectedModel,
                    selectedLanguage = selectedLanguage,
                    modelStatus = modelStatus,
                    isModelLoaded = isModelLoaded,
                    isModelLoading = isModelLoading,
                    isRecording = isRecording,
                    isTranscribing = isTranscribing,
                    transcriptionResult = transcriptionResult,
                    amplitudes = amplitudes,
                    pendingFileDuration = pendingFileDuration,
                    estimatedMinutes = estimatedMinutes,
                    hasPendingFile = pendingFileUri != null,
                    onOpenSettings = { showSettings = true },
                    onLoadModel = { loadModel(selectedModel) },
                    onRecord = {
                        if (!isModelLoaded) {
                            Toast.makeText(context, "Сначала загрузите модель", Toast.LENGTH_SHORT).show()
                        } else if (isTranscribing) {
                            Toast.makeText(context, "Дождитесь окончания обработки", Toast.LENGTH_SHORT).show()
                        } else {
                            if (isRecording) finishRecording() else requestNewRecording()
                        }
                    },
                    onPickAudio = {
                        if (!isModelLoaded) {
                            Toast.makeText(context, "Сначала загрузите модель", Toast.LENGTH_SHORT).show()
                        } else {
                            selectAudio.launch("audio/*")
                        }
                    },
                    onStartFileTranscription = ::startFileTranscription,
                    onCancelFile = ::cancelPendingFile,
                    onCopy = {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        clipboard.setPrimaryClip(ClipData.newPlainText("transcription", transcriptionResult))
                        Toast.makeText(context, "Текст скопирован", Toast.LENGTH_SHORT).show()
                    },
                    onNewRecording = {
                        showTextOverlay = false
                        transcriptionResult = ""
                        pendingFileUri = null
                        pendingFileDuration = 0L
                        estimatedMinutes = 0
                        isTranscribing = false
                    },
                    onShowTextOverlay = { showTextOverlay = true },
                    onStopTranscription = {
                        isTranscribing = false
                        if (transcriptionResult.isBlank()) transcriptionResult = "Транскрипция остановлена"
                    },
                    onLanguageSelected = { lang ->
                        selectedLanguage = lang
                        preferences.edit().putString("lang", lang).apply()
                    }
                )
            }
        }
    }
}

@Composable
private fun HomeScreen(
    selectedModel: String,
    selectedLanguage: String,
    modelStatus: String,
    isModelLoaded: Boolean,
    isModelLoading: Boolean,
    isRecording: Boolean,
    isTranscribing: Boolean,
    transcriptionResult: String,
    amplitudes: List<Float>,
    pendingFileDuration: Long,
    estimatedMinutes: Int,
    hasPendingFile: Boolean,
    onOpenSettings: () -> Unit,
    onLoadModel: () -> Unit,
    onRecord: () -> Unit,
    onPickAudio: () -> Unit,
    onStartFileTranscription: () -> Unit,
    onCancelFile: () -> Unit,
    onCopy: () -> Unit,
    onNewRecording: () -> Unit,
    onShowTextOverlay: () -> Unit,
    onStopTranscription: () -> Unit,
    onLanguageSelected: (String) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        HeaderRow(selectedModel, isModelLoaded, onOpenSettings)
        Spacer(Modifier.height(10.dp))
        OfflinePanel(isModelLoaded, modelStatus, onLoadModel, isModelLoading)
        Spacer(Modifier.height(10.dp))

        AudioSection(
            isRecording = isRecording,
            isModelLoaded = isModelLoaded,
            isTranscribing = isTranscribing,
            amplitudes = amplitudes,
            onRecord = onRecord,
            onPickAudio = onPickAudio
        )

        if (hasPendingFile) {
            Spacer(Modifier.height(8.dp))
            PendingFileCard(
                duration = pendingFileDuration,
                estimatedMinutes = estimatedMinutes,
                onStart = onStartFileTranscription,
                onCancel = onCancelFile
            )
        }

        Spacer(Modifier.height(8.dp))
        LanguageSection(selectedLanguage, onLanguageSelected)
        Spacer(Modifier.height(10.dp))

        if (!hasPendingFile) {
            PrimaryAction(
                isModelLoaded = isModelLoaded,
                isModelLoading = isModelLoading,
                isRecording = isRecording,
                isTranscribing = isTranscribing,
                onLoadModel = onLoadModel,
                onRecord = onRecord
            )
        }

        if (isTranscribing) {
            Spacer(Modifier.height(8.dp))
            TranscribingBar(transcriptionResult, onStopTranscription)
        } else if (transcriptionResult.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            TextResultBar(transcriptionResult, onShowTextOverlay, onCopy, onNewRecording)
        }

        Spacer(Modifier.weight(1f))
    }
}

@Composable
private fun HeaderRow(selectedModel: String, isModelLoaded: Boolean, onOpenSettings: () -> Unit) {
    val c = MaterialTheme.colorScheme
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        Text("QazTribber Mobile", style = MaterialTheme.typography.headlineMedium, color = c.onBackground)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = if (isModelLoaded) c.primary.copy(alpha = 0.15f) else c.surfaceVariant
            ) {
                Text(
                    if (selectedModel == SMALL_MODEL) "220M" else "600M",
                    fontSize = 12.sp, fontWeight = FontWeight.Bold,
                    color = if (isModelLoaded) c.primary else c.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
            Spacer(Modifier.width(8.dp))
            IconButton(onClick = onOpenSettings) {
                Icon(Icons.Default.Settings, "Настройки", tint = c.onSurface, modifier = Modifier.size(26.dp))
            }
        }
    }
}

@Composable
private fun OfflinePanel(isModelLoaded: Boolean, modelStatus: String, onLoadModel: () -> Unit, isModelLoading: Boolean) {
    val c = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = c.inverseSurface,
        modifier = Modifier.fillMaxWidth().border(1.dp, c.inverseOnSurface.copy(alpha = 0.15f), RoundedCornerShape(24.dp))
    ) {
        Row(
            Modifier.padding(12.dp).fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text("Локально на устройстве", color = c.inverseOnSurface, style = MaterialTheme.typography.titleMedium)
                if (isModelLoading) {
                    Spacer(Modifier.height(3.dp))
                    Text(modelStatus, color = c.inverseOnSurface.copy(alpha = 0.55f), fontSize = 12.sp)
                }
            }
            Spacer(Modifier.width(12.dp))
            if (isModelLoaded) {
                Surface(shape = RoundedCornerShape(12.dp), color = c.inverseOnSurface.copy(alpha = 0.10f)) {
                    Text(
                        "✓ Готово",
                        color = c.inverseOnSurface, fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            } else {
                Button(
                    onClick = onLoadModel, enabled = !isModelLoading,
                    colors = ButtonDefaults.buttonColors(containerColor = c.primary, contentColor = c.onPrimary),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    if (isModelLoading) CircularProgressIndicator(Modifier.size(16.dp), color = c.onPrimary, strokeWidth = 2.dp)
                    else Text("Загрузить", fontSize = 13.sp)
                }
            }
        }
    }
}

@Composable
private fun SectionCard(number: String, title: String, status: String? = null, content: @Composable () -> Unit) {
    val c = MaterialTheme.colorScheme
    Card(
        colors = CardDefaults.cardColors(containerColor = c.surface),
        shape = RoundedCornerShape(24.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier.fillMaxWidth().border(1.dp, c.onSurface.copy(alpha = 0.15f), RoundedCornerShape(24.dp))
    ) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Surface(shape = RoundedCornerShape(8.dp), color = c.onBackground) {
                    Text(number, color = c.surface, fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                }
                Spacer(Modifier.width(10.dp))
                Text(title, style = MaterialTheme.typography.titleLarge, color = c.onSurface)
                Spacer(Modifier.weight(1f))
                if (status != null) Text(status, fontSize = 11.sp, color = c.primary, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(10.dp))
            content()
        }
    }
}

@Composable
private fun AudioSection(
    isRecording: Boolean, isModelLoaded: Boolean, isTranscribing: Boolean,
    amplitudes: List<Float>, onRecord: () -> Unit, onPickAudio: () -> Unit
) {
    val c = MaterialTheme.colorScheme
    SectionCard("1", "Аудио", if (isRecording) "●" else null) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = c.surfaceVariant,
            border = androidx.compose.foundation.BorderStroke(1.dp, c.onSurfaceVariant.copy(alpha = 0.2f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Waveform(amplitudes, active = isRecording)
                RecordButton(isRecording, !isTranscribing, onRecord)
                Spacer(Modifier.height(4.dp))
                Text(if (isRecording) "Остановить" else "Запись", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = c.onSurface)
            }
        }
        Spacer(Modifier.height(8.dp))
        OutlinedButton(
            onClick = onPickAudio,
            enabled = !isRecording && !isTranscribing,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, c.onSurfaceVariant.copy(alpha = 0.3f))
        ) {
            Icon(Icons.Default.UploadFile, null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Аудиофайл", fontSize = 13.sp)
        }
    }
}

@Composable
private fun PendingFileCard(
    duration: Long,
    estimatedMinutes: Int,
    onStart: () -> Unit,
    onCancel: () -> Unit
) {
    val c = MaterialTheme.colorScheme
    Card(
        colors = CardDefaults.cardColors(containerColor = c.surface),
        shape = RoundedCornerShape(22.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(shape = CircleShape, color = c.primary.copy(alpha = 0.12f)) {
                    Icon(Icons.Default.UploadFile, null, tint = c.primary, modifier = Modifier.size(22.dp).padding(4.dp))
                }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text("Аудиофайл", style = MaterialTheme.typography.titleMedium, color = c.onSurface)
                    Text(
                        "Длительность: ${formatDuration(duration)} · ≈${estimatedMinutes} мин",
                        fontSize = 12.sp, color = c.onSurfaceVariant, modifier = Modifier.padding(top = 2.dp)
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onStart,
                    modifier = Modifier.weight(1f).height(46.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = c.primary, contentColor = c.onPrimary)
                ) {
                    Text("Расшифровать", fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                }
                OutlinedButton(
                    onClick = onCancel,
                    modifier = Modifier.weight(1f).height(46.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Отмена", fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                }
            }
        }
    }
}

@Composable
private fun LanguageSection(selectedLanguage: String, onLanguageSelected: (String) -> Unit) {
    val c = MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        LanguageChip("KZ", selectedLanguage == "kz", Modifier.weight(1f)) { onLanguageSelected("kz") }
        LanguageChip("RU", selectedLanguage == "ru", Modifier.weight(1f)) { onLanguageSelected("ru") }
        LanguageChip("KZ+RU", selectedLanguage == "mixed", Modifier.weight(1f)) { onLanguageSelected("mixed") }
    }
}

@Composable
private fun LanguageChip(label: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val c = MaterialTheme.colorScheme
    Surface(
        modifier = modifier.clip(RoundedCornerShape(10.dp)).clickable(onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        color = if (selected) c.onBackground else c.surfaceVariant
    ) {
        Text(
            label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
            color = if (selected) c.surface else c.onSurface,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(vertical = 9.dp).fillMaxWidth()
        )
    }
}

@Composable
private fun PrimaryAction(
    isModelLoaded: Boolean, isModelLoading: Boolean,
    isRecording: Boolean, isTranscribing: Boolean, onLoadModel: () -> Unit, onRecord: () -> Unit
) {
    val c = MaterialTheme.colorScheme
    val enabled = !isModelLoading && !isTranscribing
    val text = when {
        isModelLoading -> "Загрузка…"
        !isModelLoaded -> "Загрузить"
        isRecording -> "Стоп"
        else -> "Расшифровать"
    }
    Button(
        onClick = { if (!isModelLoaded) onLoadModel() else onRecord() },
        enabled = enabled,
        modifier = Modifier.fillMaxWidth().height(54.dp),
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(containerColor = c.primary, contentColor = c.onPrimary)
    ) {
        if (isModelLoading) CircularProgressIndicator(Modifier.size(18.dp), color = c.onPrimary, strokeWidth = 2.dp)
        else Text(text, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
    }
}

@Composable
private fun TranscribingBar(transcriptionResult: String, onStop: () -> Unit) {
    val c = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = c.surface,
        border = androidx.compose.foundation.BorderStroke(1.dp, c.onSurface.copy(alpha = 0.15f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            Modifier.padding(horizontal = 12.dp, vertical = 10.dp).fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = c.primary)
            Text(transcriptionResult, fontSize = 13.sp, color = c.onSurfaceVariant, maxLines = 1, softWrap = false, modifier = Modifier.weight(1f))
            Button(
                onClick = onStop,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = c.primary, contentColor = c.onPrimary)
            ) {
                Text("Стоп", fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
            }
        }
    }
}

@Composable
private fun TextResultBar(
    transcriptionResult: String,
    onShowText: () -> Unit,
    onCopy: () -> Unit,
    onNewRecording: () -> Unit
) {
    val c = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = c.surface,
        border = androidx.compose.foundation.BorderStroke(1.dp, c.primary.copy(alpha = 0.3f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            Modifier.padding(horizontal = 12.dp, vertical = 10.dp).fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(Icons.Default.Check, null, tint = c.primary, modifier = Modifier.size(20.dp))
            Text("Текст готов", color = c.onSurface, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, modifier = Modifier.weight(1f))
            IconButton(onClick = onCopy) { Icon(Icons.Default.ContentCopy, "Копировать", tint = c.primary, modifier = Modifier.size(20.dp)) }
            Button(
                onClick = onShowText,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = c.primary, contentColor = c.onPrimary)
            ) {
                Text("Открыть", fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
            }
        }
    }
}

@Composable
private fun TextOverlay(
    transcriptionResult: String,
    onCopy: () -> Unit,
    onNewRecording: () -> Unit,
    onOpenGemini: () -> Unit,
    onBack: () -> Unit
) {
    val c = MaterialTheme.colorScheme
    BackHandler { onBack() }
    Column(Modifier.fillMaxSize().statusBarsPadding().padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, "Назад", tint = c.onSurface) }
            Text("Текст", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.padding(start = 8.dp))
            Spacer(Modifier.weight(1f))
            IconButton(onClick = onCopy) { Icon(Icons.Default.ContentCopy, "Копировать", tint = c.primary) }
        }
        Spacer(Modifier.height(12.dp))
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = c.surfaceVariant,
            modifier = Modifier.weight(1f).fillMaxWidth()
        ) {
            Text(
                transcriptionResult,
                color = c.onSurface,
                fontSize = 15.sp,
                lineHeight = 22.sp,
                modifier = Modifier.padding(16.dp).verticalScroll(rememberScrollState())
            )
        }
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextActionButton("Новая запись", Modifier.weight(1f), onNewRecording)
            Button(
                onClick = onOpenGemini,
                modifier = Modifier.weight(1f).height(46.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = c.onBackground, contentColor = c.surface)
            ) {
                Text("Gemini", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
            }
        }
    }
}

@Composable
private fun TextActionButton(label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val c = MaterialTheme.colorScheme
    Surface(
        modifier = modifier.clip(RoundedCornerShape(10.dp)).clickable(onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        color = c.surface,
        border = androidx.compose.foundation.BorderStroke(1.dp, c.primary.copy(alpha = 0.4f))
    ) {
        Text(label, color = c.primary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, modifier = Modifier.padding(vertical = 11.dp).fillMaxWidth())
    }
}

@Composable
private fun SettingsScreen(
    selectedModel: String, selectedTheme: String, modelStatus: String, isModelLoaded: Boolean,
    onBack: () -> Unit, onThemeSelected: (String) -> Unit, onModelSelected: (String) -> Unit,
    onOpenLink: (String) -> Unit
) {
    val c = MaterialTheme.colorScheme
    BackHandler { onBack() }
    Column(Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState()).padding(18.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, "Назад", tint = c.onSurface) }
            Text("Настройки", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.padding(start = 8.dp))
        }
        Spacer(Modifier.height(24.dp))
        Text("Внешний вид", color = c.primary, fontWeight = FontWeight.Bold, fontSize = 12.sp, letterSpacing = 1.sp)
        Spacer(Modifier.height(8.dp))
        SettingsChoice("Светлая тема", "Спокойный светлый интерфейс", selectedTheme == LIGHT_THEME, Icons.Default.LightMode) { onThemeSelected(LIGHT_THEME) }
        SettingsChoice("Тёмная тема", "Комфортна в помещении и вечером", selectedTheme == DARK_THEME, Icons.Default.DarkMode) { onThemeSelected(DARK_THEME) }
        Spacer(Modifier.height(24.dp))
        Text("Модель распознавания", color = c.primary, fontWeight = FontWeight.Bold, fontSize = 12.sp, letterSpacing = 1.sp)
        Spacer(Modifier.height(8.dp))
        SettingsChoice("220M · Быстрая", if (isModelLoaded && selectedModel == SMALL_MODEL) modelStatus else "Повседневная запись", selectedModel == SMALL_MODEL, Icons.Default.Mic) { onModelSelected(SMALL_MODEL) }
        SettingsChoice("600M · Точная", if (isModelLoaded && selectedModel == LARGE_MODEL) modelStatus else "Максимальная точность", selectedModel == LARGE_MODEL, Icons.Default.Mic) { onModelSelected(LARGE_MODEL) }
        Spacer(Modifier.height(24.dp))
        Text("О проекте", color = c.primary, fontWeight = FontWeight.Bold, fontSize = 12.sp, letterSpacing = 1.sp)
        Spacer(Modifier.height(8.dp))
        SettingsLinkCard("Новости проекта", "Обновления и планы развития", Icons.Default.Notifications) { onOpenLink("https://t.me/nursnurlan") }
    }
}

@Composable
private fun SettingsLinkCard(title: String, subtitle: String, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    val c = MaterialTheme.colorScheme
    Card(
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp).clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = c.surface),
        shape = RoundedCornerShape(20.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, c.onSurface.copy(alpha = 0.15f))
    ) {
        Row(Modifier.padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = c.primary)
            Column(Modifier.weight(1f).padding(start = 13.dp)) {
                Text(title, fontWeight = FontWeight.SemiBold, color = c.onSurface)
                Text(subtitle, color = c.onSurfaceVariant, fontSize = 13.sp, modifier = Modifier.padding(top = 2.dp))
            }
            Icon(Icons.Default.ChevronRight, null, tint = c.onSurfaceVariant, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
private fun SettingsChoice(title: String, subtitle: String, selected: Boolean, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    val c = MaterialTheme.colorScheme
    Card(
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp).clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = if (selected) c.surfaceVariant else c.surface),
        shape = RoundedCornerShape(20.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = if (selected) androidx.compose.foundation.BorderStroke(1.dp, c.primary.copy(alpha = 0.4f)) else androidx.compose.foundation.BorderStroke(1.dp, c.onSurface.copy(alpha = 0.15f))
    ) {
        Row(Modifier.padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = c.primary)
            Column(Modifier.weight(1f).padding(start = 13.dp)) {
                Text(title, fontWeight = FontWeight.SemiBold, color = c.onSurface)
                Text(subtitle, color = c.onSurfaceVariant, fontSize = 13.sp, modifier = Modifier.padding(top = 2.dp))
            }
            Box(Modifier.size(24.dp).clip(CircleShape).background(if (selected) c.primary else Color.Transparent).border(2.dp, if (selected) c.primary else c.onSurfaceVariant.copy(alpha = 0.2f), CircleShape)) {
                if (selected) Icon(Icons.Default.Check, null, tint = c.onPrimary, modifier = Modifier.size(16.dp).align(Alignment.Center))
            }
        }
    }
}

@Composable
private fun Waveform(amplitudes: List<Float>, active: Boolean) {
    val c = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth().height(56.dp).padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        amplitudes.forEachIndexed { index, value ->
            val height by animateFloatAsState(if (active) value * 48f else if (index % 4 == 0) 16f else 6f, label = "wave")
            Box(Modifier.weight(1f).height(height.dp).clip(RoundedCornerShape(3.dp)).background(if (active) c.primary else c.onSurfaceVariant.copy(alpha = 0.3f)))
        }
    }
}

@Composable
private fun RecordButton(isRecording: Boolean, enabled: Boolean, onClick: () -> Unit) {
    val pulse by animateFloatAsState(
        targetValue = if (isRecording) 1.15f else 1f,
        animationSpec = infiniteRepeatable(tween(1000, easing = EaseInOutQuad), RepeatMode.Reverse), label = "recordPulse"
    )
    val c = MaterialTheme.colorScheme
    val recordColor = if (isRecording) Color(0xFFFF4D8D) else c.primary
    
    Box(
        Modifier.size(64.dp).scale(if (isRecording) pulse else 1f).clip(CircleShape)
            .background(if (!enabled) c.surfaceVariant else recordColor.copy(alpha = if (isRecording) 0.3f else 0.15f))
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Box(
            Modifier.size(44.dp).clip(CircleShape).background(if (!enabled) c.onSurfaceVariant.copy(alpha = 0.2f) else recordColor),
            contentAlignment = Alignment.Center
        ) {
            Icon(if (isRecording) Icons.Default.Stop else Icons.Default.Mic, if (isRecording) "Остановить запись" else "Начать запись", tint = if (enabled) c.onPrimary else c.onSurfaceVariant, modifier = Modifier.size(24.dp))
        }
    }
}

private fun modelName(model: String) = if (model == SMALL_MODEL) "Малая модель (220M)" else "Большая модель (600M)"

private suspend fun runInference(audioData: FloatArray, gigaEngine: GigaAMEngine, melExtractor: MelSpectrogram): String = withContext(Dispatchers.Default) {
    if (audioData.isEmpty()) return@withContext "Запись пуста"
    val flatSpec = melExtractor.extractFeatures(audioData) ?: return@withContext "Не удалось подготовить аудио"
    gigaEngine.transcribe(flatSpec.flatData, flatSpec.seqLen)
}

private suspend fun transcribeAudioFile(
    context: Context,
    uri: Uri,
    gigaEngine: GigaAMEngine,
    melExtractor: MelSpectrogram,
    onProgress: (Int, Int) -> Unit
): String = withContext(Dispatchers.IO) {
    try {
        val info = AudioProcessor.inspectAudio(context, uri)
        val chunks = ((info.durationUs + CHUNK_DURATION_US - 1) / CHUNK_DURATION_US).toInt()
        buildString {
            for (chunkIndex in 0 until chunks) {
                withContext(Dispatchers.Main) { onProgress(chunkIndex + 1, chunks) }
                val startUs = chunkIndex * CHUNK_DURATION_US
                val endUs = minOf(startUs + CHUNK_DURATION_US, info.durationUs)
                val text = runInference(
                    AudioProcessor.decodeAndResampleSegment(context, uri, startUs, endUs),
                    gigaEngine,
                    melExtractor
                ).trim()
                if (text.isNotEmpty()) {
                    if (isNotEmpty()) append(' ')
                    append(text)
                }
            }
        }.ifBlank { "В аудио не найдено речи" }
    } catch (error: AudioProcessor.AudioProcessingException) {
        "Не удалось обработать аудио: ${error.message}"
    }
}

private const val CHUNK_DURATION_US = 20_000_000L

private fun formatDuration(durationUs: Long): String {
    val seconds = durationUs / 1_000_000L
    return if (seconds >= 3600) "%d:%02d:%02d".format(seconds / 3600, (seconds / 60) % 60, seconds % 60)
    else "%d:%02d".format(seconds / 60, seconds % 60)
}
