# Graph Report - .  (2026-07-18)

## Corpus Check
- 10 files · ~138,274 words
- Verdict: corpus is large enough that graph structure adds value.

## Summary
- 307 nodes · 530 edges · 31 communities (19 shown, 12 thin omitted)
- Extraction: 81% EXTRACTED · 19% INFERRED · 0% AMBIGUOUS · INFERRED: 100 edges (avg confidence: 0.8)
- Token cost: 0 input · 0 output

## Community Hubs (Navigation)
- [[_COMMUNITY_UI Shell & Navigation|UI Shell & Navigation]]
- [[_COMMUNITY_Compose Screens|Compose Screens]]
- [[_COMMUNITY_Model Downloader & Config|Model Downloader & Config]]
- [[_COMMUNITY_Recording Pipeline|Recording Pipeline]]
- [[_COMMUNITY_Auth & App Lifecycle|Auth & App Lifecycle]]
- [[_COMMUNITY_File Storage Layer|File Storage Layer]]
- [[_COMMUNITY_Session Repository & DB|Session Repository & DB]]
- [[_COMMUNITY_Community 8|Community 8]]
- [[_COMMUNITY_Community 9|Community 9]]
- [[_COMMUNITY_Community 10|Community 10]]
- [[_COMMUNITY_Community 11|Community 11]]
- [[_COMMUNITY_Community 12|Community 12]]
- [[_COMMUNITY_Community 13|Community 13]]
- [[_COMMUNITY_Community 14|Community 14]]
- [[_COMMUNITY_Community 15|Community 15]]
- [[_COMMUNITY_Community 16|Community 16]]
- [[_COMMUNITY_Community 18|Community 18]]
- [[_COMMUNITY_Community 19|Community 19]]
- [[_COMMUNITY_Community 20|Community 20]]
- [[_COMMUNITY_Community 21|Community 21]]
- [[_COMMUNITY_Community 22|Community 22]]
- [[_COMMUNITY_Community 26|Community 26]]

## God Nodes (most connected - your core abstractions)
1. `Text` - 43 edges
2. `FileStorage` - 18 edges
3. `AppContent()` - 16 edges
4. `HomeScreen()` - 15 edges
5. `AuthManager` - 14 edges
6. `QazTopBar()` - 12 edges
7. `TranscriptionForegroundService` - 11 edges
8. `TranscriberRoot()` - 10 edges
9. `AudioProcessor` - 9 edges
10. `SettingsScreen()` - 9 edges

## Surprising Connections (you probably didn't know these)
- `RenameSessionDialog()` --calls--> `t()`  [INFERRED]
  ui/QazComponents.kt → android_app/app/src/main/java/com/example/transcriber/ui/AppStrings.kt
- `ActionChip()` --calls--> `Text`  [INFERRED]
  android_app/app/src/main/java/com/example/transcriber/ui/SessionDetailScreen.kt → android_app/app/src/main/java/com/example/transcriber/MainActivity.kt
- `RenameSessionDialog()` --calls--> `Text`  [INFERRED]
  ui/QazComponents.kt → android_app/app/src/main/java/com/example/transcriber/MainActivity.kt
- `get()` --calls--> `Error`  [INFERRED]
  android_app/app/src/main/java/com/example/transcriber/TranscriberApp.kt → android_app/app/src/main/java/com/example/transcriber/ModelDownloader.kt
- `TranscriberRoot()` --calls--> `AuthScreen()`  [INFERRED]
  android_app/app/src/main/java/com/example/transcriber/MainActivity.kt → android_app/app/src/main/java/com/example/transcriber/ui/AuthScreen.kt

## Communities (31 total, 12 thin omitted)

### Community 0 - "UI Shell & Navigation"
Cohesion: 0.10
Nodes (42): formatTimerSeconds(), HeaderRow(), HomeScreen(), PendingFileCard(), SourceCard(), Text, AboutScreen(), AboutSectionCard() (+34 more)

### Community 1 - "Compose Screens"
Cohesion: 0.10
Nodes (26): About, Account, AppContent(), AudioSection(), Detail, Dictaphone, formatBytes(), formatDateHome() (+18 more)

### Community 3 - "Model Downloader & Config"
Cohesion: 0.13
Nodes (13): type, url, mcp, Figma, $schema, AuthException, AuthManager, User (+5 more)

### Community 4 - "Recording Pipeline"
Cohesion: 0.13
Nodes (8): CTCDecoder, Failure, GigaAMEngine, ModelLoadResult, Success, FlatSpectrogram, MelSpectrogram, TranscriptionWorker

### Community 6 - "File Storage Layer"
Cohesion: 0.15
Nodes (8): transcribeAudioFile(), MicrophoneRecorder, RecordingController, DictaphoneScreen(), formatDate(), formatDurationMs(), formatSize(), RecordingCard()

### Community 7 - "Session Repository & DB"
Cohesion: 0.33
Nodes (4): AudioInfo, AudioProcessingException, AudioProcessor, FloatCollector

### Community 9 - "Community 9"
Cohesion: 0.29
Nodes (8): showGoldToast(), ActionChip(), AudioPlayerCard(), formatDurationMs(), formatTime(), MetaCard(), MetaRow(), openSessionFolder()

### Community 11 - "Community 11"
Cohesion: 0.32
Nodes (5): EndToEndGigaAM, export_e2e_onnx(), main(), Fail conversion early if it produced an operator absent from ORT Android., validate_android_model()

### Community 16 - "Community 16"
Cohesion: 0.50
Nodes (3): PulsingDot(), StatusIcon(), StatusPanel()

### Community 19 - "Community 19"
Cohesion: 0.50
Nodes (4): Batch, OnAir, RecordingResult, SegmentationConfig

## Knowledge Gaps
- **22 isolated node(s):** `$schema`, `type`, `RecordingResult`, `OnAir`, `Batch` (+17 more)
  These have ≤1 connection - possible missing edges or undocumented components.
- **12 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `AppContent()` connect `Compose Screens` to `UI Shell & Navigation`, `Model Downloader & Config`, `Recording Pipeline`, `File Storage Layer`, `Session Repository & DB`, `Community 9`?**
  _High betweenness centrality (0.191) - this node is a cross-community bridge._
- **Why does `Text` connect `UI Shell & Navigation` to `Community 16`, `Compose Screens`, `File Storage Layer`, `Community 9`?**
  _High betweenness centrality (0.126) - this node is a cross-community bridge._
- **Why does `ModelDownloader` connect `Model Downloader & Config` to `Compose Screens`?**
  _High betweenness centrality (0.088) - this node is a cross-community bridge._
- **Are the 31 inferred relationships involving `Text` (e.g. with `AccountScreen()` and `ModelManagementCard()`) actually correct?**
  _`Text` has 31 INFERRED edges - model-reasoned connections that need verification._
- **Are the 9 inferred relationships involving `AppContent()` (e.g. with `.add()` and `.loadModel()`) actually correct?**
  _`AppContent()` has 9 INFERRED edges - model-reasoned connections that need verification._
- **Are the 8 inferred relationships involving `HomeScreen()` (e.g. with `QazTopBar()` and `QazGlassCard()`) actually correct?**
  _`HomeScreen()` has 8 INFERRED edges - model-reasoned connections that need verification._
- **What connects `Fail conversion early if it produced an operator absent from ORT Android.`, `$schema`, `type` to the rest of the system?**
  _23 weakly-connected nodes found - possible documentation gaps or missing edges._