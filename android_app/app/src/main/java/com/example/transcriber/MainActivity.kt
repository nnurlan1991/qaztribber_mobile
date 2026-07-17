package com.example.transcriber

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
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
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Compress
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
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
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import com.example.transcriber.AudioCompressor
import com.example.transcriber.FileStorage
import com.example.transcriber.ui.AboutScreen
import com.example.transcriber.ui.AppLanguage
import com.example.transcriber.ui.AppStrings
import com.example.transcriber.ui.AuthScreen
import com.example.transcriber.ui.DictaphoneScreen
import com.example.transcriber.ui.HistoryScreen
import com.example.transcriber.ui.HomeNav
import com.example.transcriber.ui.LocalAppLanguage
import com.example.transcriber.ui.MoreScreen
import com.example.transcriber.ui.QazBottomBar
import com.example.transcriber.ui.QazGlassCard
import com.example.transcriber.ui.QazGoldButton
import com.example.transcriber.ui.QazGoldRecordButton
import com.example.transcriber.ui.QazLanguageSelector
import com.example.transcriber.ui.QazLogo
import com.example.transcriber.ui.QazSectionHeader
import com.example.transcriber.ui.QazTopBar
import com.example.transcriber.ui.SessionDetailScreen
import com.example.transcriber.ui.StatusPanel
import com.example.transcriber.ui.t
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

private const val SMALL_MODEL = "small"
private const val LARGE_MODEL = "large"
private const val LIGHT_THEME = "light"
private const val DARK_THEME = "dark"
private const val SYSTEM_THEME = "system"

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
        // Пункт 4: экран не гаснет пока приложение активно (доп. к PARTIAL_WAKE_LOCK)
        window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val app = application as TranscriberApp
        gigaEngine = GigaAMEngine(this)
        melExtractor = MelSpectrogram(this)
        melExtractor.loadFilters("mel_filters.json")

        // Восстановление зависших фоновых задач (задача 4).
        val sessionIdFromNotification = intent?.getStringExtra(EXTRA_SESSION_ID)
        kotlinx.coroutines.CoroutineScope(Dispatchers.IO).launch {
            TranscriptionResumer.resumePending(this@MainActivity, app.sessionRepository)
        }

        setContent {
            TranscriberRoot(
                engine = gigaEngine,
                melExtractor = melExtractor,
                initialSessionId = sessionIdFromNotification
            )
        }
    }

    override fun onDestroy() {
        if (RecordingController.isRecording) RecordingController.abort(this)
        gigaEngine.close()
        super.onDestroy()
    }

    companion object {
        const val EXTRA_SESSION_ID = "session_id"
    }
}

/** Корневой composable: auth-gate + навигация между экранами. */
@Composable
private fun TranscriberRoot(
    engine: GigaAMEngine,
    melExtractor: MelSpectrogram,
    initialSessionId: String?
) {
    val context = LocalContext.current
    val app = remember { context.applicationContext as TranscriberApp }
    val auth = remember { app.authManager }
    val repo = remember { app.sessionRepository }
    val currentUser by auth.currentUser.collectAsState()
    var authSkipped by rememberSaveable { mutableStateOf(false) }

    var screen by remember {
        mutableStateOf<Screen>(if (initialSessionId != null) Screen.Detail(initialSessionId) else Screen.Home)
    }
    val scope = rememberCoroutineScope()

    val themePref = remember { context.getSharedPreferences("qaztribber_settings", Context.MODE_PRIVATE) }
    var selectedTheme by rememberSaveable { mutableStateOf(themePref.getString("theme", LIGHT_THEME) ?: LIGHT_THEME) }
    val savedLangCode = themePref.getString("app_language", null)
    var appLanguage by rememberSaveable { mutableStateOf(AppLanguage.fromCode(savedLangCode)) }
    var languageSelected by rememberSaveable { mutableStateOf(savedLangCode != null) }

    androidx.compose.runtime.CompositionLocalProvider(LocalAppLanguage provides appLanguage) {
    QaztribberTheme(selectedTheme) {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            // Онбординг-гейт: если модели не скачаны и онбординг не пройден — показываем OnboardingScreen.
            var hasAnyModel by remember { mutableStateOf(ModelStorage.hasAnyModel(context)) }
            var onboardingDone by remember { mutableStateOf(themePref.getBoolean("onboarding_done", false)) }
            val showOnboarding = !hasAnyModel && !onboardingDone

            when {
                !languageSelected -> {
                    com.example.transcriber.ui.LanguageSelectorScreen(
                        onSelected = { lang ->
                            appLanguage = lang
                            themePref.edit().putString("app_language", lang.code).apply()
                            languageSelected = true
                        }
                    )
                }
                currentUser == null && !authSkipped -> {
                    AuthScreen(
                        authManager = auth,
                        onAuthSuccess = { /* StateFlow обновится */ },
                        onSkip = { authSkipped = true }
                    )
                }
                showOnboarding || screen is Screen.Onboarding -> {
                    OnboardingGate(
                        engine = engine,
                        melExtractor = melExtractor,
                        repo = repo,
                        userId = auth.currentUserId(),
                        onDone = {
                            themePref.edit().putBoolean("onboarding_done", true).apply()
                            onboardingDone = true
                            hasAnyModel = ModelStorage.hasAnyModel(context)
                            screen = Screen.Home
                        }
                    )
                }
                else -> AppContent(
                    engine = engine,
                    melExtractor = melExtractor,
                    repo = repo,
                    userId = auth.currentUserId(),
                    currentUser = currentUser,
                    authManager = auth,
                    screen = screen,
                    onScreenChange = { screen = it },
                    selectedTheme = selectedTheme,
                    onThemeSelected = { theme ->
                        selectedTheme = theme
                        themePref.edit().putString("theme", theme).apply()
                    },
                    appLanguage = appLanguage,
                    onLanguageSelected = { lang ->
                        appLanguage = lang
                        themePref.edit().putString("app_language", lang.code).apply()
                    },
                    onSignOut = {
                        auth.signOut()
                        authSkipped = false
                        screen = Screen.Home
                    }
                )
            }
        }
    }
    }
}

