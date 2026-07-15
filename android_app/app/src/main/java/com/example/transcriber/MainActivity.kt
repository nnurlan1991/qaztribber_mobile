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
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {

    private lateinit var gigaEngine: GigaAMEngine
    private lateinit var melExtractor: MelSpectrogram
    private var recorder: MicrophoneRecorder? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        gigaEngine = GigaAMEngine(this)
        melExtractor = MelSpectrogram(this)
        melExtractor.loadFilters("mel_filters.json")

        setContent {
            MaterialTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = Color(0xFF0F172A) // Deep slate background
                ) {
                    TranscriberApp(
                        gigaEngine = gigaEngine,
                        melExtractor = melExtractor,
                        onStartRecording = { recorderCallback ->
                            val newRecorder = MicrophoneRecorder(recorderCallback)
                            recorder = newRecorder
                            newRecorder.startRecording()
                        },
                        onStopRecording = {
                            val audioData = recorder?.stopRecording() ?: FloatArray(0)
                            recorder = null
                            audioData
                        }
                    )
                }
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        gigaEngine.close()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TranscriberApp(
    gigaEngine: GigaAMEngine,
    melExtractor: MelSpectrogram,
    onStartRecording: ((Float) -> Unit) -> Unit,
    onStopRecording: () -> FloatArray
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    // App State
    var selectedModel by remember { mutableStateOf("200m") }
    var modelStatus by remember { mutableStateOf("Не загружена") }
    var isModelLoading by remember { mutableStateOf(false) }
    var isModelLoaded by remember { mutableStateOf(false) }
    var isRecording by remember { mutableStateOf(false) }
    var isTranscribing by remember { mutableStateOf(false) }
    var transcriptionResult by remember { mutableStateOf("") }
    
    // Waveform visualization state
    val amplitudeHistory = remember { mutableStateListOf<Float>().apply { repeat(30) { add(0.05f) } } }

    // Audio file picker
    val audioPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            isTranscribing = true
            transcriptionResult = "Декодирование и обработка аудио..."
            coroutineScope.launch {
                val result = transcribeAudioFile(context, uri, gigaEngine, melExtractor)
                transcriptionResult = result
                isTranscribing = false
            }
        }
    }

    // Mic permission launcher
    val requestPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted: Boolean ->
        if (isGranted) {
            isRecording = true
            onStartRecording { amp ->
                amplitudeHistory.removeAt(0)
                amplitudeHistory.add(amp.coerceIn(0.05f, 1f))
            }
        } else {
            Toast.makeText(context, "Разрешение на запись микрофона отклонено", Toast.LENGTH_SHORT).show()
        }
    }

    // Main layout
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Title
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = "GigaAM Offline ASR",
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White
        )
        Text(
            text = "Сбер девайсы на твоем телефоне",
            fontSize = 14.sp,
            color = Color(0xFF94A3B8),
            modifier = Modifier.padding(top = 4.dp)
        )
        
        Spacer(modifier = Modifier.height(30.dp))

        // Model selector card
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, Color(0xFF334155), RoundedCornerShape(16.dp)),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Конфигурация модели",
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 16.sp,
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(12.dp))
                
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ModelTabButton(
                        label = "GigaAM 200M",
                        isSelected = selectedModel == "200m",
                        onClick = { selectedModel = "200m" },
                        modifier = Modifier.weight(1f)
                    )
                    ModelTabButton(
                        label = "GigaAM 600M",
                        isSelected = selectedModel == "600m",
                        onClick = { selectedModel = "600m" },
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Button(
                    onClick = {
                        isModelLoading = true
                        modelStatus = "Загрузка..."
                        coroutineScope.launch {
                            val modelFile = if (selectedModel == "200m") "gigaam_200m_int8.onnx" else "gigaam_600m_int8.onnx"
                            withContext(Dispatchers.IO) {
                                gigaEngine.loadModel(modelFile, "vocab.json")
                            }
                            isModelLoading = false
                            isModelLoaded = true
                            modelStatus = "Загружена: ${if (selectedModel == "200m") "200M" else "600M"}"
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF10B981) // Emerald Green
                    ),
                    enabled = !isModelLoading,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    if (isModelLoading) {
                        CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp))
                    } else {
                        Text("Загрузить модель", fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Статус: ", color = Color(0xFF94A3B8), fontSize = 14.sp)
                    Text(
                        text = modelStatus,
                        color = if (isModelLoaded) Color(0xFF34D399) else Color(0xFFF87171),
                        fontWeight = FontWeight.Medium,
                        fontSize = 14.sp
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(30.dp))

        // Record & Waveform Area
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, Color(0xFF334155), RoundedCornerShape(16.dp)),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Waveform animation during recording
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(100.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (isRecording) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            amplitudeHistory.forEach { amp ->
                                val barHeight by animateFloatAsState(
                                    targetValue = amp * 80f,
                                    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy)
                                )
                                Box(
                                    modifier = Modifier
                                        .width(6.dp)
                                        .height(barHeight.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(
                                            Brush.verticalGradient(
                                                colors = listOf(
                                                    Color(0xFF34D399),
                                                    Color(0xFF059669)
                                                )
                                            )
                                        )
                                )
                            }
                        }
                    } else {
                        Text(
                            text = if (isModelLoaded) "Готов к записи" else "Загрузите модель для записи",
                            color = Color(0xFF64748B),
                            fontSize = 14.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Action buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Microphone Record Button
                    RecordButton(
                        isRecording = isRecording,
                        isEnabled = isModelLoaded && !isTranscribing,
                        onClick = {
                            if (isRecording) {
                                isRecording = false
                                isTranscribing = true
                                transcriptionResult = "Транскрипция..."
                                coroutineScope.launch {
                                    val audio = onStopRecording()
                                    val result = runInference(audio, gigaEngine, melExtractor)
                                    transcriptionResult = result
                                    isTranscribing = false
                                }
                            } else {
                                if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                                    isRecording = true
                                    onStartRecording { amp ->
                                        amplitudeHistory.removeAt(0)
                                        amplitudeHistory.add(amp.coerceIn(0.05f, 1f))
                                    }
                                } else {
                                    requestPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            }
                        }
                    )

                    Spacer(modifier = Modifier.width(30.dp))

                    // File upload button
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable(enabled = isModelLoaded && !isRecording && !isTranscribing) {
                                audioPickerLauncher.launch("audio/*")
                            }
                            .padding(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.UploadFile,
                            contentDescription = "Upload audio",
                            tint = if (isModelLoaded && !isRecording && !isTranscribing) Color.White else Color(0xFF475569),
                            modifier = Modifier.size(32.dp)
                        )
                        Text(
                            "Выбрать файл",
                            fontSize = 10.sp,
                            color = if (isModelLoaded && !isRecording && !isTranscribing) Color(0xFF94A3B8) else Color(0xFF475569),
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(30.dp))

        // Transcription Result Area
        if (transcriptionResult.isNotEmpty() || isTranscribing) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, Color(0xFF334155), RoundedCornerShape(16.dp)),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Результат транскрипции",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 16.sp,
                            color = Color.White
                        )
                        
                        if (!isTranscribing && transcriptionResult.isNotEmpty()) {
                            IconButton(
                                onClick = {
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    val clip = ClipData.newPlainText("transcription", transcriptionResult)
                                    clipboard.setPrimaryClip(clip)
                                    Toast.makeText(context, "Текст скопирован", Toast.LENGTH_SHORT).show()
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ContentCopy,
                                    contentDescription = "Copy text",
                                    tint = Color(0xFF10B981)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    if (isTranscribing) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CircularProgressIndicator(
                                color = Color(0xFF10B981),
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp
                            )
                            Text(
                                text = transcriptionResult,
                                fontSize = 15.sp,
                                color = Color(0xFF94A3B8)
                            )
                        }
                    } else {
                        Text(
                            text = transcriptionResult,
                            fontSize = 16.sp,
                            color = Color.White,
                            lineHeight = 22.sp
                        )
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(20.dp))
    }
}

