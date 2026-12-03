# Graph Report - qaztribber_mobile  (2026-08-25)

## Corpus Check
- 71 files · ~146,018 words
- Verdict: corpus is large enough that graph structure adds value.

## Summary
- 516 nodes · 1013 edges · 44 communities (29 shown, 15 thin omitted)
- Extraction: 86% EXTRACTED · 14% INFERRED · 0% AMBIGUOUS · INFERRED: 143 edges (avg confidence: 0.8)
- Token cost: 0 input · 0 output

## Graph Freshness
- Built from commit: `c5ad9d2a`
- Run `git rev-parse HEAD` and compare to check if the graph is stale.
- Run `graphify update .` after code changes (no API cost).

## Community Hubs (Navigation)
- [[_COMMUNITY_Compose UI Components|Compose UI Components]]
- [[_COMMUNITY_MainActivity Navigation|MainActivity Navigation]]
- [[_COMMUNITY_Opencode Config|Opencode Config]]
- [[_COMMUNITY_ONNX Inference Engine|ONNX Inference Engine]]
- [[_COMMUNITY_File Storage Layer|File Storage Layer]]
- [[_COMMUNITY_Session Repository + DAO|Session Repository + DAO]]
- [[_COMMUNITY_Microphone Recorder|Microphone Recorder]]
- [[_COMMUNITY_Room Database|Room Database]]
- [[_COMMUNITY_Toast + Player UI|Toast + Player UI]]
- [[_COMMUNITY_App Strings + i18n|App Strings + i18n]]
- [[_COMMUNITY_Audio Processor|Audio Processor]]
- [[_COMMUNITY_Transcription Foreground Service|Transcription Foreground Service]]
- [[_COMMUNITY_Model Storage|Model Storage]]
- [[_COMMUNITY_ONNX Conversion Script|ONNX Conversion Script]]
- [[_COMMUNITY_Dictaphone Scanner|Dictaphone Scanner]]
- [[_COMMUNITY_Recording Service|Recording Service]]
- [[_COMMUNITY_Audio Compressor|Audio Compressor]]
- [[_COMMUNITY_Model Download Manager|Model Download Manager]]
- [[_COMMUNITY_Status Panel|Status Panel]]
- [[_COMMUNITY_Auth Manager Tests|Auth Manager Tests]]
- [[_COMMUNITY_Transcription Resumer|Transcription Resumer]]
- [[_COMMUNITY_Architecture Docs|Architecture Docs]]
- [[_COMMUNITY_Completion Feedback|Completion Feedback]]
- [[_COMMUNITY_Recording Results|Recording Results]]
- [[_COMMUNITY_WAV Writer|WAV Writer]]
- [[_COMMUNITY_VSCode Settings|VSCode Settings]]
- [[_COMMUNITY_Transcription Status Enum|Transcription Status Enum]]
- [[_COMMUNITY_WAV-to-AAC Auto Compression|WAV-to-AAC Auto Compression]]
- [[_COMMUNITY_Community 36|Community 36]]
- [[_COMMUNITY_Community 37|Community 37]]
- [[_COMMUNITY_Community 38|Community 38]]
- [[_COMMUNITY_Community 39|Community 39]]
- [[_COMMUNITY_Community 40|Community 40]]
- [[_COMMUNITY_Community 41|Community 41]]
- [[_COMMUNITY_Community 42|Community 42]]
- [[_COMMUNITY_Community 43|Community 43]]

## God Nodes (most connected - your core abstractions)
1. `Text` - 55 edges
2. `AppContent()` - 21 edges
3. `FileStorage` - 21 edges
4. `HomeScreen()` - 18 edges
5. `SessionRepository` - 17 edges
6. `AuthManager` - 17 edges
7. `QazTopBar()` - 15 edges
8. `SessionDao` - 14 edges
9. `GigaAMEngine` - 13 edges
10. `TranscriberRoot()` - 12 edges

## Surprising Connections (you probably didn't know these)
- `OnboardingGate()` --calls--> `ModelDownloader`  [INFERRED]
  android_app/app/src/main/java/com/example/transcriber/MainActivity.kt → android_app/app/src/main/java/com/example/transcriber/ModelDownloader.kt
