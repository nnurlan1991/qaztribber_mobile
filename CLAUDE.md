# CLAUDE.md

## Общая информация

**QazTriber Mobile** — Android-приложение (Kotlin, Jetpack Compose) для **офлайн-распознавания речи** на базе моделей **GigaAM-Multilingual** (200M и 600M, ONNX INT8). Модели **скачиваются с VPS** (`qaztribber.aidi-lab.kz/models/`) при первом запуске через `ModelDownloader` и кешируются в `filesDir/models/`. В APK только `vocab.json` + `mel_filters.json`. Инференс локально через **onnxruntime-android**.

**Версия:** 2.0 (versionCode=2). Firebase проект `qaztriber` (общий с десктопом).

## Тестирование и деплой

Сборка и установка на физическое устройство через USB/adb:

```bash
cd android_app && ./gradlew :app:installDebug
```

Запуск unit-тестов:

```bash
cd android_app && ./gradlew :app:testDebugUnitTest
```

minSdk = 26, targetSdk = 34, compileSdk = 34.

## Структура проекта

```
qaztribber_mobile/
├── android_app/app/src/main/java/com/example/transcriber/
│   ├── MainActivity.kt              # Activity + Compose-навигация, TranscriberRoot gate, HomeScreen()
│   ├── GigaAMEngine.kt              # ONNX-инференс: loadModel, transcribe, close
│   ├── AudioProcessor.kt            # Декодирование и ресемплинг входного аудио (16 кГц)
│   ├── MicrophoneRecorder.kt        # Захват с микрофона (AudioRecord, PCM 16-bit)
│   ├── MelSpectrogram.kt            # mel-спектрограмма (80 фильтров, окно 25ms, шаг 10ms)
│   ├── CTCDecoder.kt                # Жадный CTC-декодер
│   ├── AudioCompressor.kt           # AAC-компрессия, playableAudioFile()
│   ├── WavWriter.kt / FileStorage.kt    # Запись WAV, сессионные папки
│   ├── ModelStorage.kt              # Файлы моделей в filesDir/models/, BASE_URL VPS
│   ├── ModelDownloader.kt           # HTTP-скачивание с resume (Range, .part)
│   ├── ModelDownloadManager.kt      # Синглтон-менеджер состояния загрузки (переживает навигацию)
│   ├── AuthManager.kt               # Firebase Auth + Firestore approval gate (см. ниже)
│   ├── SessionRepository.kt         # Repo: DAO + FileStorage, createSession, renameSession
│   ├── TranscriptionWorker.kt       # WorkManager — фоновая транскрипция
│   ├── TranscriptionForegroundService.kt  # Foreground-сервис для активной транскрипции
│   ├── RecordingService.kt / RecordingController.kt  # Управление записью
│   ├── TranscriptionResumer.kt      # Возобновление зависших сессий при старте
│   ├── DictaphoneScanner.kt         # Скан внешних записей диктофона
│   ├── TranscriptionStatus.kt       # Enum статусов + ACTIVE_SET / RESUMABLE_SET
│   ├── SegmentationConfig.kt / CompletionFeedback.kt
│   ├── TranscriberApp.kt            # Application: инициализация БД, репозитория, AuthManager
│   ├── db/                          # Room-схема
│   │   ├── SessionEntity.kt         # Сессия: id, status, durationMs, transcriptPreview, displayName?, ...
│   │   ├── SessionDao.kt            # upsert, observeUserSessions, updateDisplayName, ...
│   │   └── AppDatabase.kt           # version=2, миграция 1→2 (добавлен displayName)
│   └── ui/                          # Compose-экраны
│       ├── AppStrings.kt            # i18n RU/KK, @Composable t(key)
│       ├── QazComponents.kt         # QazGlassCard, QazGoldButton, QazOutlinedButton, RenameSessionDialog, ...
│       ├── HistoryScreen.kt         # Список сессий, выбор, удаление, переименование (✏)
│       ├── SessionDetailScreen.kt   # Детали сессии, плеер, мета, переименование
│       ├── AuthScreen.kt            # Вход/регистрация Email + Google Sign-In (без анонимного режима)
│       ├── PendingApprovalScreen.kt # Экран ожидания одобрения администратором (Firestore approved)
│       ├── DictaphoneScreen.kt / AccountScreen.kt / AboutScreen.kt / MoreScreen.kt / OnboardingScreen.kt
│       ├── StatusPanel.kt / DownloadStatusPanel.kt / QazBottomBar.kt / QazLogo.kt / GoldToast.kt
│       └── LanguageSelectorScreen.kt
├── android_app/app/src/test/java/com/example/transcriber/
│   ├── AuthManagerUserTest.kt       # Тесты User data class (4 теста)
│   └── ui/AppStringsTest.kt         # Тесты локализации approval-gate (7 тестов)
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

## Навигация и gate-логика (TranscriberRoot)

`MainActivity.TranscriberRoot` — корневой composable с многоуровневым gate:

```kotlin
when {
    !languageSelected -> LanguageSelectorScreen(...)        // 1. Выбор языка (первый запуск)
    currentUser == null -> AuthScreen(...)                  // 2. Обязательная авторизация
    currentUser != null && !approved -> PendingApprovalScreen(...)  // 3. Approval gate (Firestore)
    showOnboarding || screen is Screen.Onboarding -> OnboardingGate(...)  // 4. Скачивание моделей
    else -> AppContent(...)                                 // 5. Основное приложение
}
```

- `currentUser: StateFlow<User?>` — из `AuthManager`, persist в SharedPreferences
- `approved: StateFlow<Boolean>` — из Firestore `users/{uid}.approved` через `addSnapshotListener`
- Real-time: admin approve в Telegram-боте/VPS → Firestore обновляется → listener срабатывает → UI перерисовывается

## Auth & Approval Gate

`AuthManager` оборачивает Firebase Auth + Firestore approval-gate (общий с десктопом v1.3.0+):

- **Email/Password + Google Sign-In** (нативный `GoogleSignInClient`)
- **Approval gate:** после логина создаётся pending-документ `users/{uid}` в Firestore и слушается поле `approved` через `addSnapshotListener`
- **Firestore rules** (shared с десктопом): клиент может создать документ только с `approved: false`; update/delete только Admin SDK (VPS)
- **init-блок** переподписывается на approval при восстановлении persisted-сессии после перезапуска процесса (иначе approved-пользователь застрянет на PendingApprovalScreen)
- **Анонимный режим убран** — `currentUserId()` возвращает `""` без входа, сессии привязаны к Firebase uid
- `signOut()` / `deleteAccount()` — `userDocListener?.remove()`, `_approved = false`

См. `docs/MOBILE_AUTH_PLAN.md` и `docs/AUTH_SKILLS.md` (в десктоп-репо QazTriber-main).

## Gate моделей (защита от старта без загруженной модели)

Прежде чем делать транскрибацию или аудиозапись, система удостоверяется что модели загружены:

- `QazGoldRecordButton.enabled = isModelLoaded && !isTranscribing && ...`
- `SourceCard` (Файл/Диктофон): `enabled = ... && isModelLoaded && ...`
- `onRecord`, `onPickAudio`, `startRecording`, `startFileTranscription`, `retryTranscription` — все вызывают `checkModelReadiness()` (проверяет: скачана ли модель, загружена ли в память, не идёт ли загрузка)

Если модель не загружена — кнопка записи и прикрепления файла **не активна**. Toast подсказывает скачать/загрузить модель.

## Модели

| Модель | Размер | Файл в filesDir |
|--------|--------|-----------------|
| GigaAM-Multilingual 200M (small) | ~214 MB | `small_model.onnx` |
| GigaAM-Multilingual 600M (large) | ~591 MB | `large_model.onnx` |

Обе квантованы в INT8 (`convert_gigaam.py`). Базовый URL: `https://qaztribber.aidi-lab.kz/models/`.

