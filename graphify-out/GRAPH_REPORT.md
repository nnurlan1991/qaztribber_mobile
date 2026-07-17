# Graph Report - .  (2026-07-17)

## Corpus Check
- 0 files · ~0 words
- Verdict: corpus is large enough that graph structure adds value.

## Summary
- 312 nodes · 552 edges · 39 communities (20 shown, 19 thin omitted)
- Extraction: 88% EXTRACTED · 12% INFERRED · 0% AMBIGUOUS · INFERRED: 68 edges (avg confidence: 0.82)
- Token cost: 0 input · 0 output

## Community Hubs (Navigation)
- [[_COMMUNITY_UI Navigation & Screens|UI Navigation & Screens]]
- [[_COMMUNITY_ASR Pipeline & Models|ASR Pipeline & Models]]
- [[_COMMUNITY_Config & Auth|Config & Auth]]
- [[_COMMUNITY_Session Database (Room)|Session Database (Room)]]
- [[_COMMUNITY_File Storage|File Storage]]
- [[_COMMUNITY_Microphone Recording|Microphone Recording]]
- [[_COMMUNITY_Model Conversion (PyTorch→ONNX)|Model Conversion (PyTorch→ONNX)]]
- [[_COMMUNITY_Audio Processing|Audio Processing]]
- [[_COMMUNITY_Recording Service|Recording Service]]
- [[_COMMUNITY_Model Storage|Model Storage]]
- [[_COMMUNITY_Model Management UI|Model Management UI]]
- [[_COMMUNITY_Dictaphone Scanner|Dictaphone Scanner]]
- [[_COMMUNITY_Session Detail UI|Session Detail UI]]
- [[_COMMUNITY_Audio Compression (WAV→AAC)|Audio Compression (WAV→AAC)]]
- [[_COMMUNITY_History Screen UI|History Screen UI]]
- [[_COMMUNITY_Status Panel UI|Status Panel UI]]
- [[_COMMUNITY_Segmentation Config|Segmentation Config]]
- [[_COMMUNITY_Transcription Resumer|Transcription Resumer]]
- [[_COMMUNITY_WAV Writer|WAV Writer]]
- [[_COMMUNITY_App Database|App Database]]
- [[_COMMUNITY_VS Code Settings|VS Code Settings]]
- [[_COMMUNITY_Transcription Status|Transcription Status]]
- [[_COMMUNITY_ONNX Runtime|ONNX Runtime]]
- [[_COMMUNITY_Mel Spectrogram|Mel Spectrogram]]
- [[_COMMUNITY_VPS Download|VPS Download]]
- [[_COMMUNITY_Firebase Auth|Firebase Auth]]
- [[_COMMUNITY_Pipeline Architecture|Pipeline Architecture]]
- [[_COMMUNITY_ONNX Dependency|ONNX Dependency]]
- [[_COMMUNITY_Compose UI|Compose UI]]
- [[_COMMUNITY_WorkManager|WorkManager]]
- [[_COMMUNITY_Room Database|Room Database]]

## God Nodes (most connected - your core abstractions)
1. `Text` - 33 edges
2. `TranscriberApp()` - 21 edges
3. `GigaAMEngine` - 21 edges
4. `FileStorage` - 18 edges
5. `AppContent()` - 17 edges
6. `HomeScreen()` - 14 edges
7. `AuthManager` - 14 edges
8. `AudioProcessor` - 13 edges
9. `SessionRepository` - 12 edges
10. `RecordingService` - 11 edges

## Surprising Connections (you probably didn't know these)
- `EndToEndGigaAM` --semantically_similar_to--> `GigaAMEngine`  [INFERRED] [semantically similar]
  convert_gigaam.py → android_app/app/src/main/java/com/example/transcriber/GigaAMEngine.kt
- `MicrophoneRecorder` --participate_in--> `ASR Pipeline: Mic→Mel→ONNX→CTC`  [INFERRED]
  android_app/app/src/main/java/com/example/transcriber/MicrophoneRecorder.kt → CLAUDE.md
- `SpeechViewModel.kt` --references--> `GigaAMEngine`  [EXTRACTED]
  План_Реализации_Агентам.md → android_app/app/src/main/java/com/example/transcriber/GigaAMEngine.kt
- `GigaAMEngine` --calls--> `CTC Decoder`  [EXTRACTED]
  android_app/app/src/main/java/com/example/transcriber/GigaAMEngine.kt → CLAUDE.md
- `GigaAM Multilingual Model` --rationale_for--> `GigaAMEngine`  [EXTRACTED]
  CLAUDE.md → android_app/app/src/main/java/com/example/transcriber/GigaAMEngine.kt