- `AccountScreen()` --calls--> `Text`  [INFERRED]
  android_app/app/src/main/java/com/example/transcriber/ui/AccountScreen.kt → android_app/app/src/main/java/com/example/transcriber/MainActivity.kt
- `ModelManagementCard()` --calls--> `Text`  [INFERRED]
  android_app/app/src/main/java/com/example/transcriber/ui/AccountScreen.kt → android_app/app/src/main/java/com/example/transcriber/MainActivity.kt
- `HistoryScreen()` --calls--> `Text`  [INFERRED]
  android_app/app/src/main/java/com/example/transcriber/ui/HistoryScreen.kt → android_app/app/src/main/java/com/example/transcriber/MainActivity.kt
- `SessionCard()` --calls--> `Text`  [INFERRED]
  android_app/app/src/main/java/com/example/transcriber/ui/HistoryScreen.kt → android_app/app/src/main/java/com/example/transcriber/MainActivity.kt

## Communities (44 total, 15 thin omitted)

### Community 0 - "Compose UI Components"
Cohesion: 0.10
Nodes (29): AccountScreen(), formatMb(), ModelManagementCard(), DownloadState, DownloadStatusPanel(), formatBytes(), formatEta(), formatDate() (+21 more)

### Community 1 - "MainActivity Navigation"
Cohesion: 0.11
Nodes (46): About, Account, AppContent(), AudioSection(), Detail, Dictaphone, formatBytes(), formatDateHome() (+38 more)

### Community 2 - "Opencode Config"
Cohesion: 0.10
Nodes (15): type, url, mcp, Figma, $schema, AuthException, AuthManager, User (+7 more)

### Community 3 - "ONNX Inference Engine"
Cohesion: 0.15
Nodes (8): MelNativeTest, FlatSpectrogram, MelSpectrogram, nativeExtractFeatures(), nativeInit(), cancel(), enqueue(), TranscriptionWorker

### Community 6 - "Microphone Recorder"
Cohesion: 0.16
Nodes (9): MicrophoneRecorder, RecordingController, DictaphoneScreen(), formatDate(), formatDurationMs(), formatSize(), keepAppImport(), RecordingCard() (+1 more)

### Community 7 - "Room Database"
Cohesion: 0.15
Nodes (4): AppDatabase, get(), migrate(), SessionDao

### Community 8 - "Toast + Player UI"
Cohesion: 0.30
Nodes (14): showGoldToast(), ActionChip(), AudioPlayerCard(), FileRow(), formatDurationMs(), formatFileSize(), formatTime(), MetaCard() (+6 more)

### Community 9 - "App Strings + i18n"
Cohesion: 0.21
Nodes (4): AppLanguage, AppStrings, t(), AppStringsTest

### Community 10 - "Audio Processor"
Cohesion: 0.33
Nodes (4): AudioInfo, AudioProcessingException, AudioProcessor, FloatCollector

### Community 11 - "Transcription Foreground Service"
Cohesion: 0.27
Nodes (4): start(), stop(), TranscriptionForegroundService, updateStage()

### Community 13 - "ONNX Conversion Script"
Cohesion: 0.32
Nodes (5): EndToEndGigaAM, export_e2e_onnx(), main(), Fail conversion early if it produced an operator absent from ORT Android., validate_android_model()

### Community 18 - "Status Panel"
Cohesion: 0.57
Nodes (6): keepImports(), PulsingDot(), statusColor(), StatusDetailDialog(), StatusIcon(), StatusPanel()

### Community 21 - "Architecture Docs"
Cohesion: 0.50
Nodes (4): VPS Model Download Strategy, Offline ONNX Inference Design, GigaAM Pipeline Architecture, QazTriber Mobile App Overview

### Community 23 - "Recording Results"
Cohesion: 0.70
Nodes (4): Batch, OnAir, RecordingResult, SegmentationConfig

### Community 36 - "Community 36"
Cohesion: 0.10
Nodes (19): Java_com_example_transcriber_MelSpectrogram_nativeExtractFeatures(), Java_com_example_transcriber_MelSpectrogram_nativeInit(), MelState, fftCfg, hannWindow, melFiltersT, kf_bfly2(), kf_bfly3() (+11 more)

