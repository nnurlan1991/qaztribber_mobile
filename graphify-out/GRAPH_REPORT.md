# Graph Report - .  (2026-07-19)

## Corpus Check
- 101 files · ~139,273 words
- Verdict: corpus is large enough that graph structure adds value.

## Summary
- 335 nodes · 591 edges · 34 communities (21 shown, 13 thin omitted)
- Extraction: 82% EXTRACTED · 18% INFERRED · 0% AMBIGUOUS · INFERRED: 105 edges (avg confidence: 0.8)
- Token cost: 0 input · 0 output

## Community Hubs (Navigation)
- [[_COMMUNITY_UI Components & Home|UI Components & Home]]
- [[_COMMUNITY_MainActivity & Navigation|MainActivity & Navigation]]
- [[_COMMUNITY_ONNX Inference & CTC|ONNX Inference & CTC]]
- [[_COMMUNITY_i18n AppStrings|i18n AppStrings]]
- [[_COMMUNITY_Session Entity & Repo|Session Entity & Repo]]
- [[_COMMUNITY_Microphone Recording|Microphone Recording]]
- [[_COMMUNITY_Room Database|Room Database]]
- [[_COMMUNITY_Auth Manager|Auth Manager]]
- [[_COMMUNITY_Audio Processing|Audio Processing]]
- [[_COMMUNITY_Foreground Service|Foreground Service]]
- [[_COMMUNITY_Model Storage|Model Storage]]
- [[_COMMUNITY_ONNX Conversion Script|ONNX Conversion Script]]
- [[_COMMUNITY_Dictaphone Scanner|Dictaphone Scanner]]
- [[_COMMUNITY_Recording Service|Recording Service]]
- [[_COMMUNITY_Audio Compression|Audio Compression]]
- [[_COMMUNITY_Model Download Manager|Model Download Manager]]
- [[_COMMUNITY_Editor Config|Editor Config]]
- [[_COMMUNITY_Status Panel UI|Status Panel UI]]
- [[_COMMUNITY_Architecture Rationale|Architecture Rationale]]
- [[_COMMUNITY_Completion Feedback|Completion Feedback]]
- [[_COMMUNITY_Segmentation Config|Segmentation Config]]
- [[_COMMUNITY_WAV Writer|WAV Writer]]
- [[_COMMUNITY_VSCode Settings|VSCode Settings]]
- [[_COMMUNITY_Transcription Status|Transcription Status]]
- [[_COMMUNITY_WAV-AAC Compression Rationale|WAV-AAC Compression Rationale]]

## God Nodes (most connected - your core abstractions)
1. `Text` - 47 edges
2. `AppContent()` - 16 edges
3. `HomeScreen()` - 15 edges
4. `AuthManager` - 14 edges
5. `SessionDao` - 14 edges
6. `QazTopBar()` - 12 edges
7. `TranscriptionForegroundService` - 11 edges
8. `TranscriberRoot()` - 10 edges
9. `AudioProcessor` - 9 edges
10. `SettingsScreen()` - 9 edges

## Surprising Connections (you probably didn't know these)
- `RenameSessionDialog()` --calls--> `Text`  [INFERRED]
  ui/QazComponents.kt → android_app/app/src/main/java/com/example/transcriber/MainActivity.kt
- `StatusDetailDialog()` --calls--> `Text`  [INFERRED]
  ui/StatusPanel.kt → android_app/app/src/main/java/com/example/transcriber/MainActivity.kt
- `SessionFilesDialog()` --calls--> `Text`  [INFERRED]
  ui/SessionDetailScreen.kt → android_app/app/src/main/java/com/example/transcriber/MainActivity.kt
- `FileRow()` --calls--> `Text`  [INFERRED]
  ui/SessionDetailScreen.kt → android_app/app/src/main/java/com/example/transcriber/MainActivity.kt
- `ActionChip()` --calls--> `Text`  [INFERRED]
  android_app/app/src/main/java/com/example/transcriber/ui/SessionDetailScreen.kt → android_app/app/src/main/java/com/example/transcriber/MainActivity.kt

## Hyperedges (group relationships)
- **GigaAM Transcription Pipeline** — claude_md_pipeline_arch, claude_md_offline_inference, claude_md_model_download_strategy [EXTRACTED 0.95]