## Communities (39 total, 19 thin omitted)

### Community 0 - "UI Navigation & Screens"
Cohesion: 0.12
Nodes (44): About, Account, AppContent(), AudioSection(), Detail, Dictaphone, formatBytes(), HeaderRow() (+36 more)

### Community 1 - "ASR Pipeline & Models"
Cohesion: 0.08
Nodes (22): CTC Decoder, GigaAM Multilingual Model, CTC Greedy Decoding, Mel Spectrogram Feature Extraction, ASR Pipeline: Mic→Mel→ONNX→CTC, Android App Assets, gigaam_200m_int8.onnx, mel_filters.json (+14 more)

### Community 2 - "Config & Auth"
Cohesion: 0.12
Nodes (14): type, url, mcp, Figma, $schema, AuthException, AuthManager, User (+6 more)

### Community 3 - "Session Database (Room)"
Cohesion: 0.09
Nodes (3): SessionDao, SessionEntity, SessionRepository

### Community 5 - "Microphone Recording"
Cohesion: 0.16
Nodes (8): 3-Hour Recording Limit, MicrophoneRecorder, RecordingController, DictaphoneScreen(), formatDate(), formatDurationMs(), formatSize(), RecordingCard()

### Community 6 - "Model Conversion (PyTorch→ONNX)"
Cohesion: 0.16
Nodes (12): Android-Safe Quantization (no ConvInteger), INT8 Dynamic Quantization, EndToEndGigaAM, validate_android_model, export_e2e_onnx(), main(), Fail conversion early if it produced an operator absent from ORT Android., onnxruntime (+4 more)

### Community 7 - "Audio Processing"
Cohesion: 0.33
Nodes (4): AudioProcessor, AudioInfo, AudioProcessingException, FloatCollector

### Community 11 - "Model Management UI"
Cohesion: 0.25
Nodes (6): formatMb(), ModelManagementCard(), DownloadState, DownloadStatusPanel(), ModelDownloadCard(), OnboardingScreen()

### Community 13 - "Session Detail UI"
Cohesion: 0.36
Nodes (7): ActionChip(), AudioPlayerCard(), formatDurationMs(), formatTime(), MetaCard(), MetaRow(), SessionDetailScreen()

### Community 15 - "History Screen UI"
Cohesion: 0.52
Nodes (6): formatDate(), formatDurationMs(), HistoryScreen(), SessionCard(), StatusBadge(), statusColor()

### Community 16 - "Status Panel UI"
Cohesion: 0.50
Nodes (3): PulsingDot(), StatusIcon(), StatusPanel()

### Community 17 - "Segmentation Config"
Cohesion: 0.50
Nodes (4): Batch, OnAir, RecordingResult, SegmentationConfig

## Knowledge Gaps
- **32 isolated node(s):** `GigaAM-Multilingual Mobile ASR`, `mel_filters.json`, `SpeechToTextScreen.kt`, `onnxruntime`, `torch` (+27 more)
  These have ≤1 connection - possible missing edges or undocumented components.
- **19 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `GigaAMEngine` connect `ASR Pipeline & Models` to `UI Navigation & Screens`, `Recording Service`, `Model Conversion (PyTorch→ONNX)`?**
  _High betweenness centrality (0.137) - this node is a cross-community bridge._
- **Why does `AppContent()` connect `UI Navigation & Screens` to `ASR Pipeline & Models`, `Config & Auth`, `Microphone Recording`, `Audio Processing`, `Session Detail UI`, `History Screen UI`?**
  _High betweenness centrality (0.125) - this node is a cross-community bridge._
- **Why does `HistoryScreen()` connect `History Screen UI` to `UI Navigation & Screens`, `Session Database (Room)`?**
  _High betweenness centrality (0.114) - this node is a cross-community bridge._
- **Are the 21 inferred relationships involving `Text` (e.g. with `AccountScreen.kt` and `ModelManagementCard()`) actually correct?**
  _`Text` has 21 INFERRED edges - model-reasoned connections that need verification._
- **Are the 4 inferred relationships involving `TranscriberApp()` (e.g. with `.add()` and `.startRecording()`) actually correct?**
  _`TranscriberApp()` has 4 INFERRED edges - model-reasoned connections that need verification._
- **Are the 5 inferred relationships involving `GigaAMEngine` (e.g. with `.onCreate()` and `MelSpectrogram`) actually correct?**
  _`GigaAMEngine` has 5 INFERRED edges - model-reasoned connections that need verification._
- **Are the 8 inferred relationships involving `AppContent()` (e.g. with `.loadModel()` and `.startRecording()`) actually correct?**
  _`AppContent()` has 8 INFERRED edges - model-reasoned connections that need verification._