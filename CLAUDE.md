# CLAUDE.md

## Общая информация

**QazTriber Mobile** — Android-приложение (Kotlin, Jetpack Compose) для **офлайн-распознавания речи** на базе модели **GigaAM-Multilingual-v2** (0.8B, RNN-T, 21 язык включая казахский, ONNX INT8). Модель из трёх ONNX-графов **скачивается с VPS** (`qaztribber.aidi-lab.kz/models/`) при первом запуске через `ModelDownloader` и кешируются в `filesDir/models/`. В APK только `tokens_e2e.json` + `lang_vectors.json` + `mel_filters.json`. Инференс локально через **onnxruntime-android**; транскрипт с пунктуацией и заглавными (e2e-голова).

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
│   ├── GigaAMEngine.kt              # ONNX-инференс (3 сессии) + жадный RNN-T декод
│   ├── AudioProcessor.kt            # Декодирование и ресемплинг входного аудио (16 кГц)
│   ├── MicrophoneRecorder.kt        # Захват с микрофона (AudioRecord, PCM 16-bit)
│   ├── MelSpectrogram.kt            # mel-спектрограмма (64 фильтра, n_fft 320, hop 160)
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
│   ├── RnntTextTest.kt              # Тесты SentencePiece-детокенизации RNN-T (4 теста)
│   └── ui/AppStringsTest.kt         # Тесты локализации approval-gate (7 тестов)
├── assets/                          # tokens_e2e.json + lang_vectors.json + mel_filters.json (модели НЕ здесь)
├── convert_gigaam_v2.py             # Конвертация GigaAM-Multilingual-v2 → 3 ONNX-графа (RNN-T)
├── modeling_gigaam_export.py        # Хелпер экспорта decoder/joint компонетов RNN-T
└── requirements.txt                 # Python-зависимости
```

## Архитектура пайплайна

```
Микрофон/Файл (16 кГц моно)
    ▼
AudioProcessor (ресемплинг) → MicrophoneRecorder/FileStorage
    ▼
MelSpectrogram (64 mel, n_fft 320, hop 160, center=false)
    ▼
GigaAMEngine (3 ORT-сессии):
  v2_encoder.onnx  (INT8): audio_signal[1,64,T] + length + language_vector[1,32]
                       → head_outputs[2,1,T',320] (проекции joint обеих голов)
  v2_decoder.onnx  (f32):  предикшн-LSTM e2e — x,hi,ci → dec,ho,co
  v2_joint.onnx    (f32):  enc[1,1,320]+dec[1,1,P] → логиты [1,1,1,V+1]
    ▼
Жадный RNN-T цикл (GigaAMEngine.greedyDecode, blank→следующий кадр,
макс 10 токенов/кадр) → RnntText.decode (SentencePiece pieces)
    ▼
текст (e2e: с пунктуацией/заглавными) → SessionRepository.finalizeTranscript → FileStorage + Room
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

## Модель

**GigaAM-Multilingual-v2** (ai-sage, revision `rnnt`): 0.8B параметров, RNN-T, 21 язык (kk WER 3.95), MIT.
Языковое кондиционирование: one-hot `language_vector` (в приложении — `auto`). Мел-конфиг идентичен v1 (64 mels / n_fft 320 / hop 160 / center=false).

| Граф | Размер | Файл в filesDir |
|------|--------|-----------------|
| Энкодер (INT8, MatMul/Gemm) | ~745 MB | `v2_encoder.onnx` |
| Предикшн-LSTM e2e | ~8.4 MB | `v2_decoder.onnx` |
| Joint e2e | ~5.5 MB | `v2_joint.onnx` |

Конвертация: `convert_gigaam_v2.py` (экспорт + INT8 + паритет-тест на реальной речи). Базовый URL: `https://qaztriber.aidi-lab.kz/models/`.
Выбор small/large удалён — одна модель, `modelUsed` в БД теперь `"v2"`. Старые `small_model.onnx`/`large_model.onnx` удаляются автоматически при старте приложения (`ModelStorage.cleanupLegacyModels`).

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
gh release upload v2.2 path/to/QazTriber.apk --clobber
```

Имя APK-файла в релизе — всегда `QazTriber.apk` (без версии): лендинг ссылается на `https://github.com/nnurlan1991/qaztribber_mobile/releases/latest/download/QazTriber.apk` и всегда тянет последний релиз. Тег релиза (`v2.2`) заменять на актуальный, имя файла — нет. APK подписывать debug-keystore (`~/.android/debug.keystore`, тот же сертификат, что у всех прошлых релизов).