## Технический стек

- Kotlin 1.9.22, Jetpack Compose + Material 3
- ONNX Runtime Android 1.16.0
- Firebase BOM 32.7.4: `firebase-auth-ktx` + `firebase-firestore-ktx` (approval gate)
- Google Play Services Auth 21.0.0 (нативный GoogleSignInClient)
- Room 2.6.1 (DB `qaztriber.db`, version=2)
- WorkManager (фон), AudioRecord (16 кГц, моно, PCM 16-bit)
- Конвертация: Python 3, PyTorch, ONNX, onnxruntime.quantization
- Тесты: JUnit 4.13.2

## Ключевые сущности

- **SessionEntity** — строка журнала: `id, createdAt, sourceType (MIC/FILE/DICTAPHONE), status, durationMs, storagePath, userId, transcriptPreview, modelUsed, displayName?`. `displayTitle(n, prefix)` → пользовательское имя или «Сессия N».
- **TranscriptionStatus** — RECORDING / TRANSCRIBING / COMPLETED / ERROR / INTERRUPTED; `ACTIVE_SET`, `RESUMABLE_SET`.
- **SessionRepository** — фасад над DAO + FileStorage; `createSession`, `renameSession`, `finalizeTranscript`, `deleteSession`, `resumableSessions`.
- **AuthManager.User** — `id, email, displayName, isAnonymous, provider`. `provider`: `"google"` или `"email"`.

## Релиз в GitHub

Когда будешь делать релиз в гитхаб — обязательно выполни команду для обновления APK-ссылки (нужно чтобы люди могли скачивать APK из релиза):

```bash
gh release upload v2.0 path/to/QazTriber-v2.0.apk --clobber
```

Заменить `v2.0` на актуальный номер версии при новом релизе. Флаг `--clobber` перезаписывает существующий APK.