### Community 37 - "Community 37"
Cohesion: 0.11
Nodes (17): Auth & Approval Gate, code:bash (cd android_app && ./gradlew :app:installDebug), code:bash (cd android_app && ./gradlew :app:testDebugUnitTest), code:block3 (qaztribber_mobile/), code:block4 (Микрофон/Файл (16 кГц моно)), code:kotlin (when {), code:bash (gh release upload v2.0 path/to/QazTriber-v2.0.apk --clobber), Gate моделей (защита от старта без загруженной модели) (+9 more)

### Community 38 - "Community 38"
Cohesion: 0.24
Nodes (5): CTCDecoder, Failure, GigaAMEngine, ModelLoadResult, Success

### Community 39 - "Community 39"
Cohesion: 0.17
Nodes (11): code:bash (git clone https://github.com/nnurlan1991/qaztribber_mobile.g), code:block2 (MIT License), QazTriber Mobile, Благодарности, Возможности, Запуск проекта, Использованная модель, Лицензирование и благодарности (+3 more)

### Community 41 - "Community 41"
Cohesion: 0.22
Nodes (8): code:block1 (cd android_app), code:block2 (android_app/app/google-services.json), code:block3 (cd android_app), Troubleshooting, Авторизация (Google + Email) — подключение Firebase, Поведение без валидного Firebase, Что использовать где, Шаги

### Community 42 - "Community 42"
Cohesion: 0.25
Nodes (7): Детальный план реализации: Транскрибатор GigaAM-Multilingual для Android, Общие требования, ЭТАП 1: Конвертация весов GigaAM-Multilingual в ONNX и INT8 (Python), ЭТАП 2: Android-проект и Модуль обработки аудио (Kotlin), ЭТАП 3: Инференс ONNX Runtime и Нативный CTC-декодер (Kotlin), ЭТАП 4: UI/UX на Jetpack Compose, ЭТАП 5: Интеграция и Сборка

### Community 43 - "Community 43"
Cohesion: 0.40
Nodes (4): ЭТАП 1: Конвертация весов GigaAM-Multilingual в ONNX и INT8 квантование, ЭТАП 2: Модуль обработки аудио на Android (Resampling & Bufferization), ЭТАП 3: Локальный инференс через ONNX Runtime Mobile и CTC-декодер, ЭТАП 4: Пользовательский интерфейс на Jetpack Compose

## Knowledge Gaps
- **42 isolated node(s):** `$schema`, `type`, `TranscriptionStatus`, `Provider`, `fftCfg` (+37 more)
  These have ≤1 connection - possible missing edges or undocumented components.
- **15 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `AppContent()` connect `MainActivity Navigation` to `Compose UI Components`, `Opencode Config`, `Community 38`, `Microphone Recorder`, `Toast + Player UI`, `Audio Processor`?**
  _High betweenness centrality (0.144) - this node is a cross-community bridge._
- **Why does `Text` connect `MainActivity Navigation` to `Compose UI Components`, `Toast + Player UI`, `Status Panel`, `Microphone Recorder`?**
  _High betweenness centrality (0.114) - this node is a cross-community bridge._
- **Why does `ModelDownloader` connect `Opencode Config` to `Model Download Manager`, `MainActivity Navigation`?**
  _High betweenness centrality (0.077) - this node is a cross-community bridge._
- **Are the 41 inferred relationships involving `Text` (e.g. with `AccountScreen()` and `ModelManagementCard()`) actually correct?**
  _`Text` has 41 INFERRED edges - model-reasoned connections that need verification._
- **Are the 12 inferred relationships involving `AppContent()` (e.g. with `.add()` and `.loadModel()`) actually correct?**
  _`AppContent()` has 12 INFERRED edges - model-reasoned connections that need verification._
- **Are the 9 inferred relationships involving `HomeScreen()` (e.g. with `QazTopBar()` and `QazGlassCard()`) actually correct?**
  _`HomeScreen()` has 9 INFERRED edges - model-reasoned connections that need verification._
- **What connects `Fail conversion early if it produced an operator absent from ORT Android.`, `$schema`, `type` to the rest of the system?**
  _47 weakly-connected nodes found - possible documentation gaps or missing edges._