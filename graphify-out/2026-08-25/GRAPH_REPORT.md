# Graph Report - .  (2026-07-23)

## Corpus Check
- 104 files · ~140,466 words
- Verdict: corpus is large enough that graph structure adds value.

## Summary
- 352 nodes · 634 edges · 36 communities (23 shown, 13 thin omitted)
- Extraction: 83% EXTRACTED · 17% INFERRED · 0% AMBIGUOUS · INFERRED: 107 edges (avg confidence: 0.8)
- Token cost: 0 input · 0 output

## Community Hubs (Navigation)
- [[_COMMUNITY_Compose UI Components|Compose UI Components]]
- [[_COMMUNITY_MainActivity Navigation|MainActivity Navigation]]
- [[_COMMUNITY_Opencode Config|Opencode Config]]
- [[_COMMUNITY_ONNX Inference Engine|ONNX Inference Engine]]
- [[_COMMUNITY_Session Repository + DAO|Session Repository + DAO]]
- [[_COMMUNITY_Microphone Recorder|Microphone Recorder]]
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
- [[_COMMUNITY_Architecture Docs|Architecture Docs]]
- [[_COMMUNITY_Completion Feedback|Completion Feedback]]
- [[_COMMUNITY_Recording Results|Recording Results]]
- [[_COMMUNITY_WAV Writer|WAV Writer]]
- [[_COMMUNITY_VSCode Settings|VSCode Settings]]
- [[_COMMUNITY_Transcription Status Enum|Transcription Status Enum]]
- [[_COMMUNITY_WAV-to-AAC Auto Compression|WAV-to-AAC Auto Compression]]

## God Nodes (most connected - your core abstractions)
1. `Text` - 49 edges
2. `AppContent()` - 17 edges
3. `HomeScreen()` - 16 edges
4. `AuthManager` - 16 edges
5. `QazTopBar()` - 12 edges
6. `TranscriberRoot()` - 11 edges
7. `TranscriptionForegroundService` - 11 edges
8. `SettingsScreen()` - 10 edges
9. `AudioProcessor` - 9 edges
10. `GigaAMEngine` - 9 edges

## Surprising Connections (you probably didn't know these)
- `PendingApprovalScreen()` --calls--> `Text`  [INFERRED]
  src/main/java/com/example/transcriber/ui/PendingApprovalScreen.kt → android_app/app/src/main/java/com/example/transcriber/MainActivity.kt
- `StatusDetailDialog()` --calls--> `Text`  [INFERRED]
  ui/StatusPanel.kt → android_app/app/src/main/java/com/example/transcriber/MainActivity.kt
- `SessionFilesDialog()` --calls--> `Text`  [INFERRED]
  ui/SessionDetailScreen.kt → android_app/app/src/main/java/com/example/transcriber/MainActivity.kt
- `FileRow()` --calls--> `Text`  [INFERRED]
  ui/SessionDetailScreen.kt → android_app/app/src/main/java/com/example/transcriber/MainActivity.kt
- `RenameSessionDialog()` --calls--> `t()`  [INFERRED]
  ui/QazComponents.kt → android_app/app/src/main/java/com/example/transcriber/ui/AppStrings.kt

## Communities (36 total, 13 thin omitted)

### Community 0 - "Compose UI Components"
Cohesion: 0.11
Nodes (36): HomeScreen(), SourceCard(), Text, AboutScreen(), AboutSectionCard(), TechItem(), AccountScreen(), formatMb() (+28 more)

### Community 1 - "MainActivity Navigation"
Cohesion: 0.13
Nodes (31): About, Account, AppContent(), AudioSection(), Detail, Dictaphone, formatBytes(), formatDateHome() (+23 more)

### Community 2 - "Opencode Config"
Cohesion: 0.13
Nodes (13): type, url, mcp, Figma, $schema, AuthException, AuthManager, User (+5 more)

### Community 3 - "ONNX Inference Engine"
Cohesion: 0.13
Nodes (8): CTCDecoder, Failure, GigaAMEngine, ModelLoadResult, Success, FlatSpectrogram, MelSpectrogram, TranscriptionWorker

### Community 6 - "Microphone Recorder"
Cohesion: 0.16
Nodes (7): MicrophoneRecorder, RecordingController, DictaphoneScreen(), formatDate(), formatDurationMs(), formatSize(), RecordingCard()

### Community 8 - "Toast + Player UI"
Cohesion: 0.21
Nodes (13): showGoldToast(), ActionChip(), AudioPlayerCard(), FileRow(), formatDurationMs(), formatFileSize(), formatTime(), MetaCard() (+5 more)

### Community 9 - "App Strings + i18n"
Cohesion: 0.19
Nodes (3): AppLanguage, t(), PendingApprovalScreen()

### Community 10 - "Audio Processor"
Cohesion: 0.33
Nodes (4): AudioInfo, AudioProcessingException, AudioProcessor, FloatCollector

### Community 13 - "ONNX Conversion Script"
Cohesion: 0.32
Nodes (5): EndToEndGigaAM, export_e2e_onnx(), main(), Fail conversion early if it produced an operator absent from ORT Android., validate_android_model()

### Community 18 - "Status Panel"
Cohesion: 0.53
Nodes (4): PulsingDot(), statusColor(), StatusDetailDialog(), StatusIcon()

### Community 21 - "Architecture Docs"
Cohesion: 0.50
Nodes (4): VPS Model Download Strategy, Offline ONNX Inference Design, GigaAM Pipeline Architecture, QazTriber Mobile App Overview

### Community 23 - "Recording Results"
Cohesion: 0.50
Nodes (4): Batch, OnAir, RecordingResult, SegmentationConfig

## Knowledge Gaps
- **12 isolated node(s):** `$schema`, `type`, `RecordingResult`, `OnAir`, `Batch` (+7 more)
  These have ≤1 connection - possible missing edges or undocumented components.
- **13 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `AppContent()` connect `MainActivity Navigation` to `Compose UI Components`, `Opencode Config`, `ONNX Inference Engine`, `Microphone Recorder`, `Toast + Player UI`, `Audio Processor`?**
  _High betweenness centrality (0.206) - this node is a cross-community bridge._
- **Why does `Text` connect `Compose UI Components` to `MainActivity Navigation`, `Microphone Recorder`, `Toast + Player UI`, `App Strings + i18n`, `Status Panel`?**
  _High betweenness centrality (0.155) - this node is a cross-community bridge._
- **Why does `ModelDownloader` connect `Opencode Config` to `MainActivity Navigation`?**
  _High betweenness centrality (0.092) - this node is a cross-community bridge._
- **Are the 36 inferred relationships involving `Text` (e.g. with `AccountScreen()` and `ModelManagementCard()`) actually correct?**
  _`Text` has 36 INFERRED edges - model-reasoned connections that need verification._
- **Are the 9 inferred relationships involving `AppContent()` (e.g. with `.add()` and `.loadModel()`) actually correct?**
  _`AppContent()` has 9 INFERRED edges - model-reasoned connections that need verification._
- **Are the 8 inferred relationships involving `HomeScreen()` (e.g. with `QazTopBar()` and `QazGlassCard()`) actually correct?**
  _`HomeScreen()` has 8 INFERRED edges - model-reasoned connections that need verification._
- **Are the 10 inferred relationships involving `QazTopBar()` (e.g. with `Text` and `HomeScreen()`) actually correct?**
  _`QazTopBar()` has 10 INFERRED edges - model-reasoned connections that need verification._