/** Composable, управляющий состоянием скачивания моделей на экране онбординга. */
@Composable
private fun OnboardingGate(
    engine: GigaAMEngine,
    melExtractor: MelSpectrogram,
    repo: SessionRepository,
    userId: String,
    onDone: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val downloader = remember { ModelDownloader(context) }
    val prefs = remember { context.getSharedPreferences("qaztribber_settings", android.content.Context.MODE_PRIVATE) }

    var isSmallDownloaded by remember { mutableStateOf(ModelStorage.isModelDownloaded(context, ModelStorage.SMALL_MODEL)) }
    var isLargeDownloaded by remember { mutableStateOf(ModelStorage.isModelDownloaded(context, ModelStorage.LARGE_MODEL)) }

    var smallState by remember { mutableStateOf(com.example.transcriber.ui.DownloadState.IDLE) }
    var largeState by remember { mutableStateOf(com.example.transcriber.ui.DownloadState.IDLE) }
    var smallProgress by remember { mutableStateOf(0f) }
    var largeProgress by remember { mutableStateOf(0f) }
    var smallDl by remember { mutableStateOf(0L) }; var smallTotal by remember { mutableStateOf(0L) }
    var largeDl by remember { mutableStateOf(0L) }; var largeTotal by remember { mutableStateOf(0L) }
    var smallSpeed by remember { mutableStateOf(0L) }; var smallEta by remember { mutableStateOf(0L) }
    var largeSpeed by remember { mutableStateOf(0L) }; var largeEta by remember { mutableStateOf(0L) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var activeDownload by remember { mutableStateOf<String?>(null) }
    var isModelLoading by remember { mutableStateOf(false) }
    var downloadJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
    var isDownloading by remember { mutableStateOf(false) }

    // WakeLock — держит CPU активным при скачивании даже при выключенном экране
    val wakeLock = remember {
        val pm = context.getSystemService(android.content.Context.POWER_SERVICE) as android.os.PowerManager
        pm.newWakeLock(android.os.PowerManager.PARTIAL_WAKE_LOCK, "QazTriber::DownloadLock")
    }
    LaunchedEffect(isDownloading, isModelLoading) {
        if (isDownloading || isModelLoading) {
            if (!wakeLock.isHeld) wakeLock.acquire(60 * 60 * 1000L)
        } else {
            if (wakeLock.isHeld) wakeLock.release()
        }
    }

    fun downloadModel(modelName: String) {
        if (activeDownload != null) return
        activeDownload = modelName
        errorMsg = null
        isDownloading = true
        val isSmall = modelName == ModelStorage.SMALL_MODEL
        if (isSmall) smallState = com.example.transcriber.ui.DownloadState.CONNECTING
        else largeState = com.example.transcriber.ui.DownloadState.CONNECTING

        downloadJob = scope.launch {
            val result = downloader.download(modelName) { progress, dl, total, speed, eta ->
                if (isSmall) {
                    smallState = com.example.transcriber.ui.DownloadState.DOWNLOADING
                    smallProgress = progress; smallDl = dl; smallTotal = total; smallSpeed = speed; smallEta = eta
                } else {
                    largeState = com.example.transcriber.ui.DownloadState.DOWNLOADING
                    largeProgress = progress; largeDl = dl; largeTotal = total; largeSpeed = speed; largeEta = eta
                }
            }
            activeDownload = null
            isDownloading = false
            when (result) {
                is ModelDownloader.DownloadResult.Success -> {
                    if (isSmall) { smallState = com.example.transcriber.ui.DownloadState.COMPLETED; isSmallDownloaded = true }
                    else { largeState = com.example.transcriber.ui.DownloadState.COMPLETED; isLargeDownloaded = true }
                    CompletionFeedback.play(context)
                }
                is ModelDownloader.DownloadResult.Error -> {
                    errorMsg = result.message
                    if (isSmall) smallState = com.example.transcriber.ui.DownloadState.ERROR
                    else largeState = com.example.transcriber.ui.DownloadState.ERROR
                }
                ModelDownloader.DownloadResult.Cancelled -> {
                    if (isSmall) smallState = com.example.transcriber.ui.DownloadState.CANCELLED
                    else largeState = com.example.transcriber.ui.DownloadState.CANCELLED
                }
            }
        }
    }

    com.example.transcriber.ui.OnboardingScreen(
        smallModelState = smallState,
        largeModelState = largeState,
        smallProgress = smallProgress, smallDownloaded = smallDl, smallTotal = smallTotal, smallSpeed = smallSpeed, smallEta = smallEta,
        largeProgress = largeProgress, largeDownloaded = largeDl, largeTotal = largeTotal, largeSpeed = largeSpeed, largeEta = largeEta,
        errorMessage = errorMsg,
        isSmallDownloaded = isSmallDownloaded,
        isLargeDownloaded = isLargeDownloaded,
        isModelLoading = isModelLoading,
        onDownloadSmall = { downloadModel(ModelStorage.SMALL_MODEL) },
        onDownloadLarge = { downloadModel(ModelStorage.LARGE_MODEL) },
        onCancel = {
            downloadJob?.cancel()
            activeDownload = null
            isDownloading = false
            if (smallState == com.example.transcriber.ui.DownloadState.DOWNLOADING || smallState == com.example.transcriber.ui.DownloadState.CONNECTING)
                smallState = com.example.transcriber.ui.DownloadState.CANCELLED
            if (largeState == com.example.transcriber.ui.DownloadState.DOWNLOADING || largeState == com.example.transcriber.ui.DownloadState.CONNECTING)
                largeState = com.example.transcriber.ui.DownloadState.CANCELLED
        },
        onRetry = { downloadModel(activeDownload ?: ModelStorage.SMALL_MODEL) },
        onContinue = {
            // Загружаем модель в память, потом переходим на Home
            val modelToLoad = if (isSmallDownloaded) ModelStorage.SMALL_MODEL
                              else if (isLargeDownloaded) ModelStorage.LARGE_MODEL else return@OnboardingScreen
            val modelKey = if (isSmallDownloaded) SMALL_MODEL else LARGE_MODEL
            isModelLoading = true
            scope.launch {
                val file = ModelStorage.modelFile(context, modelToLoad)
                val result = withContext(Dispatchers.IO) { engine.loadModel(file, "vocab.json") }
                isModelLoading = false
                when (result) {
                    is GigaAMEngine.ModelLoadResult.Success -> {
                        prefs.edit().putString("model", modelKey).apply()
                        prefs.edit().putBoolean("onboarding_done", true).apply()
                        onDone()
                    }
                    is GigaAMEngine.ModelLoadResult.Failure -> {
                        val lang = AppLanguage.fromCode(prefs.getString("app_language", null))
                        com.example.transcriber.ui.showGoldToast(context, AppStrings.get(lang, "toast_model_load_error", result.message), Toast.LENGTH_LONG)
                    }
                }
            }
        }
    )
}

private sealed class Screen {
    data object Home : Screen()
    data object Settings : Screen()
    data object History : Screen()
    data object Dictaphone : Screen()
    data object Account : Screen()
    data object Onboarding : Screen()
    data object About : Screen()
    data object More : Screen()
    data class Detail(val sessionId: String) : Screen()
    data class Text(val sessionId: String) : Screen()
}

@Composable
private fun AppContent(
    engine: GigaAMEngine,
    melExtractor: MelSpectrogram,
    repo: SessionRepository,
    userId: String,
    currentUser: AuthManager.User?,
    authManager: AuthManager,
    screen: Screen,
    onScreenChange: (Screen) -> Unit,
    selectedTheme: String,
    onThemeSelected: (String) -> Unit,
    appLanguage: com.example.transcriber.ui.AppLanguage,
    onLanguageSelected: (com.example.transcriber.ui.AppLanguage) -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs = remember { context.getSharedPreferences("qaztribber_settings", Context.MODE_PRIVATE) }
    var selectedModel by rememberSaveable { mutableStateOf(prefs.getString("model", SMALL_MODEL) ?: SMALL_MODEL) }
    var selectedLanguage by rememberSaveable { mutableStateOf(prefs.getString("lang", "mixed") ?: "mixed") }
    var modelStatus by rememberSaveable { mutableStateOf(AppStrings.get(appLanguage, "model_not_loaded")) }
    var isModelLoading by rememberSaveable { mutableStateOf(false) }
    var isModelLoaded by rememberSaveable { mutableStateOf(false) }
    var isRecording by rememberSaveable { mutableStateOf(false) }
    // Секундомер записи: тикает каждую секунду пока идёт запись.
    var recordingSeconds by rememberSaveable { mutableStateOf(0) }
    // Пункт 2: мгновенный UI-флаг «идёт транскрибация» — выставляется сразу после Stop,
    // до того как БД успеет обновить статус сессии. Блокирует повторный старт записи.
    var isTranscribing by remember { mutableStateOf(false) }
    val amplitudes = remember { mutableStateListOf<Float>().apply { repeat(32) { add(0.08f) } } }

    // Секундомер: запускается при старте записи, сбрасывается при остановке.
    LaunchedEffect(isRecording) {
        if (isRecording) {
            recordingSeconds = 0
            while (isRecording) {
                delay(1000)
                recordingSeconds++
            }
        }
    }

    // Проактивный запрос POST_NOTIFICATIONS (Android 13+) — нужен для foreground-уведомлений
    // при записи, транскрибации и скачивании модели. Запрашивается один раз при старте.
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (!granted) {
            com.example.transcriber.ui.showGoldToast(context, "Без уведомлений статус-бар не будет виден при сворачивании", Toast.LENGTH_LONG)
        }
    }
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    // Сессии пользователя (история + активная).
    val sessions by repo.observeUserSessions(userId).collectAsState(initial = emptyList())
    val activeSession = sessions.firstOrNull { it.statusEnum in TranscriptionStatus.ACTIVE_SET }

    var pendingFileUri by remember { mutableStateOf<Uri?>(null) }
    var pendingFileDuration by rememberSaveable { mutableStateOf(0L) }
    var pendingFileName by rememberSaveable { mutableStateOf<String?>(null) }
    var estimatedMinutes by rememberSaveable { mutableStateOf(0) }
    var benchmarkRatio by rememberSaveable { mutableStateOf(0f) }

    // Пункт 4: WakeLock — PARTIAL_WAKE_LOCK держит CPU активным даже при выключенном экране.
    // Применяется при скачивании моделей, загрузке модели, записи и транскрибации.
    val wakeLockManager = remember {
        val pm = context.getSystemService(Context.POWER_SERVICE) as android.os.PowerManager
        pm.newWakeLock(android.os.PowerManager.PARTIAL_WAKE_LOCK, "QazTriber::CpuLock")
    }
    // Флаг: идёт ли скачивание модели (онбординг или экран аккаунта)
    var isDownloading by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(isModelLoading, isRecording, activeSession != null, isDownloading) {
        val busy = isModelLoading || isRecording || activeSession != null || isDownloading
        if (busy) {
            if (!wakeLockManager.isHeld) wakeLockManager.acquire(60 * 60 * 1000L) // 1 час
        } else {
            if (wakeLockManager.isHeld) wakeLockManager.release()
        }
    }

    fun updateAmplitude(value: Float) {
        if (amplitudes.isNotEmpty()) amplitudes.removeAt(0)
        amplitudes.add(value.coerceIn(0.06f, 1f))
    }

    /** Пункт 1: Проверка готовности модели перед транскрибацией. Возвращает null если готова, иначе причину. */
    fun checkModelReadiness(model: String = selectedModel): String? {
        val modelFileName = if (model == SMALL_MODEL) ModelStorage.SMALL_MODEL else ModelStorage.LARGE_MODEL
        return when {
            !ModelStorage.isModelDownloaded(context, modelFileName) ->
                "Модель не скачана. Откройте «Аккаунт» для скачивания."
            isModelLoading -> "Модель загружается, подождите…"
            !isModelLoaded -> "Модель не загружена в память. Нажмите «Загрузить»."
            else -> null
        }
    }

    fun loadModel(model: String = selectedModel, showUserFeedback: Boolean = true) {
        val modelFileName = if (model == SMALL_MODEL) ModelStorage.SMALL_MODEL else ModelStorage.LARGE_MODEL
        // Проверка: скачана ли модель.
        if (!ModelStorage.isModelDownloaded(context, modelFileName)) {
            modelStatus = AppStrings.get(appLanguage, "model_not_downloaded")
            isModelLoaded = false
            if (showUserFeedback) com.example.transcriber.ui.showGoldToast(context, AppStrings.get(appLanguage, "model_download_first"), Toast.LENGTH_LONG)
            return
        }
        // Пункт 3: если модель уже в памяти — не загружаем повторно.
        if (isModelLoaded && model == selectedModel) return
        isModelLoading = true
        isModelLoaded = false
        modelStatus = if (model == SMALL_MODEL) AppStrings.get(appLanguage, "model_loading_small") else AppStrings.get(appLanguage, "model_loading_large")
        scope.launch {
            val file = ModelStorage.modelFile(context, modelFileName)
            val result = withContext(Dispatchers.IO) { engine.loadModel(file, "vocab.json") }
            isModelLoading = false
            when (result) {
                is GigaAMEngine.ModelLoadResult.Success -> {
                    isModelLoaded = true
                    selectedModel = model
                    modelStatus = if (model == SMALL_MODEL) AppStrings.get(appLanguage, "model_small_ready") else AppStrings.get(appLanguage, "model_large_ready")
                    // Пункт 7: сохраняем как модель по умолчанию
                    prefs.edit().putString("model", model).apply()
                    CompletionFeedback.play(context)
                    scope.launch(Dispatchers.Default) {
                        val dummy = FloatArray(16000)
                        val t0 = System.currentTimeMillis()
                        val spec = melExtractor.extractFeatures(dummy)
                        if (spec != null) engine.transcribe(spec.flatData, spec.seqLen)
                        val elapsed = (System.currentTimeMillis() - t0) / 1000f
                        benchmarkRatio = if (elapsed > 0f) elapsed else 1f
                    }
                }
                is GigaAMEngine.ModelLoadResult.Failure -> modelStatus = AppStrings.get(appLanguage, "model_load_failed", result.message)
            }
        }
    }

    // Пункт 3: Автозагрузка последней выбранной модели при запуске (один раз, после определения loadModel).
    val modelAutoLoadTriggered = remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (!modelAutoLoadTriggered.value) {
            modelAutoLoadTriggered.value = true
            val savedModel = prefs.getString("model", SMALL_MODEL) ?: SMALL_MODEL
            val modelFileName = if (savedModel == SMALL_MODEL) ModelStorage.SMALL_MODEL else ModelStorage.LARGE_MODEL
            if (ModelStorage.isModelDownloaded(context, modelFileName) && !isModelLoaded && !isModelLoading) {
                loadModel(savedModel, showUserFeedback = false)
            } else if (!ModelStorage.isModelDownloaded(context, modelFileName)) {
                val otherFileName = if (savedModel == SMALL_MODEL) ModelStorage.LARGE_MODEL else ModelStorage.SMALL_MODEL
                if (ModelStorage.isModelDownloaded(context, otherFileName)) {
                    val otherModel = if (savedModel == SMALL_MODEL) LARGE_MODEL else SMALL_MODEL
                    selectedModel = otherModel
                    prefs.edit().putString("model", otherModel).apply()
                    loadModel(otherModel, showUserFeedback = false)
                } else {
                    modelStatus = AppStrings.get(appLanguage, "model_not_downloaded")
                }
            }
        }
    }

    /** Завершает запись и применяет умный режим (on-air vs batch). */
    fun finishRecording() {
        isRecording = false
        // Пункт 2: сразу переводим интерфейс в состояние транскрибации.
        isTranscribing = true
        val stoppingSessionId = RecordingController.activeSessionId
        TranscriptionForegroundService.updateStage(context, "Транскрибация…")
        scope.launch {
            // Сразу маркируем сессию как «транскрибируется», чтобы статус-бар появился мгновенно.
            if (stoppingSessionId != null) {
                repo.updateStatus(stoppingSessionId, TranscriptionStatus.TRANSCRIBING)
            }
            val result = withContext(Dispatchers.IO) { RecordingController.stop(context) }
            if (result == null) {
                if (stoppingSessionId != null) {
                    repo.updateStatus(stoppingSessionId, TranscriptionStatus.ERROR, "Не удалось остановить запись")
                }
                isTranscribing = false
                TranscriptionForegroundService.stop(context)
                return@launch
            }
            when (result) {
                is RecordingResult.OnAir -> {
                    val spec = melExtractor.extractFeatures(result.samples)
                    val text = if (spec != null) engine.transcribe(spec.flatData, spec.seqLen) else "Не удалось подготовить аудио"
                    repo.updateStatus(result.sessionId, TranscriptionStatus.SAVING)
                    repo.finalizeTranscript(result.sessionId, text, TranscriptionStatus.COMPLETED)
                    isTranscribing = false
                    TranscriptionForegroundService.stop(context)
                    CompletionFeedback.play(context)
                    // Фоновая конвертация WAV → AAC для экономии места
                    scope.launch(Dispatchers.IO) {
                        AudioCompressor.compressWavToAac(context, result.sessionId)
                    }
                }
                is RecordingResult.Batch -> {
                    TranscriptionWorker.enqueue(context, result.sessionId, Uri.fromFile(result.wavFile), selectedModel, userId)
                    // Воркер сам управляет статусом и уведомлением; гасим переходный флаг.
                    isTranscribing = false
                    TranscriptionForegroundService.stop(context)
                }
            }
        }
    }

    /** Повторная транскрибация существующей сессии (кнопка «Транскрибировать» в истории).
     *  Переиспользует уже загруженную модель для коротких записей, воркер — для длинных. */
    fun retryTranscription(sessionId: String) {
        // Пункт 1: жёсткая проверка готовности модели перед транскрибацией.
        val readinessError = checkModelReadiness()
        if (readinessError != null) {
            com.example.transcriber.ui.showGoldToast(context, readinessError, Toast.LENGTH_LONG)
            return
        }
        scope.launch {
            val session = repo.getById(sessionId)
            if (session == null) {
                com.example.transcriber.ui.showGoldToast(context, "Запись не найдена", Toast.LENGTH_SHORT)
                return@launch
            }
            // Источник аудио: локальный файл (m4a/wav) либо сохранённый uri исходного файла.
            val sourceUri: Uri = AudioCompressor.playableAudioFile(context, sessionId)?.let { Uri.fromFile(it) }
                ?: session.sourceUri?.let { Uri.parse(it) }
                ?: run {
                    repo.updateStatus(sessionId, TranscriptionStatus.ERROR, "Аудиофайл не найден")
                    com.example.transcriber.ui.showGoldToast(context, "Аудиофайл не найден для повторной транскрибации", Toast.LENGTH_LONG)
                    return@launch
                }
            TranscriptionForegroundService.start(context, "Транскрибация…")
            val info = withContext(Dispatchers.IO) { runCatching { AudioProcessor.inspectAudio(context, sourceUri) } }
            if (info.isFailure) {
                repo.updateStatus(sessionId, TranscriptionStatus.ERROR, "Не удалось прочитать аудио")
                if (!isRecording) TranscriptionForegroundService.stop(context)
                return@launch
            }
            val durationUs = info.getOrThrow().durationUs
            if (durationUs / 1000 < SegmentationConfig.ON_AIR_THRESHOLD_MS) {
                // ON-AIR: синхронный инференс по чанкам уже загруженной моделью.
                repo.updateStatus(sessionId, TranscriptionStatus.TRANSCRIBING)
                val chunks = ((durationUs + CHUNK_DURATION_US - 1) / CHUNK_DURATION_US).toInt().coerceAtLeast(1)
                repo.updateProgress(sessionId, 0, chunks)
                val text = withContext(Dispatchers.IO) {
                    transcribeAudioFile(context, sourceUri, engine, melExtractor) { current, total ->
                        scope.launch { repo.updateProgress(sessionId, current, total) }
                        val pct = if (total > 0) current * 100 / total else 0
                        TranscriptionForegroundService.updateStage(context, "Фрагмент $current/$total", pct)
                    }
                }
                repo.updateStatus(sessionId, TranscriptionStatus.SAVING)
                repo.finalizeTranscript(sessionId, text, TranscriptionStatus.COMPLETED)
                if (!isRecording) TranscriptionForegroundService.stop(context)
                scope.launch(Dispatchers.IO) { AudioCompressor.compressWavToAac(context, sessionId) }
            } else {
                // BATCH: фоновый воркер (переживает сворачивание приложения).
                repo.updateStatus(sessionId, TranscriptionStatus.TRANSCRIBING)
                TranscriptionWorker.enqueue(context, sessionId, sourceUri, selectedModel, userId)
                TranscriptionForegroundService.stop(context)
            }
        }
    }

    fun startRecording() {
        // Пункт 1: проверка готовности модели перед стартом
        val readinessError = checkModelReadiness()
        if (readinessError != null) {
            com.example.transcriber.ui.showGoldToast(context, readinessError, Toast.LENGTH_LONG)
            return
        }
        // Пункт 2/3: пока идёт транскрибация — новый запуск запрещён.
        if (isTranscribing) {
            com.example.transcriber.ui.showGoldToast(context, "Идёт транскрибация, подождите…", Toast.LENGTH_SHORT)
            return
        }
        if (activeSession != null && activeSession.statusEnum != TranscriptionStatus.RECORDING) return
        val sessionId = UUID.randomUUID().toString()
        scope.launch {
            repo.createSession(sessionId, "MIC", null, 0L, userId, selectedModel)
            try {
                RecordingController.start(context, sessionId, ::updateAmplitude) { finishRecording() }
                isRecording = true
                repo.updateStatus(sessionId, TranscriptionStatus.RECORDING)
                // Уведомление о записи управляется RecordingService (foregroundServiceType=microphone),
                // которое стартует внутри RecordingController. Доп. сервис не нужен.
            } catch (error: IllegalStateException) {
                repo.updateStatus(sessionId, TranscriptionStatus.ERROR, error.message)
            }
        }
    }

    val requestPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { grants ->
        if (grants[Manifest.permission.RECORD_AUDIO] == true) startRecording()
        else com.example.transcriber.ui.showGoldToast(context, "Разрешите доступ к микрофону для записи", Toast.LENGTH_SHORT)
    }

    fun requestNewRecording() {
        val micGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        val notifGranted = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        if (!micGranted || !notifGranted) {
            requestPermission.launch(arrayOf(Manifest.permission.RECORD_AUDIO, Manifest.permission.POST_NOTIFICATIONS))
        } else {
            startRecording()
        }
    }

    val selectAudio = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null && isModelLoaded) {
            scope.launch {
                val info = withContext(Dispatchers.IO) { runCatching { AudioProcessor.inspectAudio(context, uri) } }
                if (info.isFailure) {
                    com.example.transcriber.ui.showGoldToast(context, "Файл не принят: ${info.exceptionOrNull()?.message ?: "не удалось прочитать"}", Toast.LENGTH_SHORT)
                    return@launch
                }
                val durationUs = info.getOrThrow().durationUs
                val ratio = if (benchmarkRatio > 0f) benchmarkRatio else 1f
                pendingFileUri = uri
                pendingFileDuration = durationUs
                pendingFileName = uri.lastPathSegment?.substringAfterLast('/') ?: "Аудиофайл"
                estimatedMinutes = ((durationUs / 1_000_000L) * ratio / 60).toInt().coerceAtLeast(1)
            }
        }
    }

    /** Запуск транскрибации выбранного файла. On-air для коротких, воркер для длинных. */
    fun startFileTranscription(sourceLabel: String = "FILE") {
        // Пункт 1: проверка готовности модели
        val readinessError = checkModelReadiness()
        if (readinessError != null) {
            com.example.transcriber.ui.showGoldToast(context, readinessError, Toast.LENGTH_LONG)
            return
        }
        val uri = pendingFileUri ?: return
        val durationMs = pendingFileDuration / 1000
        val sessionId = UUID.randomUUID().toString()
        val name = pendingFileName ?: "Аудиофайл"
        pendingFileUri = null
        pendingFileName = null
        scope.launch {
            repo.createSession(sessionId, sourceLabel, name, durationMs, userId, selectedModel, sourceUri = uri.toString())
            // Пункт 4: foreground-уведомление при транскрибации
            TranscriptionForegroundService.start(context, "Транскрибация…")
            if (durationMs < SegmentationConfig.ON_AIR_THRESHOLD_MS) {
                // ON-AIR: синхронный инференс по чанкам, как раньше.
                repo.updateStatus(sessionId, TranscriptionStatus.TRANSCRIBING)
                val chunks = ((pendingFileDuration + CHUNK_DURATION_US - 1) / CHUNK_DURATION_US).toInt()
                repo.updateProgress(sessionId, 0, chunks)
                val text = withContext(Dispatchers.IO) {
                    transcribeAudioFile(context, uri, engine, melExtractor) { current, total ->
                        scope.launch { repo.updateProgress(sessionId, current, total) }
                        val pct = if (total > 0) current * 100 / total else 0
                        TranscriptionForegroundService.updateStage(context, "Фрагмент $current/$total", pct)
                    }
                }
                repo.updateStatus(sessionId, TranscriptionStatus.SAVING)
                repo.finalizeTranscript(sessionId, text, TranscriptionStatus.COMPLETED)
                if (!isRecording) TranscriptionForegroundService.stop(context)
                CompletionFeedback.play(context)
                // Фоновая конвертация WAV → AAC
                scope.launch(Dispatchers.IO) {
                    AudioCompressor.compressWavToAac(context, sessionId)
                }
            } else {
                // BATCH: фоновый воркер.
                repo.updateStatus(sessionId, TranscriptionStatus.TRANSCRIBING)
                TranscriptionWorker.enqueue(context, sessionId, uri, selectedModel, userId)
                // Воркер показывает собственное уведомление; гасим переходный сервис.
                TranscriptionForegroundService.stop(context)
            }
        }
    }

    fun cancelPendingFile() {
        pendingFileUri = null
        pendingFileDuration = 0L
        pendingFileName = null
        estimatedMinutes = 0
    }

    // Текущий статус для StatusPanel.
    val statusInfo = activeSession?.let { s ->
        if (isTranscribing && s.statusEnum == TranscriptionStatus.RECORDING) {
            // Пункт 2: сразу после Stop, пока БД ещё не обновила статус — показываем «Транскрибация…».
            Triple(TranscriptionStatus.TRANSCRIBING, "Транскрибация…", s)
        } else {
            val msg = when (s.statusEnum) {
                TranscriptionStatus.TRANSCRIBING -> if (s.progressTotal > 0) "Фрагмент ${s.progressCurrent}/${s.progressTotal}" else "Обработка…"
                TranscriptionStatus.ERROR -> s.errorMessage
                else -> null
            }
            Triple(s.statusEnum, msg, s)
        }
    } ?: if (isTranscribing) Triple(TranscriptionStatus.TRANSCRIBING, "Транскрибация…", null) else null

    // Пункт 2: Единая логика кнопки «Назад» — везде возвращает назад, выход по двойному тапу на Home.
    val backPressedTime = remember { mutableStateOf(0L) }
    val activity = context as android.app.Activity
    BackHandler {
        val now = System.currentTimeMillis()
        when (screen) {
            is Screen.Home -> {
                if (now - backPressedTime.value < 3000) {
                    activity.finishAffinity()
                } else {
                    backPressedTime.value = now
                    com.example.transcriber.ui.showGoldToast(context, "Нажмите «Назад» ещё раз для выхода", Toast.LENGTH_SHORT)
                }
            }
            is Screen.Settings -> onScreenChange(Screen.Home)
            is Screen.Account -> onScreenChange(Screen.Settings)
            is Screen.About -> onScreenChange(Screen.Settings)
            is Screen.More -> onScreenChange(Screen.Home)
            is Screen.History -> onScreenChange(Screen.Home)
            is Screen.Dictaphone -> onScreenChange(Screen.Home)
            is Screen.Detail -> onScreenChange(Screen.History)
            is Screen.Text -> onScreenChange(Screen.Home)
            is Screen.Onboarding -> { /* блокируем выход с онбординга */ }
        }
    }

    // ---------- Навигация ----------
    when (screen) {
        is Screen.Settings -> {
            // Управление моделями перенесено из AccountScreen — скачивание/удаление прямо в настройках.
            val downloader = remember { ModelDownloader(context) }
            var isSmallDl by remember { mutableStateOf(ModelStorage.isModelDownloaded(context, ModelStorage.SMALL_MODEL)) }
            var isLargeDl by remember { mutableStateOf(ModelStorage.isModelDownloaded(context, ModelStorage.LARGE_MODEL)) }
            var smallState by remember { mutableStateOf(com.example.transcriber.ui.DownloadState.IDLE) }
            var largeState by remember { mutableStateOf(com.example.transcriber.ui.DownloadState.IDLE) }
            var smallProgress by remember { mutableStateOf(0f) }
            var largeProgress by remember { mutableStateOf(0f) }
            var smallDl by remember { mutableStateOf(0L) }; var smallTotal by remember { mutableStateOf(0L) }
            var largeDl by remember { mutableStateOf(0L) }; var largeTotal by remember { mutableStateOf(0L) }
            var smallSpeed by remember { mutableStateOf(0L) }; var smallEta by remember { mutableStateOf(0L) }
            var largeSpeed by remember { mutableStateOf(0L) }; var largeEta by remember { mutableStateOf(0L) }
            var dlError by remember { mutableStateOf<String?>(null) }
            var activeDl by remember { mutableStateOf<String?>(null) }
            var downloadJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }

            fun doDownload(modelName: String) {
                if (activeDl != null) return
                activeDl = modelName; dlError = null
                isDownloading = true
                val isSmall = modelName == ModelStorage.SMALL_MODEL
                if (isSmall) smallState = com.example.transcriber.ui.DownloadState.CONNECTING
                else largeState = com.example.transcriber.ui.DownloadState.CONNECTING
                val displayName = if (isSmall) AppStrings.get(appLanguage, "model_small") else AppStrings.get(appLanguage, "model_large")
                TranscriptionForegroundService.start(context, "Скачивание модели $displayName…")
                downloadJob = scope.launch {
                    val r = downloader.download(modelName) { p, d, t, s, e ->
                        if (isSmall) { smallState = com.example.transcriber.ui.DownloadState.DOWNLOADING; smallProgress = p; smallDl = d; smallTotal = t; smallSpeed = s; smallEta = e }
                        else { largeState = com.example.transcriber.ui.DownloadState.DOWNLOADING; largeProgress = p; largeDl = d; largeTotal = t; largeSpeed = s; largeEta = e }
                        val pct = if (t > 0) (p * 100).toInt() else 0
                        TranscriptionForegroundService.updateStage(context, "Скачивание $displayName: $pct%", pct)
                    }
                    activeDl = null
                    isDownloading = false
                    when (r) {
                        is ModelDownloader.DownloadResult.Success -> {
                            if (isSmall) { smallState = com.example.transcriber.ui.DownloadState.COMPLETED; isSmallDl = true }
                            else { largeState = com.example.transcriber.ui.DownloadState.COMPLETED; isLargeDl = true }
                            val newModel = if (isSmall) SMALL_MODEL else LARGE_MODEL
                            selectedModel = newModel
                            prefs.edit().putString("model", newModel).apply()
                            com.example.transcriber.ui.showGoldToast(context, AppStrings.get(appLanguage, "model_downloaded_selected", displayName), Toast.LENGTH_SHORT)
                            CompletionFeedback.play(context)
                        }
                        is ModelDownloader.DownloadResult.Error -> { dlError = r.message; if (isSmall) smallState = com.example.transcriber.ui.DownloadState.ERROR else largeState = com.example.transcriber.ui.DownloadState.ERROR }
                        ModelDownloader.DownloadResult.Cancelled -> { if (isSmall) smallState = com.example.transcriber.ui.DownloadState.CANCELLED else largeState = com.example.transcriber.ui.DownloadState.CANCELLED }
                    }
                    if (!isModelLoading && !isRecording && activeSession == null) {
                        TranscriptionForegroundService.stop(context)
                    }
                }
            }

            SettingsScreen(
                selectedModel = selectedModel, selectedTheme = selectedTheme, modelStatus = modelStatus, isModelLoaded = isModelLoaded,
                isSmallDownloaded = isSmallDl, isLargeDownloaded = isLargeDl,
                smallModelSize = ModelStorage.modelSizeBytes(context, ModelStorage.SMALL_MODEL),
                largeModelSize = ModelStorage.modelSizeBytes(context, ModelStorage.LARGE_MODEL),
                smallModelState = smallState, largeModelState = largeState,
                smallProgress = smallProgress, smallDownloaded = smallDl, smallTotal = smallTotal, smallSpeed = smallSpeed, smallEta = smallEta,
                largeProgress = largeProgress, largeDownloaded = largeDl, largeTotal = largeTotal, largeSpeed = largeSpeed, largeEta = largeEta,
                downloadError = dlError,
                scope = scope,
                onBack = { onScreenChange(Screen.Home) }, onThemeSelected = onThemeSelected,
                onModelSelected = { model ->
                    val modelFileName = if (model == SMALL_MODEL) ModelStorage.SMALL_MODEL else ModelStorage.LARGE_MODEL
                    if (ModelStorage.isModelDownloaded(context, modelFileName) && model != selectedModel) {
                        selectedModel = model; isModelLoaded = false; isModelLoading = true
                        modelStatus = if (model == SMALL_MODEL) AppStrings.get(appLanguage, "model_loading_small") else AppStrings.get(appLanguage, "model_loading_large")
                        prefs.edit().putString("model", model).apply()
                        onScreenChange(Screen.Home); loadModel(model)
                    }
                },
                onDownloadSmall = { doDownload(ModelStorage.SMALL_MODEL) },
                onDownloadLarge = { doDownload(ModelStorage.LARGE_MODEL) },
                onCancelDownload = {
                    downloadJob?.cancel()
                    downloadJob = null
                    activeDl = null
                    isDownloading = false
                    if (smallState == com.example.transcriber.ui.DownloadState.DOWNLOADING || smallState == com.example.transcriber.ui.DownloadState.CONNECTING)
                        smallState = com.example.transcriber.ui.DownloadState.CANCELLED
                    if (largeState == com.example.transcriber.ui.DownloadState.DOWNLOADING || largeState == com.example.transcriber.ui.DownloadState.CONNECTING)
                        largeState = com.example.transcriber.ui.DownloadState.CANCELLED
                    TranscriptionForegroundService.stop(context)
                },
                onRetryDownload = { doDownload(activeDl ?: ModelStorage.SMALL_MODEL) },
                onDeleteSmall = {
                    ModelStorage.deleteModel(context, ModelStorage.SMALL_MODEL)
                    isSmallDl = false; smallState = com.example.transcriber.ui.DownloadState.IDLE
                    if (selectedModel == SMALL_MODEL) { isModelLoaded = false; modelStatus = AppStrings.get(appLanguage, "model_deleted") }
                },
                onDeleteLarge = {
                    ModelStorage.deleteModel(context, ModelStorage.LARGE_MODEL)
                    isLargeDl = false; largeState = com.example.transcriber.ui.DownloadState.IDLE
                    if (selectedModel == LARGE_MODEL) { isModelLoaded = false; modelStatus = AppStrings.get(appLanguage, "model_deleted") }
                },
                onOpenLink = { url ->
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                },
                onOpenAbout = { onScreenChange(Screen.About) },
                onSignOut = onSignOut,
                onOpenAccount = { onScreenChange(Screen.Account) },
                onOpenMore = { onScreenChange(Screen.More) },
                onOpenHistory = { onScreenChange(Screen.History) },
                appLanguage = appLanguage,
                onLanguageSelected = onLanguageSelected
            )
        }
        is Screen.Account -> {
            com.example.transcriber.ui.AccountScreen(
                user = currentUser,
                onSignOut = onSignOut,
                onDeleteAccount = {
                    scope.launch {
                        val r = authManager.deleteAccount()
                        if (r.isSuccess) { onSignOut() }
                        else com.example.transcriber.ui.showGoldToast(context, "Не удалось удалить: ${r.exceptionOrNull()?.message}", Toast.LENGTH_LONG)
                    }
                },
                onBack = { onScreenChange(Screen.Settings) }
            )
        }
        is Screen.History -> HistoryScreen(
            sessions = sessions,
            isLoading = false,
            filesExist = { id -> repo.filesExist(id) },
            onOpenSession = { id -> onScreenChange(Screen.Detail(id)) },
            onDeleteSession = { id ->
                scope.launch {
                    repo.deleteSession(id)
                    com.example.transcriber.ui.showGoldToast(context, "Сессия удалена", Toast.LENGTH_SHORT)
                }
            },
            onRetryTranscription = { id -> retryTranscription(id) },
            canRetry = { session ->
                AudioCompressor.playableAudioFile(context, session.id) != null || !session.sourceUri.isNullOrEmpty()
            },
            onDeleteSessions = { ids ->
                scope.launch {
                    ids.forEach { repo.deleteSession(it) }
                    com.example.transcriber.ui.showGoldToast(context, "Удалено записей: ${ids.size}", Toast.LENGTH_SHORT)
                }
            },
            onRenameSession = { id, name ->
                scope.launch {
                    repo.renameSession(id, name)
                    com.example.transcriber.ui.showGoldToast(context, "Сессия переименована", Toast.LENGTH_SHORT)
                }
            },
            onBack = { onScreenChange(Screen.Home) },
            onNewRecording = { onScreenChange(Screen.Home) },
            onOpenMore = { onScreenChange(Screen.More) },
            onOpenSettings = { onScreenChange(Screen.Settings) }
        )
        Screen.Onboarding -> {
            OnboardingGate(
                engine = engine,
                melExtractor = melExtractor,
                repo = repo,
                userId = userId,
                onDone = {
                    prefs.edit().putBoolean("onboarding_done", true).apply()
                    onScreenChange(Screen.Home)
                }
            )
        }
        is Screen.Dictaphone -> DictaphoneScreen(
            onPick = { uri ->
                // Перенаправляем выбор записи диктофона в тот же флоу, что и обычный файл.
                scope.launch {
                    val info = withContext(Dispatchers.IO) { runCatching { AudioProcessor.inspectAudio(context, uri) } }
                    if (info.isFailure) {
                        com.example.transcriber.ui.showGoldToast(context, "Не удалось прочитать: ${info.exceptionOrNull()?.message}", Toast.LENGTH_SHORT)
                        return@launch
                    }
                    pendingFileUri = uri
                    pendingFileDuration = info.getOrThrow().durationUs
                    pendingFileName = uri.lastPathSegment?.substringAfterLast('/') ?: "Запись диктофона"
                    estimatedMinutes = ((pendingFileDuration / 1_000_000L) / 60).toInt().coerceAtLeast(1)
                    onScreenChange(Screen.Home)
                }
            },
            onBack = { onScreenChange(Screen.Home) }
        )
        is Screen.Detail -> {
            val sid = screen.sessionId
            val session by repo.observeSession(sid).collectAsState(initial = null)
            val transcript = remember(session?.id, session?.statusEnum) {
                if (session != null && session!!.statusEnum == TranscriptionStatus.COMPLETED)
                    FileStorage.readTranscript(context, sid) else ""
            }
            SessionDetailScreen(
                session = session,
                transcriptText = transcript,
                filesExist = repo.filesExist(sid),
                onBack = { onScreenChange(Screen.History) },
                onDelete = {
                    scope.launch {
                        repo.deleteSession(sid)
                        com.example.transcriber.ui.showGoldToast(context, "Сессия удалена", Toast.LENGTH_SHORT)
                        onScreenChange(Screen.History)
                    }
                },
                onNewRecording = { onScreenChange(Screen.Home) },
                onRenameSession = { id, name ->
                    scope.launch {
                        repo.renameSession(id, name)
                        com.example.transcriber.ui.showGoldToast(context, "Сессия переименована", Toast.LENGTH_SHORT)
                    }
                },
                sessionNumber = sessions.indexOfFirst { it.id == sid }.let { if (it >= 0) it + 1 else 0 }
            )
        }
        is Screen.Text -> {
            val sid = screen.sessionId
            val text = remember(sid) { FileStorage.readTranscript(context, sid) }
            TextOverlay(
                transcriptionResult = text,
                onCopy = {
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    clipboard.setPrimaryClip(ClipData.newPlainText("transcription", text))
                    com.example.transcriber.ui.showGoldToast(context, "Текст скопирован", Toast.LENGTH_SHORT)
                },
                onNewRecording = {
                    onScreenChange(Screen.Home)
                },
                onBack = { onScreenChange(Screen.Home) }
            )
        }
        Screen.About -> AboutScreen(onBack = { onScreenChange(Screen.Settings) })
        Screen.More -> MoreScreen(
            onBack = { onScreenChange(Screen.Home) },
            onOpenAbout = { onScreenChange(Screen.About) },
            onOpenSettings = { onScreenChange(Screen.Settings) },
            onOpenHistory = { onScreenChange(Screen.History) }
        )
        Screen.Home -> HomeScreen(
            selectedModel = selectedModel,
            selectedLanguage = selectedLanguage,
            modelStatus = modelStatus,
            isModelLoaded = isModelLoaded,
            isModelLoading = isModelLoading,
            isRecording = isRecording,
            isTranscribing = isTranscribing,
            recordingSeconds = recordingSeconds,
            amplitudes = amplitudes,
            activeStatus = statusInfo?.first,
            activeStatusMessage = statusInfo?.second,
            activeProgressCurrent = statusInfo?.third?.progressCurrent ?: 0,
            activeProgressTotal = statusInfo?.third?.progressTotal ?: 0,
            recentSessions = sessions.take(5),
            pendingFileUri = pendingFileUri,
            pendingFileDuration = pendingFileDuration,
            estimatedMinutes = estimatedMinutes,
            pendingFileName = pendingFileName,
            hasPendingFile = pendingFileUri != null,
            onOpenSettings = { onScreenChange(Screen.Settings) },
            onOpenHistory = { onScreenChange(Screen.History) },
            onOpenMore = { onScreenChange(Screen.More) },
            onOpenDictaphone = { onScreenChange(Screen.Dictaphone) },
            onSignOut = onSignOut,
            onLoadModel = { loadModel(selectedModel) },
            onRecord = {
                // Пункт 2/3: во время транскрибации блокируем запуск новой записи.
                if (isTranscribing) return@HomeScreen
                // Пункт 2: если идёт активная транскрибация (не запись) — открываем экран статуса
                if (activeSession != null && activeSession.statusEnum != TranscriptionStatus.RECORDING && !isRecording) {
                    onScreenChange(Screen.Detail(activeSession.id))
                    return@HomeScreen
                }
                // Во время записи — останавливаем
                if (isRecording) {
                    finishRecording()
                    return@HomeScreen
                }
                // Пункт 1: проверка готовности модели
                val readinessError = checkModelReadiness()
                if (readinessError != null) {
                    com.example.transcriber.ui.showGoldToast(context, readinessError, Toast.LENGTH_LONG)
                    return@HomeScreen
                }
                requestNewRecording()
            },
            onPickAudio = {
                // Пункт 1: проверка готовности модели
                val readinessError = checkModelReadiness()
                if (readinessError != null) {
                    com.example.transcriber.ui.showGoldToast(context, readinessError, Toast.LENGTH_LONG)
                    return@HomeScreen
                }
                selectAudio.launch("audio/*")
            },
            onStartFileTranscription = { startFileTranscription("FILE") },
            onCancelFile = ::cancelPendingFile,
            onOpenSession = { id -> onScreenChange(Screen.Detail(id)) },
            onStopActive = {
                if (isRecording) {
                    finishRecording()
                } else {
                    activeSession?.let { s ->
                        scope.launch {
                            TranscriptionWorker.cancel(context, s.id)
                            repo.updateStatus(s.id, TranscriptionStatus.INTERRUPTED, "Остановлено пользователем")
                        }
                    }
                }
            },
            onLanguageSelected = { lang -> selectedLanguage = lang; prefs.edit().putString("lang", lang).apply() }
        )
    }
}

