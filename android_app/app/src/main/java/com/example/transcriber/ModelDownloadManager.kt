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
 * Поддерживает **параллельную** загрузку обеих моделей (small + large) одновременно.
 * По завершении каждой модели воспроизводит премиальный гонг + вибрацию.
 * Прогресс и статус отображаются на обоих экранах (онбординг + настройки) через
 * единые [smallState] / [largeState] StateFlow.
 *
 * Дублирующие нажатия «Скачать» игнорируются — если модель уже качается,
 * повторный вызов [startDownload] no-op.
 */
object ModelDownloadManager {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private var downloader: ModelDownloader? = null
    private var appContext: Context? = null

    private val _smallState = MutableStateFlow(DownloadUiState())
    val smallState: StateFlow<DownloadUiState> = _smallState

    private val _largeState = MutableStateFlow(DownloadUiState())
    val largeState: StateFlow<DownloadUiState> = _largeState

    /** Одноразовые события завершения загрузки модели (для toast, auto-select и т.д.). */
    private val _completionEvents = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val completionEvents: SharedFlow<String> = _completionEvents

    private var smallJob: Job? = null
    private var largeJob: Job? = null

    /** Инициализировать (вызывать из Application.onCreate или при первом обращении). */
    fun init(context: Context) {
        if (downloader == null) {
            appContext = context.applicationContext
            downloader = ModelDownloader(context.applicationContext)
            // Синхронизируем стартовое состояние с диском
            val smallDl = ModelStorage.isModelDownloaded(context, ModelStorage.SMALL_MODEL)
            val largeDl = ModelStorage.isModelDownloaded(context, ModelStorage.LARGE_MODEL)
            _smallState.value = _smallState.value.copy(
                isDownloaded = smallDl,
                state = if (smallDl) com.example.transcriber.ui.DownloadState.COMPLETED else com.example.transcriber.ui.DownloadState.IDLE
            )
            _largeState.value = _largeState.value.copy(
                isDownloaded = largeDl,
                state = if (largeDl) com.example.transcriber.ui.DownloadState.COMPLETED else com.example.transcriber.ui.DownloadState.IDLE
            )
        }
    }

    /** Запустить скачивание модели. Если уже качается — no-op (защита от дубликатов). */
    fun startDownload(context: Context, modelName: String) {
        init(context)
        val isSmall = modelName == ModelStorage.SMALL_MODEL
        val job = if (isSmall) smallJob else largeJob
        if (job?.isActive == true) return

        val ctx = appContext ?: context.applicationContext
        val displayName = if (isSmall) "Малая модель" else "Большая модель"

        // Запускаем foreground-сервис для надёжной фоновой работы
        TranscriptionForegroundService.start(ctx, "Скачивание: $displayName", 0)

        val newJob = scope.launch {
            val stateFlow = if (isSmall) _smallState else _largeState
            stateFlow.value = stateFlow.value.copy(
                state = com.example.transcriber.ui.DownloadState.CONNECTING,
                error = null
            )
            val result = downloader!!.download(modelName) { progress, dl, total, speed, eta ->
                stateFlow.value = stateFlow.value.copy(
                    state = com.example.transcriber.ui.DownloadState.DOWNLOADING,
                    progress = progress, downloaded = dl, total = total, speed = speed, eta = eta
                )
                val pct = if (total > 0) (progress * 100).toInt() else 0
                TranscriptionForegroundService.updateStage(ctx, "Скачивание: $displayName $pct%", pct)
            }
            when (result) {
                is ModelDownloader.DownloadResult.Success -> {
                    stateFlow.value = stateFlow.value.copy(
                        state = com.example.transcriber.ui.DownloadState.COMPLETED,
                        isDownloaded = true,
                        downloaded = stateFlow.value.total
                    )
                    CompletionFeedback.play(ctx)
                    _completionEvents.emit(modelName)
                }
                is ModelDownloader.DownloadResult.Error -> {
                    stateFlow.value = stateFlow.value.copy(
                        state = com.example.transcriber.ui.DownloadState.ERROR,
                        error = result.message
                    )
                }
                ModelDownloader.DownloadResult.Cancelled -> {
                    stateFlow.value = stateFlow.value.copy(
                        state = com.example.transcriber.ui.DownloadState.CANCELLED
                    )
                }
            }
            // Если ни одна модель больше не качается — останавливаем foreground-сервис
            if (!isAnyDownloading()) {
                TranscriptionForegroundService.stop(ctx)
            }
        }
        if (isSmall) smallJob = newJob else largeJob = newJob
    }

    /** Отменить скачивание конкретной модели. */
    fun cancel(modelName: String) {
        val isSmall = modelName == ModelStorage.SMALL_MODEL
        val job = if (isSmall) smallJob else largeJob
        job?.cancel()
        val stateFlow = if (isSmall) _smallState else _largeState
        stateFlow.value = stateFlow.value.copy(
            state = com.example.transcriber.ui.DownloadState.CANCELLED
        )
        val ctx = appContext
        if (ctx != null && !isAnyDownloading()) {
            TranscriptionForegroundService.stop(ctx)
        }
    }

    /** Сбросить состояние модели (вызывать после удаления модели с диска). */
    fun resetState(modelName: String) {
        val isSmall = modelName == ModelStorage.SMALL_MODEL
        val stateFlow = if (isSmall) _smallState else _largeState
        stateFlow.value = DownloadUiState(
            state = com.example.transcriber.ui.DownloadState.IDLE,
            isDownloaded = false
        )
    }

    /** Качается ли сейчас хоть одна модель. */
    fun isAnyDownloading(): Boolean =
        smallJob?.isActive == true || largeJob?.isActive == true
}

/** UI-состояние одной модели. */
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