## Communities (34 total, 13 thin omitted)

### Community 0 - "UI Components & Home"
Cohesion: 0.10
Nodes (39): formatTimerSeconds(), HeaderRow(), HomeScreen(), PendingFileCard(), SourceCard(), Text, AboutScreen(), AboutSectionCard() (+31 more)

### Community 1 - "MainActivity & Navigation"
Cohesion: 0.09
Nodes (30): About, Account, AppContent(), AudioSection(), Detail, Dictaphone, formatBytes(), formatDateHome() (+22 more)

### Community 2 - "ONNX Inference & CTC"
Cohesion: 0.13
Nodes (8): CTCDecoder, Failure, GigaAMEngine, ModelLoadResult, Success, FlatSpectrogram, MelSpectrogram, TranscriptionWorker

### Community 4 - "i18n AppStrings"
Cohesion: 0.14
Nodes (16): AppLanguage, t(), showGoldToast(), RenameSessionDialog(), ActionChip(), AudioPlayerCard(), FileRow(), formatDurationMs() (+8 more)

### Community 6 - "Microphone Recording"
Cohesion: 0.15
Nodes (8): transcribeAudioFile(), MicrophoneRecorder, RecordingController, DictaphoneScreen(), formatDate(), formatDurationMs(), formatSize(), RecordingCard()

### Community 8 - "Auth Manager"
Cohesion: 0.27
Nodes (4): AuthException, AuthManager, User, Error

### Community 9 - "Audio Processing"
Cohesion: 0.33
Nodes (4): AudioInfo, AudioProcessingException, AudioProcessor, FloatCollector

### Community 12 - "ONNX Conversion Script"
Cohesion: 0.32
Nodes (5): EndToEndGigaAM, export_e2e_onnx(), main(), Fail conversion early if it produced an operator absent from ORT Android., validate_android_model()

### Community 17 - "Editor Config"
Cohesion: 0.33
Nodes (5): type, url, mcp, Figma, $schema

### Community 18 - "Status Panel UI"
Cohesion: 0.53
Nodes (4): PulsingDot(), statusColor(), StatusDetailDialog(), StatusIcon()

### Community 20 - "Architecture Rationale"
Cohesion: 0.50
Nodes (4): VPS Model Download Strategy, Offline ONNX Inference Design, GigaAM Pipeline Architecture, QazTriber Mobile App Overview

### Community 22 - "Segmentation Config"
Cohesion: 0.50
Nodes (4): Batch, OnAir, RecordingResult, SegmentationConfig

## Knowledge Gaps
- **22 isolated node(s):** `$schema`, `type`, `RecordingResult`, `OnAir`, `Batch` (+17 more)
  These have ≤1 connection - possible missing edges or undocumented components.
- **13 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `AppContent()` connect `MainActivity & Navigation` to `UI Components & Home`, `ONNX Inference & CTC`, `i18n AppStrings`, `Microphone Recording`, `Audio Processing`?**
  _High betweenness centrality (0.215) - this node is a cross-community bridge._
- **Why does `Text` connect `UI Components & Home` to `MainActivity & Navigation`, `Status Panel UI`, `i18n AppStrings`, `Microphone Recording`?**
  _High betweenness centrality (0.152) - this node is a cross-community bridge._
- **Why does `ModelDownloader` connect `MainActivity & Navigation` to `Auth Manager`?**
  _High betweenness centrality (0.091) - this node is a cross-community bridge._
- **Are the 35 inferred relationships involving `Text` (e.g. with `AccountScreen()` and `ModelManagementCard()`) actually correct?**
  _`Text` has 35 INFERRED edges - model-reasoned connections that need verification._
- **Are the 9 inferred relationships involving `AppContent()` (e.g. with `.add()` and `.loadModel()`) actually correct?**
  _`AppContent()` has 9 INFERRED edges - model-reasoned connections that need verification._
- **Are the 8 inferred relationships involving `HomeScreen()` (e.g. with `QazTopBar()` and `QazGlassCard()`) actually correct?**
  _`HomeScreen()` has 8 INFERRED edges - model-reasoned connections that need verification._
- **What connects `Fail conversion early if it produced an operator absent from ORT Android.`, `$schema`, `type` to the rest of the system?**
  _27 weakly-connected nodes found - possible documentation gaps or missing edges._