// ===================== Home Screen =====================

@Composable
private fun HomeScreen(
    selectedModel: String,
    selectedLanguage: String,
    modelStatus: String,
    isModelLoaded: Boolean,
    isModelLoading: Boolean,
    isRecording: Boolean,
    isTranscribing: Boolean,
    recordingSeconds: Int,
    amplitudes: List<Float>,
    activeStatus: TranscriptionStatus?,
    activeStatusMessage: String?,
    activeProgressCurrent: Int,
    activeProgressTotal: Int,
    recentSessions: List<com.example.transcriber.db.SessionEntity>,
    pendingFileUri: Uri?,
    pendingFileDuration: Long,
    estimatedMinutes: Int,
    pendingFileName: String?,
    hasPendingFile: Boolean,
    onOpenSettings: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenMore: () -> Unit,
    onOpenDictaphone: () -> Unit,
    onSignOut: () -> Unit,
    onLoadModel: () -> Unit,
    onRecord: () -> Unit,
    onPickAudio: () -> Unit,
    onStartFileTranscription: () -> Unit,
    onCancelFile: () -> Unit,
    onOpenSession: (String) -> Unit,
    onStopActive: () -> Unit,
    onLanguageSelected: (String) -> Unit
) {
    val c = MaterialTheme.colorScheme
    // Главный экран — закреплён, без глобальной прокрутки.
    // Скроллится только блок «Последние записи» внутри своего контейнера.
    Column(
        modifier = Modifier.fillMaxSize().statusBarsPadding()
    ) {
        // Top bar: logo + wordmark + quick actions
        QazTopBar(title = "Qaztribber") {
            // Индикатор активной модели
            if (isModelLoaded) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = c.primaryContainer.copy(alpha = 0.35f)
                ) {
                    Row(
                        Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            Modifier.size(5.dp).clip(CircleShape).background(c.primary)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            if (selectedModel == SMALL_MODEL) com.example.transcriber.ui.t("model_small_short") else com.example.transcriber.ui.t("model_large_short"),
                            color = c.primary,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
                Spacer(Modifier.width(2.dp))
            }
            IconButton(onClick = onOpenHistory) { Icon(Icons.Default.History, com.example.transcriber.ui.t("nav_history"), tint = c.onSurface, modifier = Modifier.size(22.dp)) }
            IconButton(onClick = onOpenSettings) { Icon(Icons.Default.Settings, com.example.transcriber.ui.t("nav_settings"), tint = c.onSurface, modifier = Modifier.size(22.dp)) }
        }

        Column(Modifier.weight(1f).padding(horizontal = 16.dp, vertical = 8.dp)) {
            if (!isModelLoaded) {
                QazGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(com.example.transcriber.ui.t("home_local"), color = c.onSurface, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.height(2.dp))
                            Text(modelStatus, color = c.onSurfaceVariant, fontSize = 12.sp)
                        }
                        QazGoldButton(
                            text = if (isModelLoading) "…" else com.example.transcriber.ui.t("home_load"),
                            onClick = onLoadModel,
                            enabled = !isModelLoading,
                            icon = if (isModelLoading) null else Icons.Default.Check
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
            }

            // Centerpiece: gold record button with timer
            Box(Modifier.fillMaxWidth().padding(vertical = 16.dp), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    QazGoldRecordButton(
                        isRecording = isRecording,
                        enabled = isModelLoaded && !isTranscribing && (isRecording || activeStatus == null || activeStatus == TranscriptionStatus.RECORDING),
                        onClick = onRecord
                    )
                    Spacer(Modifier.height(12.dp))
                    // Секундомер записи
                    if (isRecording) {
                        Text(
                            formatTimerSeconds(recordingSeconds),
                            color = c.primary,
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 2.sp
                        )
                        Spacer(Modifier.height(6.dp))
                    }
                    Text(
                        if (isRecording) com.example.transcriber.ui.t("home_recording")
                        else if (isTranscribing) "Транскрибация…"
                        else if (isModelLoaded) com.example.transcriber.ui.t("home_ready")
                        else com.example.transcriber.ui.t("home_load_model"),
                        color = if (isRecording || isTranscribing) c.primary else c.onSurfaceVariant,
                        fontSize = 12.sp,
                        fontWeight = if (isRecording || isTranscribing) FontWeight.Bold else FontWeight.Medium,
                        letterSpacing = 1.sp
                    )
                }
            }

            // Recording sources: File + Dictaphone cards
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SourceCard(
                    icon = Icons.Default.UploadFile,
                    label = com.example.transcriber.ui.t("home_file"),
                    enabled = !isRecording && !isTranscribing && isModelLoaded && (activeStatus == null || activeStatus == TranscriptionStatus.RECORDING),
                    onClick = onPickAudio,
                    modifier = Modifier.weight(1f)
                )
                SourceCard(
                    icon = Icons.Default.GraphicEq,
                    label = com.example.transcriber.ui.t("home_dictaphone"),
                    enabled = !isRecording && !isTranscribing && isModelLoaded && (activeStatus == null || activeStatus == TranscriptionStatus.RECORDING),
                    onClick = onOpenDictaphone,
                    modifier = Modifier.weight(1f)
                )
            }

            // Pending file card with audio preview
            if (hasPendingFile) {
                Spacer(Modifier.height(10.dp))
                PendingFileCard(
                    fileUri = pendingFileUri,
                    name = pendingFileName,
                    duration = pendingFileDuration,
                    estimatedMinutes = estimatedMinutes,
                    onStart = onStartFileTranscription,
                    onCancel = onCancelFile
                )
            }

            // Language selector
            Spacer(Modifier.height(12.dp))
            QazLanguageSelector(selected = selectedLanguage, onSelect = onLanguageSelected, modifier = Modifier.fillMaxWidth())

            // Active status panel
            Spacer(Modifier.height(10.dp))
            StatusPanel(
                status = activeStatus ?: TranscriptionStatus.COMPLETED,
                message = activeStatusMessage,
                progressCurrent = activeProgressCurrent,
                progressTotal = activeProgressTotal,
                visible = activeStatus != null || isTranscribing,
                onStop = onStopActive
            )

            // Последние записи — мини-история на главном экране.
            // Блок скроллится внутри себя; глобально экран закреплён.
            if (activeStatus == null && recentSessions.isNotEmpty()) {
                Spacer(Modifier.height(16.dp))
                QazSectionHeader(icon = Icons.Default.History, title = "Последние записи")
                Spacer(Modifier.height(8.dp))
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                    recentSessions.forEachIndexed { index, session ->
                        RecentSessionRow(session, sessionNumber = index + 1, onClick = { onOpenSession(session.id) })
                        Spacer(Modifier.height(6.dp))
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
        }

        QazBottomBar(active = HomeNav.Record, onHistory = onOpenHistory, onMore = onOpenMore, onSettings = onOpenSettings)
    }
}

