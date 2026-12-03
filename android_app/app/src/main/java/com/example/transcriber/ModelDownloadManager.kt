package com.example.transcriber

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/**
 * Глобальный менеджер загрузки моделей с Application-scope coroutine.
 *
 * Переживает переключение экранов: пользователь может нажать «Продолжить» на
 * онбординге и уйти на Home — загрузка продолжится в фоне. То же самое для
 * экрана настроек — закрытие настроек не прерывает загрузку.
 *
 * Модель v2 состоит из трёх файлов (encoder + decoder + joint), качаются последовательно.
 * Дублирующие нажатия «Скачать» игнорируются — если загрузка уже идёт,
 * повторный вызов [startDownload] no-op.
 */
object ModelDownloadManager {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private var downloader: ModelDownloader? = null
    private var appContext: Context? = null

    private val _state = MutableStateFlow(DownloadUiState())
    val state: StateFlow<DownloadUiState> = _state

    /** Одноразовые события завершения загрузки (для toast, авто-загрузки и т.д.). */
    private val _completionEvents = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val completionEvents: SharedFlow<String> = _completionEvents

    private var job: Job? = null

    /** Инициализировать (вызывать из Application.onCreate или при первом обращении). */
    fun init(context: Context) {
        if (downloader == null) {
            appContext = context.applicationContext
            downloader = ModelDownloader(context.applicationContext)
            // Синхронизируем стартовое состояние с диском
            val ready = ModelStorage.isModelReady(context)
            _state.value = _state.value.copy(
                isDownloaded = ready,
                state = if (ready) com.example.transcriber.ui.DownloadState.COMPLETED else com.example.transcriber.ui.DownloadState.IDLE
            )
        }
    }

    /** Запустить скачивание модели (encoder + advance). Если уже качается — no-op. */
    fun startDownload(context: Context) {
        init(context)
        if (job?.isActive == true) return

        val ctx = appContext ?: context.applicationContext

        // Запускаем foreground-сервис для надёжной фоновой работы
        TranscriptionForegroundService.start(ctx, "Скачивание модели", 0)

        job = scope.launch {
            for (modelName in listOf(ModelStorage.ENCODER_MODEL, ModelStorage.DECODER_MODEL, ModelStorage.JOINT_MODEL)) {
                if (ModelStorage.isModelDownloaded(ctx, modelName)) continue
                _state.value = _state.value.copy(
                    state = com.example.transcriber.ui.DownloadState.CONNECTING,
                    error = null
                )
                val result = downloader!!.download(modelName) { progress, dl, total, speed, eta ->
                    _state.value = _state.value.copy(
                        state = com.example.transcriber.ui.DownloadState.DOWNLOADING,
                        progress = progress, downloaded = dl, total = total, speed = speed, eta = eta
                    )
                    val pct = if (total > 0) (progress * 100).toInt() else 0
                    TranscriptionForegroundService.updateStage(ctx, "Скачивание модели $pct%", pct)
                }
                when (result) {
                    is ModelDownloader.DownloadResult.Success -> { /* файл готов, качаем следующий */ }
                    is ModelDownloader.DownloadResult.Error -> {
                        _state.value = _state.value.copy(
                            state = com.example.transcriber.ui.DownloadState.ERROR,
                            error = result.message
                        )
                        TranscriptionForegroundService.stop(ctx)
                        return@launch
                    }
                    ModelDownloader.DownloadResult.Cancelled -> {
                        _state.value = _state.value.copy(
                            state = com.example.transcriber.ui.DownloadState.CANCELLED
                        )
                        TranscriptionForegroundService.stop(ctx)
                        return@launch
                    }
                }
            }
            _state.value = _state.value.copy(
                state = com.example.transcriber.ui.DownloadState.COMPLETED,
                isDownloaded = true,
                downloaded = _state.value.total
            )
            CompletionFeedback.play(ctx)
            _completionEvents.emit(ModelStorage.ENCODER_MODEL)
            TranscriptionForegroundService.stop(ctx)
        }
    }

    /** Отменить скачивание. */
    fun cancel() {
        job?.cancel()
        _state.value = _state.value.copy(
            state = com.example.transcriber.ui.DownloadState.CANCELLED
        )
        val ctx = appContext ?: return
        TranscriptionForegroundService.stop(ctx)
    }

    /** Сбросить состояние (вызывать после удаления моделей с диска). */
    fun resetState() {
        job = null
        _state.value = DownloadUiState()
    }

    /** Качается ли сейчас модель. */
    fun isDownloading(): Boolean = job?.isActive == true
}

/** UI-состояние загрузки модели. */
data class DownloadUiState(
    val state: com.example.transcriber.ui.DownloadState = com.example.transcriber.ui.DownloadState.IDLE,
    val progress: Float = 0f,
    val downloaded: Long = 0L,
    val total: Long = 0L,
    val speed: Long = 0L,
    val eta: Long = 0L,
    val error: String? = null,
    val isDownloaded: Boolean = false
)
