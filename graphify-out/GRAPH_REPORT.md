# Graph Report - .  (2026-07-18)

## Corpus Check
- 100 files · ~137,711 words
- Verdict: corpus is large enough that graph structure adds value.

## Summary
- 345 nodes · 569 edges · 32 communities (18 shown, 14 thin omitted)
- Extraction: 83% EXTRACTED · 17% INFERRED · 0% AMBIGUOUS · INFERRED: 96 edges (avg confidence: 0.8)
- Token cost: 0 input · 0 output

## Community Hubs (Navigation)
- [[_COMMUNITY_UI Shell & Navigation|UI Shell & Navigation]]
- [[_COMMUNITY_Compose Screens|Compose Screens]]
- [[_COMMUNITY_ONNX Inference Engine|ONNX Inference Engine]]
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
- [[_COMMUNITY_Community 17|Community 17]]
- [[_COMMUNITY_Community 18|Community 18]]
- [[_COMMUNITY_Community 19|Community 19]]
- [[_COMMUNITY_Community 20|Community 20]]
- [[_COMMUNITY_Community 21|Community 21]]
- [[_COMMUNITY_Community 22|Community 22]]
- [[_COMMUNITY_Community 23|Community 23]]
- [[_COMMUNITY_Community 24|Community 24]]

## God Nodes (most connected - your core abstractions)
1. `Text` - 42 edges
2. `FileStorage` - 19 edges
3. `AppContent()` - 16 edges
4. `HomeScreen()` - 15 edges
5. `SessionRepository` - 14 edges
6. `AuthManager` - 13 edges
7. `SessionDao` - 12 edges
8. `QazTopBar()` - 11 edges
9. `SettingsScreen()` - 9 edges
10. `TranscriptionForegroundService` - 9 edges

## Surprising Connections (you probably didn't know these)
- `QazOutlinedButton()` --calls--> `Text`  [INFERRED]
  android_app/app/src/main/java/com/example/transcriber/ui/QazComponents.kt → android_app/app/src/main/java/com/example/transcriber/MainActivity.kt
- `TranscriberRoot()` --calls--> `AuthScreen()`  [INFERRED]
  android_app/app/src/main/java/com/example/transcriber/MainActivity.kt → android_app/app/src/main/java/com/example/transcriber/ui/AuthScreen.kt
- `ModelManagementCard()` --calls--> `Text`  [INFERRED]
  android_app/app/src/main/java/com/example/transcriber/ui/AccountScreen.kt → android_app/app/src/main/java/com/example/transcriber/MainActivity.kt
- `DownloadStatusPanel()` --calls--> `Text`  [INFERRED]
  android_app/app/src/main/java/com/example/transcriber/ui/DownloadStatusPanel.kt → android_app/app/src/main/java/com/example/transcriber/MainActivity.kt
- `StatusPanel()` --calls--> `Text`  [INFERRED]
  android_app/app/src/main/java/com/example/transcriber/ui/StatusPanel.kt → android_app/app/src/main/java/com/example/transcriber/MainActivity.kt

## Communities (32 total, 14 thin omitted)

### Community 0 - "UI Shell & Navigation"
Cohesion: 0.08
Nodes (37): About, Account, AudioSection(), Dictaphone, formatBytes(), formatDateHome(), formatDuration(), formatDurationMsHome() (+29 more)

### Community 1 - "Compose Screens"
Cohesion: 0.11
Nodes (30): HeaderRow(), Text, AboutScreen(), AboutSectionCard(), TechItem(), AccountScreen(), AuthScreen(), GoogleG() (+22 more)

### Community 2 - "ONNX Inference Engine"
Cohesion: 0.09
Nodes (9): CTCDecoder, Failure, GigaAMEngine, ModelLoadResult, Success, MainActivity, FlatSpectrogram, MelSpectrogram (+1 more)

### Community 3 - "Model Downloader & Config"
Cohesion: 0.10
Nodes (21): type, url, mcp, Figma, $schema, AppContent(), Detail, OnboardingGate() (+13 more)

### Community 4 - "Recording Pipeline"
Cohesion: 0.13
Nodes (9): transcribeAudioFile(), MicrophoneRecorder, RecordingController, formatMb(), ModelManagementCard(), DownloadState, DownloadStatusPanel(), formatBytes() (+1 more)

### Community 5 - "Auth & App Lifecycle"
Cohesion: 0.18
Nodes (6): AuthException, AuthManager, User, Error, get(), TranscriberApp

### Community 9 - "Community 9"
Cohesion: 0.29
Nodes (4): AudioInfo, AudioProcessingException, AudioProcessor, FloatCollector

### Community 14 - "Community 14"
Cohesion: 0.32
Nodes (5): EndToEndGigaAM, export_e2e_onnx(), main(), Fail conversion early if it produced an operator absent from ORT Android., validate_android_model()

### Community 16 - "Community 16"
Cohesion: 0.47
Nodes (3): AppLanguage, AppStrings, t()

### Community 17 - "Community 17"
Cohesion: 0.53
Nodes (4): PulsingDot(), statusColor(), StatusIcon(), StatusPanel()

### Community 20 - "Community 20"
Cohesion: 0.40
Nodes (4): Batch, OnAir, RecordingResult, SegmentationConfig

## Knowledge Gaps
- **23 isolated node(s):** `$schema`, `type`, `SegmentationConfig`, `RecordingResult`, `OnAir` (+18 more)
  These have ≤1 connection - possible missing edges or undocumented components.
- **14 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `AppContent()` connect `Model Downloader & Config` to `UI Shell & Navigation`, `Compose Screens`, `ONNX Inference Engine`, `Recording Pipeline`, `Community 9`?**
  _High betweenness centrality (0.181) - this node is a cross-community bridge._
- **Why does `Text` connect `Compose Screens` to `UI Shell & Navigation`, `Community 17`, `Model Downloader & Config`, `Recording Pipeline`?**
  _High betweenness centrality (0.118) - this node is a cross-community bridge._
- **Are the 30 inferred relationships involving `Text` (e.g. with `AccountScreen()` and `ModelManagementCard()`) actually correct?**
  _`Text` has 30 INFERRED edges - model-reasoned connections that need verification._
- **Are the 9 inferred relationships involving `AppContent()` (e.g. with `.add()` and `.loadModel()`) actually correct?**
  _`AppContent()` has 9 INFERRED edges - model-reasoned connections that need verification._
- **Are the 8 inferred relationships involving `HomeScreen()` (e.g. with `QazTopBar()` and `QazGlassCard()`) actually correct?**
  _`HomeScreen()` has 8 INFERRED edges - model-reasoned connections that need verification._
- **What connects `Fail conversion early if it produced an operator absent from ORT Android.`, `$schema`, `type` to the rest of the system?**
  _24 weakly-connected nodes found - possible documentation gaps or missing edges._
- **Should `UI Shell & Navigation` be split into smaller, more focused modules?**
  _Cohesion score 0.07665505226480836 - nodes in this community are weakly interconnected._