@Composable
private fun SourceCard(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, enabled: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val c = MaterialTheme.colorScheme
    QazGlassCard(
        modifier = modifier,
        onClick = if (enabled) onClick else null
    ) {
        Column(
            Modifier.padding(16.dp).fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(shape = RoundedCornerShape(10.dp), color = c.primary.copy(alpha = 0.08f)) {
                Icon(icon, label, tint = if (enabled) c.primary else c.onSurfaceVariant.copy(alpha = 0.3f), modifier = Modifier.padding(10.dp).size(24.dp))
            }
            Spacer(Modifier.height(8.dp))
            Text(label, color = if (enabled) c.onSurface else c.onSurfaceVariant.copy(alpha = 0.3f), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun HeaderRow(selectedModel: String, isModelLoaded: Boolean, onOpenSettings: () -> Unit, onOpenHistory: () -> Unit, onSignOut: () -> Unit) {
    val c = MaterialTheme.colorScheme
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        QazLogo(size = 34.dp)
        Spacer(Modifier.width(10.dp))
        Text(
            "Qaztribber",
            style = MaterialTheme.typography.titleLarge,
            color = c.primary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Surface(shape = RoundedCornerShape(16.dp), color = if (isModelLoaded) c.primaryContainer.copy(alpha = 0.35f) else c.surfaceVariant) {
            Text(
                if (isModelLoaded) "ЛОКАЛЬНО" else "НЕ ГОТОВО",
                fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp,
                color = if (isModelLoaded) c.primary else c.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
            )
        }
        IconButton(onClick = onOpenHistory) { Icon(Icons.Default.History, "История", tint = c.onSurface, modifier = Modifier.size(22.dp)) }
        IconButton(onClick = onOpenSettings) { Icon(Icons.Default.Settings, "Настройки", tint = c.onSurface, modifier = Modifier.size(22.dp)) }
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
                if (isModelLoading || !isModelLoaded) {
                    Spacer(Modifier.height(3.dp))
                    Text(modelStatus, color = c.inverseOnSurface.copy(alpha = 0.55f), fontSize = 12.sp)
                }
            }
            Spacer(Modifier.width(12.dp))
            if (isModelLoaded) {
                Surface(shape = RoundedCornerShape(12.dp), color = c.inverseOnSurface.copy(alpha = 0.10f)) {
                    Text("✓ Готово", color = c.inverseOnSurface, fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp))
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
private fun AudioSection(
    isRecording: Boolean, isModelLoaded: Boolean, amplitudes: List<Float>,
    onRecord: () -> Unit, onPickAudio: () -> Unit, onOpenDictaphone: () -> Unit,
    disableControls: Boolean
) {
    val c = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(24.dp), color = c.surface,
        border = androidx.compose.foundation.BorderStroke(1.dp, c.onSurface.copy(alpha = 0.15f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(14.dp)) {
            Text("Аудио", style = MaterialTheme.typography.titleLarge, color = c.onSurface)
            Spacer(Modifier.height(10.dp))
            Surface(
                shape = RoundedCornerShape(16.dp), color = c.surfaceVariant,
                border = androidx.compose.foundation.BorderStroke(1.dp, c.onSurfaceVariant.copy(alpha = 0.2f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Waveform(amplitudes, active = isRecording)
                    // Кнопка записи активна всегда, когда модель загружена:
                    // — в режиме ожидания — начать запись;
                    // — во время записи — остановить (даже если есть активная сессия-статус);
                    // — блокируется только во время фоновой транскрибации другой сессии.
                    RecordButton(isRecording, isModelLoaded && (isRecording || !disableControls), onRecord)
                    Spacer(Modifier.height(4.dp))
                    Text(if (isRecording) "Остановить" else "Запись", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = c.onSurface)
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onPickAudio, enabled = !isRecording && !disableControls && isModelLoaded,
                    modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, c.onSurfaceVariant.copy(alpha = 0.3f))
                ) {
                    Icon(Icons.Default.UploadFile, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Файл", fontSize = 12.sp)
                }
                OutlinedButton(
                    onClick = onOpenDictaphone, enabled = !isRecording && !disableControls && isModelLoaded,
                    modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, c.onSurfaceVariant.copy(alpha = 0.3f))
                ) {
                    Icon(Icons.Default.GraphicEq, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Диктофон", fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
private fun PendingFileCard(
    fileUri: Uri?,
    name: String?,
    duration: Long,
    estimatedMinutes: Int,
    onStart: () -> Unit,
    onCancel: () -> Unit
) {
    val c = MaterialTheme.colorScheme
    val context = LocalContext.current

    // Плеер предпрослушивания: инициализируется при выборе файла, сбрасывается при смене.
    var mediaPlayer by remember { mutableStateOf<MediaPlayer?>(null) }
    var isPlaying by remember { mutableStateOf(false) }
    var currentPosition by remember { mutableStateOf(0) }
    var playerDuration by remember { mutableStateOf(0) }
    var playerError by remember { mutableStateOf(false) }

    // Сброс и инициализация плеера при смене URI
    DisposableEffect(fileUri) {
        mediaPlayer?.release()
        mediaPlayer = null
        isPlaying = false
        currentPosition = 0
        playerDuration = 0
        playerError = false
        if (fileUri != null) {
            runCatching {
                MediaPlayer().apply {
                    setDataSource(context, fileUri)
                    prepare()
                    playerDuration = this.duration
                    setOnCompletionListener {
                        isPlaying = false
                        currentPosition = 0
                        seekTo(0)
                    }
                }
            }.onSuccess { mp -> mediaPlayer = mp }
             .onFailure { playerError = true }
        }
        onDispose {
            mediaPlayer?.release()
            mediaPlayer = null
            isPlaying = false
        }
    }

    // Обновление позиции во время воспроизведения
    LaunchedEffect(isPlaying) {
        while (isPlaying) {
            mediaPlayer?.let { currentPosition = it.currentPosition }
            delay(200)
        }
    }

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
                    Text(name ?: "Аудиофайл", style = MaterialTheme.typography.titleMedium, color = c.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("Длительность: ${formatDuration(duration)} · ≈${estimatedMinutes} мин",
                        fontSize = 12.sp, color = c.onSurfaceVariant, modifier = Modifier.padding(top = 2.dp))
                }
            }

            // Плеер предпрослушивания
            if (fileUri != null && !playerError && mediaPlayer != null) {
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = CircleShape,
                        color = c.primary,
                        modifier = Modifier.size(40.dp).clickable {
                            mediaPlayer?.let { mp ->
                                if (isPlaying) { mp.pause(); isPlaying = false }
                                else { mp.start(); isPlaying = true }
                            }
                        }
                    ) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Icon(
                                if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                "Play/Pause",
                                tint = c.onPrimary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Slider(
                            value = if (playerDuration > 0) currentPosition.toFloat() / playerDuration else 0f,
                            onValueChange = { fraction ->
                                mediaPlayer?.let { mp ->
                                    val newPos = (fraction * playerDuration).toInt()
                                    mp.seekTo(newPos)
                                    currentPosition = newPos
                                }
                            },
                            colors = SliderDefaults.colors(
                                thumbColor = c.primary,
                                activeTrackColor = c.primary,
                                inactiveTrackColor = c.onSurfaceVariant.copy(alpha = 0.2f)
                            )
                        )
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(formatTimerSeconds(currentPosition / 1000), color = c.onSurfaceVariant, fontSize = 11.sp)
                            Text(formatTimerSeconds(playerDuration / 1000), color = c.onSurfaceVariant, fontSize = 11.sp)
                        }
                    }
                }
            } else if (playerError) {
                Spacer(Modifier.height(8.dp))
                Text("Предпрослушивание недоступно", color = c.onSurfaceVariant, fontSize = 12.sp)
            }

            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onStart, modifier = Modifier.weight(1f).height(46.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = c.primary, contentColor = c.onPrimary)
                ) { Text("Расшифровать", fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false) }
                OutlinedButton(onClick = onCancel, modifier = Modifier.weight(1f).height(46.dp), shape = RoundedCornerShape(12.dp)) {
                    Text("Отмена", fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                }
            }
        }
    }
}

@Composable
private fun RecentSessionRow(session: com.example.transcriber.db.SessionEntity, sessionNumber: Int, onClick: () -> Unit) {
    val c = MaterialTheme.colorScheme
    val status = session.statusEnum
    Surface(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = c.surface,
        border = androidx.compose.foundation.BorderStroke(1.dp, c.onSurface.copy(alpha = 0.1f))
    ) {
        Row(Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Surface(shape = CircleShape, color = c.primary.copy(alpha = 0.1f)) {
                Icon(
                    if (session.sourceType == "MIC") Icons.Default.Mic else Icons.Default.UploadFile,
                    null, tint = c.primary, modifier = Modifier.size(18.dp).padding(3.dp)
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    session.displayTitle(sessionNumber, com.example.transcriber.ui.t("session_default_prefix")),
                    color = c.onSurface, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                    maxLines = 1, overflow = TextOverflow.Ellipsis
                )
                Text(
                    session.transcriptPreview.ifBlank { status.label },
                    color = c.onSurfaceVariant, fontSize = 11.sp,
                    maxLines = 1, overflow = TextOverflow.Ellipsis
                )
                Text(
                    "${formatDateHome(session.createdAt)} · ${formatDurationMsHome(session.durationMs)}",
                    color = c.onSurfaceVariant, fontSize = 11.sp
                )
            }
            Surface(shape = RoundedCornerShape(6.dp), color = c.primary.copy(alpha = 0.1f)) {
                Text(status.label, fontSize = 9.sp, fontWeight = FontWeight.Bold, color = c.primary,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp))
            }
        }
    }
}

private fun formatTimerSeconds(totalSeconds: Int): String {
    val s = totalSeconds.coerceAtLeast(0)
    return if (s >= 3600) "%d:%02d:%02d".format(s / 3600, (s / 60) % 60, s % 60)
    else "%d:%02d".format(s / 60, s % 60)
}

private fun formatDateHome(ts: Long): String =
    java.text.SimpleDateFormat("dd.MM HH:mm", java.util.Locale.getDefault()).format(java.util.Date(ts))

private fun formatDurationMsHome(ms: Long): String {
    val s = ms / 1000
    return if (s >= 3600) "%d:%02d:%02d".format(s / 3600, (s / 60) % 60, s % 60)
    else "%d:%02d".format(s / 60, s % 60)
}

@Composable
private fun TextOverlay(
    transcriptionResult: String,
    onCopy: () -> Unit,
    onNewRecording: () -> Unit,
    onBack: () -> Unit
) {
    val c = MaterialTheme.colorScheme
    Column(Modifier.fillMaxSize().statusBarsPadding().padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, "Назад", tint = c.onSurface) }
            Text("Текст", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.padding(start = 8.dp))
            Spacer(Modifier.weight(1f))
            IconButton(onClick = onCopy) { Icon(Icons.Default.ContentCopy, "Копировать", tint = c.primary) }
        }
        Spacer(Modifier.height(12.dp))
        Surface(shape = RoundedCornerShape(16.dp), color = c.surfaceVariant, modifier = Modifier.weight(1f).fillMaxWidth()) {
            SelectionContainer {
                Text(transcriptionResult, color = c.onSurface, fontSize = 15.sp, lineHeight = 22.sp,
                    modifier = Modifier.padding(16.dp).verticalScroll(rememberScrollState()))
            }
        }
        Spacer(Modifier.height(12.dp))
        Button(onClick = onNewRecording, modifier = Modifier.fillMaxWidth().height(46.dp),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = c.surfaceVariant, contentColor = c.onSurface)) {
            Text("Новая запись", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
        }
    }
}

@Composable
private fun SettingsScreen(
    selectedModel: String, selectedTheme: String, modelStatus: String, isModelLoaded: Boolean,
    isSmallDownloaded: Boolean, isLargeDownloaded: Boolean,
    smallModelSize: Long, largeModelSize: Long,
    smallModelState: com.example.transcriber.ui.DownloadState, largeModelState: com.example.transcriber.ui.DownloadState,
    smallProgress: Float, smallDownloaded: Long, smallTotal: Long, smallSpeed: Long, smallEta: Long,
    largeProgress: Float, largeDownloaded: Long, largeTotal: Long, largeSpeed: Long, largeEta: Long,
    downloadError: String?,
    scope: kotlinx.coroutines.CoroutineScope,
    onBack: () -> Unit, onThemeSelected: (String) -> Unit, onModelSelected: (String) -> Unit,
    onDownloadSmall: () -> Unit, onDownloadLarge: () -> Unit,
    onCancelDownload: () -> Unit, onRetryDownload: () -> Unit,
    onDeleteSmall: () -> Unit, onDeleteLarge: () -> Unit,
    onOpenLink: (String) -> Unit, onOpenAbout: () -> Unit, onSignOut: () -> Unit, onOpenAccount: () -> Unit,
    onOpenMore: () -> Unit = {}, onOpenHistory: () -> Unit = {},
    appLanguage: com.example.transcriber.ui.AppLanguage = com.example.transcriber.ui.AppLanguage.RU,
    onLanguageSelected: (com.example.transcriber.ui.AppLanguage) -> Unit = {}
) {
    val c = MaterialTheme.colorScheme
    var showDeleteSmallDialog by remember { mutableStateOf(false) }
    var showDeleteLargeDialog by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState())) {
        QazTopBar(title = com.example.transcriber.ui.t("settings_title"), onBack = onBack)
        Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
        Spacer(Modifier.height(16.dp))
        QazSectionHeader(icon = Icons.Default.Palette, title = com.example.transcriber.ui.t("settings_appearance"))
        SettingsChoice(com.example.transcriber.ui.t("settings_theme_light"), com.example.transcriber.ui.t("settings_theme_light_desc"), selectedTheme == LIGHT_THEME, Icons.Default.LightMode) { onThemeSelected(LIGHT_THEME) }
        SettingsChoice(com.example.transcriber.ui.t("settings_theme_dark"), com.example.transcriber.ui.t("settings_theme_dark_desc"), selectedTheme == DARK_THEME, Icons.Default.DarkMode) { onThemeSelected(DARK_THEME) }
        SettingsChoice(com.example.transcriber.ui.t("settings_theme_system"), com.example.transcriber.ui.t("settings_theme_system_desc"), selectedTheme == SYSTEM_THEME, Icons.Default.Settings) { onThemeSelected(SYSTEM_THEME) }
        Spacer(Modifier.height(12.dp))
        QazSectionHeader(icon = Icons.Default.Language, title = com.example.transcriber.ui.t("settings_language"))
        SettingsChoice("Русский", "Русский язык интерфейса", appLanguage == com.example.transcriber.ui.AppLanguage.RU, Icons.Default.Language) { onLanguageSelected(com.example.transcriber.ui.AppLanguage.RU) }
        SettingsChoice("Қазақша", "Қазақша интерфейс тілі", appLanguage == com.example.transcriber.ui.AppLanguage.KK, Icons.Default.Language) { onLanguageSelected(com.example.transcriber.ui.AppLanguage.KK) }
        Spacer(Modifier.height(20.dp))
        QazSectionHeader(icon = Icons.Default.GraphicEq, title = com.example.transcriber.ui.t("settings_models"))
        com.example.transcriber.ui.ModelManagementCard(
            title = com.example.transcriber.ui.t("model_small"),
            subtitle = com.example.transcriber.ui.t("model_small_subtitle"),
            isDownloaded = isSmallDownloaded,
            sizeBytes = smallModelSize,
            state = smallModelState,
            progress = smallProgress, downloadedBytes = smallDownloaded, totalBytes = smallTotal,
            speedBps = smallSpeed, etaSec = smallEta,
            errorMessage = downloadError,
            isActive = isSmallDownloaded && selectedModel == SMALL_MODEL,
            onSelect = if (isSmallDownloaded) { { onModelSelected(SMALL_MODEL) } } else null,
            onDownload = onDownloadSmall,
            onCancel = onCancelDownload,
            onRetry = onRetryDownload,
            onDelete = { showDeleteSmallDialog = true }
        )
        com.example.transcriber.ui.ModelManagementCard(
            title = com.example.transcriber.ui.t("model_large"),
            subtitle = com.example.transcriber.ui.t("model_large_subtitle"),
            isDownloaded = isLargeDownloaded,
            sizeBytes = largeModelSize,
            state = largeModelState,
            progress = largeProgress, downloadedBytes = largeDownloaded, totalBytes = largeTotal,
            speedBps = largeSpeed, etaSec = largeEta,
            errorMessage = downloadError,
            isActive = isLargeDownloaded && selectedModel == LARGE_MODEL,
            onSelect = if (isLargeDownloaded) { { onModelSelected(LARGE_MODEL) } } else null,
            onDownload = onDownloadLarge,
            onCancel = onCancelDownload,
            onRetry = onRetryDownload,
            onDelete = { showDeleteLargeDialog = true }
        )
        Spacer(Modifier.height(20.dp))
        QazSectionHeader(icon = Icons.Default.Person, title = com.example.transcriber.ui.t("settings_account"))
        Spacer(Modifier.height(8.dp))
        Surface(
            modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp).clickable(onClick = onOpenAccount),
            shape = RoundedCornerShape(20.dp), color = c.surface,
            border = androidx.compose.foundation.BorderStroke(1.dp, c.onSurface.copy(alpha = 0.15f))
        ) {
            Row(Modifier.padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Person, null, tint = c.primary)
                Column(Modifier.weight(1f).padding(start = 13.dp)) {
                    Text(com.example.transcriber.ui.t("settings_profile"), fontWeight = FontWeight.SemiBold, color = c.onSurface)
                    Text(com.example.transcriber.ui.t("settings_account_desc"), color = c.onSurfaceVariant, fontSize = 13.sp, modifier = Modifier.padding(top = 2.dp))
                }
                Icon(Icons.Default.ChevronRight, null, tint = c.onSurfaceVariant, modifier = Modifier.size(20.dp))
            }
        }
        Surface(
            modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp).clickable(onClick = onSignOut),
            shape = RoundedCornerShape(20.dp), color = c.surface,
            border = androidx.compose.foundation.BorderStroke(1.dp, c.onSurface.copy(alpha = 0.15f))
        ) {
            Row(Modifier.padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Logout, null, tint = c.primary)
                Column(Modifier.weight(1f).padding(start = 13.dp)) {
                    Text(com.example.transcriber.ui.t("settings_signout"), fontWeight = FontWeight.SemiBold, color = c.onSurface)
                    Text(com.example.transcriber.ui.t("settings_signout_desc"), color = c.onSurfaceVariant, fontSize = 13.sp, modifier = Modifier.padding(top = 2.dp))
                }
            }
        }
        Spacer(Modifier.height(20.dp))
        QazSectionHeader(icon = Icons.Default.Compress, title = com.example.transcriber.ui.t("settings_storage"))
        Spacer(Modifier.height(8.dp))
        val context = LocalContext.current
        var audioSize by remember { mutableStateOf(FileStorage.totalAudioSizeBytes(context)) }
        var showCleanAudioDialog by remember { mutableStateOf(false) }
        SettingsLinkCard(
            com.example.transcriber.ui.t("settings_clean_audio"),
            com.example.transcriber.ui.t("settings_clean_audio_desc", formatBytes(audioSize)),
            Icons.Default.GraphicEq
        ) { showCleanAudioDialog = true }
        var isCompressing by remember { mutableStateOf(false) }
        SettingsLinkCard(
            com.example.transcriber.ui.t("settings_compress"),
            if (isCompressing) com.example.transcriber.ui.t("settings_compressing") else com.example.transcriber.ui.t("settings_compress_desc"),
            Icons.Default.Compress
        ) {
            if (!isCompressing) {
                isCompressing = true
                scope.launch(Dispatchers.IO) {
                    val count = AudioCompressor.compressAllWav(context)
                    isCompressing = false
                    audioSize = FileStorage.totalAudioSizeBytes(context)
                    withContext(Dispatchers.Main) {
                        com.example.transcriber.ui.showGoldToast(context, AppStrings.get(appLanguage, "settings_compressed", count), Toast.LENGTH_SHORT)
                    }
                }
            }
        }
        if (showCleanAudioDialog) {
            androidx.compose.material3.AlertDialog(
                onDismissRequest = { showCleanAudioDialog = false },
                title = { Text(com.example.transcriber.ui.t("settings_delete_all_audio")) },
                text = { Text(com.example.transcriber.ui.t("settings_delete_all_audio_text")) },
                confirmButton = {
                    androidx.compose.material3.TextButton(onClick = {
                        showCleanAudioDialog = false
                        val count = FileStorage.deleteAllAudio(context)
                        audioSize = 0L
                        com.example.transcriber.ui.showGoldToast(context, AppStrings.get(appLanguage, "settings_deleted_files", count), Toast.LENGTH_SHORT)
                    }) { Text(com.example.transcriber.ui.t("delete"), color = c.error) }
                },
                dismissButton = {
                    androidx.compose.material3.TextButton(onClick = { showCleanAudioDialog = false }) { Text(com.example.transcriber.ui.t("cancel")) }
                }
            )
        }
        Spacer(Modifier.height(20.dp))
        QazSectionHeader(icon = Icons.Default.Info, title = com.example.transcriber.ui.t("settings_about_project"))
        Spacer(Modifier.height(8.dp))
        SettingsLinkCard(com.example.transcriber.ui.t("settings_about"), com.example.transcriber.ui.t("settings_about_desc"), Icons.Default.Info) { onOpenAbout() }
        SettingsLinkCard(com.example.transcriber.ui.t("settings_news"), com.example.transcriber.ui.t("settings_news_desc"), Icons.Default.Notifications) { onOpenLink("https://t.me/nursnurlan") }
        }
        Spacer(Modifier.height(16.dp))
        QazBottomBar(active = HomeNav.Settings, onHistory = onOpenHistory, onMore = onOpenMore, onSettings = { })
    }
    if (showDeleteSmallDialog) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showDeleteSmallDialog = false },
            title = { Text(com.example.transcriber.ui.t("model_delete_small")) },
            text = { Text(com.example.transcriber.ui.t("model_delete_text", com.example.transcriber.ui.formatMb(smallModelSize))) },
            confirmButton = {
                androidx.compose.material3.TextButton(onClick = { showDeleteSmallDialog = false; onDeleteSmall() }) {
                    Text(com.example.transcriber.ui.t("delete"), color = c.error)
                }
            },
            dismissButton = { androidx.compose.material3.TextButton(onClick = { showDeleteSmallDialog = false }) { Text(com.example.transcriber.ui.t("cancel")) } }
        )
    }
    if (showDeleteLargeDialog) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showDeleteLargeDialog = false },
            title = { Text(com.example.transcriber.ui.t("model_delete_large")) },
            text = { Text(com.example.transcriber.ui.t("model_delete_text", com.example.transcriber.ui.formatMb(largeModelSize))) },
            confirmButton = {
                androidx.compose.material3.TextButton(onClick = { showDeleteLargeDialog = false; onDeleteLarge() }) {
                    Text(com.example.transcriber.ui.t("delete"), color = c.error)
                }
            },
            dismissButton = { androidx.compose.material3.TextButton(onClick = { showDeleteLargeDialog = false }) { Text(com.example.transcriber.ui.t("cancel")) } }
        )
    }
}

