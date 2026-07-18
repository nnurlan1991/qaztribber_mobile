# CLAUDE.md

## Общая информация

**QazTriber Mobile** — Android-приложение (Kotlin, Jetpack Compose) для **офлайн-распознавания речи** на базе моделей **GigaAM-Multilingual** (200M и 600M, ONNX INT8). Модели **скачиваются с VPS** (`qaztribber.aidi-lab.kz/models/`) при первом запуске через `ModelDownloader` и кешируются в `filesDir/models/`. В APK только `vocab.json` + `mel_filters.json`. Инференс локально через **onnxruntime-android**.

## Тестирование и деплой

Сборка и установка на физическое устройство через USB/adb:

```bash
cd android_app && ./gradlew :app:installDebug
```

minSdk = 26, targetSdk = 34, compileSdk = 34.

## Структура проекта

```
qaztribber_mobile/
├── android_app/app/src/main/java/com/example/transcriber/
│   ├── MainActivity.kt              # Activity + Compose-навигация, HomeScreen(), RecentSessionRow()
│   ├── GigaAMEngine.kt              # ONNX-инференс: loadModel, transcribe, close
│   ├── AudioProcessor.kt            # Декодирование и ресемплинг входного аудио (16 кГц)
│   ├── MicrophoneRecorder.kt        # Захват с микрофона (AudioRecord, PCM 16-bit)
│   ├── MelSpectrogram.kt            # mel-спектрограмма (80 фильтров, окно 25ms, шаг 10ms)
│   ├── CTCDecoder.kt                # Жадный CTC-декодер
│   ├── AudioCompressor.kt           # AAC-компрессия, playableAudioFile()
│   ├── WavWriter.kt / FileStorage.kt    # Запись WAV, сессионные папки
│   ├── ModelStorage.kt              # Файлы моделей в filesDir/models/, BASE_URL VPS
│   ├── ModelDownloader.kt           # HTTP-скачивание с resume (Range, .part)
│   ├── AuthManager.kt               # Авторизация
│   ├── SessionRepository.kt         # Repo: DAO + FileStorage, createSession, renameSession
│   ├── TranscriptionWorker.kt       # WorkManager — фоновая транскрипция
│   ├── TranscriptionForegroundService.kt  # Foreground-сервис для активной транскрипции
│   ├── RecordingService.kt / RecordingController.kt  # Управление записью
│   ├── TranscriptionResumer.kt      # Возобновление зависших сессий при старте
│   ├── DictaphoneScanner.kt         # Скан внешних записей диктофона
│   ├── TranscriptionStatus.kt       # Enum статусов + ACTIVE_SET / RESUMABLE_SET
│   ├── SegmentationConfig.kt / CompletionFeedback.kt
│   ├── db/                          # Room-схема
│   │   ├── SessionEntity.kt         # Сессия: id, status, durationMs, transcriptPreview, displayName?, ...
│   │   ├── SessionDao.kt            # upsert, observeUserSessions, updateDisplayName, ...
│   │   └── AppDatabase.kt           # version=2, миграция 1→2 (добавлен displayName)
│   └── ui/                          # Compose-экраны
│       ├── AppStrings.kt            # i18n RU/KK, @Composable t(key)
│       ├── QazComponents.kt         # QazGlassCard, QazGoldButton, RenameSessionDialog, ...
│       ├── HistoryScreen.kt         # Список сессий, выбор, удаление, переименование (✏)
│       ├── SessionDetailScreen.kt   # Детали сессии, плеер, мета, переименование
│       ├── DictaphoneScreen.kt / AccountScreen.kt / AuthScreen.kt / AboutScreen.kt / MoreScreen.kt / OnboardingScreen.kt
│       ├── StatusPanel.kt / DownloadStatusPanel.kt / QazBottomBar.kt / QazLogo.kt / GoldToast.kt
│       └── LanguageSelectorScreen.kt
├── assets/                          # Только vocab.json + mel_filters.json (модели НЕ здесь)
├── convert_gigaam.py                # Скрипт конвертации PyTorch → ONNX INT8
└── requirements.txt                 # Python-зависимости
```

## Архитектура пайплайна

```
Микрофон/Файл (16 кГц моно)
    ▼
AudioProcessor (ресемплинг) → MicrophoneRecorder/FileStorage
    ▼
MelSpectrogram (80 mel, окно 25ms, шаг 10ms)
    ▼
GigaAMEngine (ONNX Runtime) → logits [time × vocab_size]
    ▼
CTCDecoder (жадный CTC) → текст → SessionRepository.finalizeTranscript → FileStorage + Room
```

Оркестрация фоном: `TranscriptionWorker` (WorkManager) + `TranscriptionForegroundService`. Статусы в БД (`TranscriptionStatus`), UI наблюдает через Flow.

## Модели

| Модель | Размер | Файл в filesDir |
|--------|--------|-----------------|
| GigaAM-Multilingual 200M (small) | ~214 MB | `small_model.onnx` |
| GigaAM-Multilingual 600M (large) | ~591 MB | `large_model.onnx` |

Обе квантованы в INT8 (`convert_gigaam.py`). Базовый URL: `https://qaztribber.aidi-lab.kz/models/`.

## Технический стек

- Kotlin 1.9.22, Jetpack Compose + Material 3
- ONNX Runtime Android 1.16.0
- Room 2.6.1 (DB `qaztriber.db`, version=2)
- WorkManager (фон), AudioRecord (16 кГц, моно, PCM 16-bit)
- Конвертация: Python 3, PyTorch, ONNX, onnxruntime.quantization

## Ключевые сущности

- **SessionEntity** — строка журнала: `id, createdAt, sourceType (MIC/FILE/DICTAPHONE), status, durationMs, storagePath, userId, transcriptPreview, modelUsed, displayName?`. `displayTitle(n, prefix)` → пользовательское имя или «Сессия N».
- **TranscriptionStatus** — RECORDING / TRANSCRIBING / COMPLETED / ERROR / INTERRUPTED; `ACTIVE_SET`, `RESUMABLE_SET`.
- **SessionRepository** — фасад над DAO + FileStorage; `createSession`, `renameSession`, `finalizeTranscript`, `deleteSession`, `resumableSessions`.

Когда будешь делать гит в гитхаб - обязательно выполни комманду для обновления APK ссылки gh release upload v1.1.0 path/to/QazTriber.apk --clobber. Это надо для того чтобы потом люди могли оттуда скачивать