@Composable
fun ModelTabButton(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (isSelected) Color(0xFF334155) else Color(0xFF0F172A))
            .clickable { onClick() }
            .padding(vertical = 10.dp, horizontal = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (isSelected) Color.White else Color(0xFF94A3B8),
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
            fontSize = 14.sp
        )
    }
}

@Composable
fun RecordButton(
    isRecording: Boolean,
    isEnabled: Boolean,
    onClick: () -> Unit
) {
    val scale by animateFloatAsState(
        targetValue = if (isRecording) 1.15f else 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000, easing = EaseInOutQuad),
            repeatMode = RepeatMode.Reverse
        ),
        label = "Pulse"
    )

    Box(
        modifier = Modifier
            .size(72.dp)
            .scale(if (isRecording) scale else 1.0f)
            .clip(CircleShape)
            .background(
                if (isEnabled) {
                    if (isRecording) Color(0xFFEF4444) else Color(0xFF10B981)
                } else {
                    Color(0xFF334155)
                }
            )
            .clickable(enabled = isEnabled) { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = if (isRecording) Icons.Default.Stop else Icons.Default.Mic,
            contentDescription = if (isRecording) "Stop recording" else "Start recording",
            tint = Color.White,
            modifier = Modifier.size(36.dp)
        )
    }
}

// Suspend function to run inference on audio array
private suspend fun runInference(
    audioData: FloatArray,
    gigaEngine: GigaAMEngine,
    melExtractor: MelSpectrogram
): String = withContext(Dispatchers.Default) {
    if (audioData.isEmpty()) return@withContext "Запись пуста"

    // 1. Feature extraction
    val flatSpec = melExtractor.extractFeatures(audioData) 
        ?: return@withContext "Ошибка извлечения мел-спектрограммы"

    // 2. Inference
    gigaEngine.transcribe(flatSpec.flatData, flatSpec.seqLen)
}

// Suspend function to decode and transcribe local audio file
private suspend fun transcribeAudioFile(
    context: Context,
    uri: Uri,
    gigaEngine: GigaAMEngine,
    melExtractor: MelSpectrogram
): String = withContext(Dispatchers.IO) {
    val audioData = AudioProcessor.decodeAndResample(context, uri)
        ?: return@withContext "Ошибка декодирования аудио-файла. Убедитесь, что формат поддерживается (wav, mp3, m4a)."
    
    runInference(audioData, gigaEngine, melExtractor)
}