@Composable
private fun SettingsLinkCard(title: String, subtitle: String, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    val c = MaterialTheme.colorScheme
    Card(
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp).clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = c.surface), shape = RoundedCornerShape(20.dp),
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
private fun SettingsChoice(title: String, subtitle: String, selected: Boolean, icon: androidx.compose.ui.graphics.vector.ImageVector, dimmed: Boolean = false, onClick: () -> Unit) {
    val c = MaterialTheme.colorScheme
    Card(
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp).clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = if (dimmed) c.surface.copy(alpha = 0.5f) else if (selected) c.surfaceVariant else c.surface),
        shape = RoundedCornerShape(20.dp), elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = if (dimmed) androidx.compose.foundation.BorderStroke(1.dp, c.onSurfaceVariant.copy(alpha = 0.1f))
                 else if (selected) androidx.compose.foundation.BorderStroke(1.dp, c.primary.copy(alpha = 0.4f))
                 else androidx.compose.foundation.BorderStroke(1.dp, c.onSurface.copy(alpha = 0.15f))
    ) {
        Row(Modifier.padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = if (dimmed) c.onSurfaceVariant.copy(alpha = 0.4f) else c.primary)
            Column(Modifier.weight(1f).padding(start = 13.dp)) {
                Text(title, fontWeight = FontWeight.SemiBold, color = if (dimmed) c.onSurfaceVariant.copy(alpha = 0.5f) else c.onSurface)
                Text(subtitle, color = c.onSurfaceVariant, fontSize = 13.sp, modifier = Modifier.padding(top = 2.dp))
            }
            Box(Modifier.size(24.dp).clip(CircleShape).background(if (selected && !dimmed) c.primary else Color.Transparent)
                .border(2.dp, if (selected && !dimmed) c.primary else c.onSurfaceVariant.copy(alpha = 0.2f), CircleShape)) {
                if (selected && !dimmed) Icon(Icons.Default.Check, null, tint = c.onPrimary, modifier = Modifier.size(16.dp).align(Alignment.Center))
            }
        }
    }
}

@Composable
private fun Waveform(amplitudes: List<Float>, active: Boolean) {
    val c = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth().height(56.dp).padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically
    ) {
        amplitudes.forEachIndexed { index, value ->
            val height by animateFloatAsState(if (active) value * 48f else if (index % 4 == 0) 16f else 6f, label = "wave")
            Box(Modifier.weight(1f).height(height.dp).clip(RoundedCornerShape(3.dp))
                .background(if (active) c.primary else c.onSurfaceVariant.copy(alpha = 0.3f)))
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
        Box(Modifier.size(44.dp).clip(CircleShape).background(if (!enabled) c.onSurfaceVariant.copy(alpha = 0.2f) else recordColor), contentAlignment = Alignment.Center) {
            Icon(if (isRecording) Icons.Default.Stop else Icons.Default.Mic, if (isRecording) "Остановить запись" else "Начать запись",
                tint = if (enabled) c.onPrimary else c.onSurfaceVariant, modifier = Modifier.size(24.dp))
        }
    }
}

@Composable
private fun QaztribberTheme(theme: String, content: @Composable () -> Unit) {
    val darkMode = when (theme) {
        DARK_THEME -> true
        LIGHT_THEME -> false
        else -> androidx.compose.foundation.isSystemInDarkTheme()
    }
    val colors = if (darkMode) darkColorScheme(
        primary = Color(0xFFFFE795), onPrimary = Color(0xFF3B2F00), primaryContainer = Color(0xFFE6CA65), onPrimaryContainer = Color(0xFF675400),
        secondary = Color(0xFFF7BD48), onSecondary = Color(0xFF412D00), secondaryContainer = Color(0xFFBA880F),
        background = Color(0xFF151314), surface = Color(0xFF151314), surfaceVariant = Color(0xFF373435),
        inverseSurface = Color(0xFFE7E1E2), inverseOnSurface = Color(0xFF333031),
        onBackground = Color(0xFFE7E1E2), onSurface = Color(0xFFE7E1E2), onSurfaceVariant = Color(0xFFCEC6B2),
        outline = Color(0xFF4C4637), error = Color(0xFFFFB4AB)
    ) else lightColorScheme(
        primary = Color(0xFF715D00), onPrimary = Color(0xFFFFFFFF), primaryContainer = Color(0xFFE6CA65), onPrimaryContainer = Color(0xFF675400),
        secondary = Color(0xFF5E5E5E), onSecondary = Color(0xFFFFFFFF), secondaryContainer = Color(0xFFE0DFDF),
        background = Color(0xFFFFF8F5), surface = Color(0xFFFFFCFB), surfaceVariant = Color(0xFFEAE1DD),
        inverseSurface = Color(0xFF342F2D), inverseOnSurface = Color(0xFFF9EFEB),
        onBackground = Color(0xFF1F1B19), onSurface = Color(0xFF1F1B19), onSurfaceVariant = Color(0xFF4C4637),
        outline = Color(0xFFCEC6B2), error = Color(0xFFBA1A1A)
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
    val isLight = !darkMode
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as android.app.Activity).window
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = isLight
            controller.isAppearanceLightNavigationBars = isLight
            window.statusBarColor = colors.background.toArgb()
            window.navigationBarColor = colors.background.toArgb()
        }
    }
    MaterialTheme(colorScheme = colors, typography = typography, content = content)
}

private suspend fun transcribeAudioFile(
    context: Context, uri: Uri, gigaEngine: GigaAMEngine, melExtractor: MelSpectrogram,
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
                val audio = AudioProcessor.decodeAndResampleSegment(context, uri, startUs, endUs)
                val spec = melExtractor.extractFeatures(audio)
                val text = (if (spec != null) gigaEngine.transcribe(spec.flatData, spec.seqLen) else "").trim()
                if (text.isNotEmpty()) { if (isNotEmpty()) append(' '); append(text) }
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

private fun formatBytes(bytes: Long): String {
    if (bytes <= 0) return "0 Б"
    val units = arrayOf("Б", "КБ", "МБ", "ГБ")
    var size = bytes.toDouble()
    var unit = 0
    while (size >= 1024 && unit < units.lastIndex) { size /= 1024; unit++ }
    return if (unit == 0) "${bytes} ${units[unit]}"
    else "%.1f ${units[unit]}".format(size)
}
