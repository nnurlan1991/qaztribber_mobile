# Graph Report - .  (2026-07-17)

## Corpus Check
- 99 files · ~135,927 words
- Verdict: corpus is large enough that graph structure adds value.

## Summary
- 404 nodes · 604 edges · 60 communities (24 shown, 36 thin omitted)
- Extraction: 81% EXTRACTED · 19% INFERRED · 0% AMBIGUOUS · INFERRED: 114 edges (avg confidence: 0.81)
- Token cost: 0 input · 0 output

## Community Hubs (Navigation)
- [[_COMMUNITY_Compose UI Screens|Compose UI Screens]]
- [[_COMMUNITY_Auth & Model Download|Auth & Model Download]]
- [[_COMMUNITY_MainActivity Navigation|MainActivity Navigation]]
- [[_COMMUNITY_Microphone Recording|Microphone Recording]]
- [[_COMMUNITY_File Storage Layer|File Storage Layer]]
- [[_COMMUNITY_Architecture & Pipeline|Architecture & Pipeline]]
- [[_COMMUNITY_Session Repository|Session Repository]]
- [[_COMMUNITY_Mel Spectrogram & Worker|Mel Spectrogram & Worker]]
- [[_COMMUNITY_Foreground Service|Foreground Service]]
- [[_COMMUNITY_Session DAO|Session DAO]]
- [[_COMMUNITY_Audio Processing|Audio Processing]]
- [[_COMMUNITY_ONNX Engine & CTC|ONNX Engine & CTC]]
- [[_COMMUNITY_Session Detail UI|Session Detail UI]]
- [[_COMMUNITY_Model Storage|Model Storage]]
- [[_COMMUNITY_Dictaphone Scanner|Dictaphone Scanner]]
- [[_COMMUNITY_Recording Service|Recording Service]]
- [[_COMMUNITY_ONNX Conversion|ONNX Conversion]]
- [[_COMMUNITY_Audio Compression|Audio Compression]]
- [[_COMMUNITY_Dictaphone Screen|Dictaphone Screen]]
- [[_COMMUNITY_INT8 Quantization|INT8 Quantization]]
- [[_COMMUNITY_Logo Assets|Logo Assets]]
- [[_COMMUNITY_Localization System|Localization System]]
- [[_COMMUNITY_Status Panel UI|Status Panel UI]]
- [[_COMMUNITY_Segmentation Config|Segmentation Config]]
- [[_COMMUNITY_Transcription Resumer|Transcription Resumer]]
- [[_COMMUNITY_WAV Writer|WAV Writer]]
- [[_COMMUNITY_App Database|App Database]]
- [[_COMMUNITY_App Screenshots Nav|App Screenshots Nav]]
- [[_COMMUNITY_Premium Dark Screens|Premium Dark Screens]]
- [[_COMMUNITY_Session Detail Variants|Session Detail Variants]]
- [[_COMMUNITY_History Screen Variants|History Screen Variants]]
- [[_COMMUNITY_Home Screen Variants|Home Screen Variants]]
- [[_COMMUNITY_Welcome & Logo|Welcome & Logo]]
- [[_COMMUNITY_App History Screenshots|App History Screenshots]]
- [[_COMMUNITY_Stitch History Designs|Stitch History Designs]]
- [[_COMMUNITY_Transcription Status|Transcription Status]]
- [[_COMMUNITY_VS Code Config|VS Code Config]]
- [[_COMMUNITY_README Doc|README Doc]]
- [[_COMMUNITY_Implementation Plan|Implementation Plan]]
- [[_COMMUNITY_Stitch More Design|Stitch More Design]]
- [[_COMMUNITY_Stitch Detail Design|Stitch Detail Design]]
- [[_COMMUNITY_Stitch Account Design|Stitch Account Design]]
- [[_COMMUNITY_Stitch Welcome Design|Stitch Welcome Design]]
- [[_COMMUNITY_Stitch Recordings Design|Stitch Recordings Design]]
- [[_COMMUNITY_Stitch About Design|Stitch About Design]]
- [[_COMMUNITY_Stitch Session Detail Design|Stitch Session Detail Design]]
- [[_COMMUNITY_Stitch Auth Screenshot|Stitch Auth Screenshot]]
- [[_COMMUNITY_Stitch More Screenshot|Stitch More Screenshot]]
- [[_COMMUNITY_Stitch Recordings Screenshot|Stitch Recordings Screenshot]]
- [[_COMMUNITY_Stitch Settings Screenshot|Stitch Settings Screenshot]]
- [[_COMMUNITY_App About Screenshot|App About Screenshot]]
- [[_COMMUNITY_App Dictaphone Screenshot|App Dictaphone Screenshot]]
- [[_COMMUNITY_App Account Screenshot|App Account Screenshot]]

## God Nodes (most connected - your core abstractions)
1. `Text` - 43 edges
2. `FileStorage` - 19 edges
3. `AppContent()` - 16 edges
4. `SessionRepository` - 14 edges
5. `HomeScreen()` - 13 edges
6. `AuthManager` - 13 edges
7. `SessionDao` - 12 edges
8. `QazTopBar()` - 11 edges
9. `SettingsScreen()` - 9 edges
10. `TranscriptionForegroundService` - 9 edges

## Surprising Connections (you probably didn't know these)
- `промпт — Original Spec` --references--> `EndToEndGigaAM`  [EXTRACTED]
  промпт.md → convert_gigaam.py
- `Stitch Home Premium Design` --conceptually_related_to--> `MainActivity Compose UI`  [INFERRED]
  design-reference/stitch/home_premium/screen.html → CLAUDE.md
- `Stitch Settings Light Design` --conceptually_related_to--> `MainActivity Compose UI`  [INFERRED]
  design-reference/stitch/settings_light/screen.html → CLAUDE.md
- `Python Requirements` --references--> `INT8 Quantization Strategy`  [INFERRED]
  requirements.txt → CLAUDE.md
- `Stitch Auth Light Design` --conceptually_related_to--> `Auth README`  [INFERRED]
  design-reference/stitch/auth_light/screen.html → android_app/README_AUTH.md

## Hyperedges (group relationships)
- **Model Conversion Pipeline** — convert_gigaam_endtoendgigaam, convert_gigaam_validate_android_model, concept_onnx_int8_quantization, concept_android_safe_quantization [INFERRED 0.85]
- **Speech Recognition Pipeline** — claude_md_mic_recorder, claude_md_audio_processor, claude_md_mel_spectrogram, claude_md_gigaam_engine, claude_md_ctc_decoder [EXTRACTED 1.00]
- **Stitch Design System** — design_gold_palette, design_obsidian_palette, design_manrope_font, design_material3 [INFERRED 0.85]

## Communities (60 total, 36 thin omitted)

### Community 0 - "Compose UI Screens"
Cohesion: 0.09
Nodes (39): HeaderRow(), HomeScreen(), SettingsChoice(), SettingsLinkCard(), SettingsScreen(), SourceCard(), Text, TextResultBar() (+31 more)

### Community 1 - "Auth & Model Download"
Cohesion: 0.10
Nodes (14): type, url, mcp, Figma, $schema, AuthException, AuthManager, User (+6 more)

### Community 2 - "MainActivity Navigation"
Cohesion: 0.10
Nodes (26): About, Account, AppContent(), AudioSection(), Detail, Dictaphone, formatBytes(), formatDuration() (+18 more)

### Community 3 - "Microphone Recording"
Cohesion: 0.13
Nodes (9): transcribeAudioFile(), MicrophoneRecorder, RecordingController, formatMb(), ModelManagementCard(), DownloadState, DownloadStatusPanel(), formatBytes() (+1 more)

### Community 5 - "Architecture & Pipeline"
Cohesion: 0.14
Nodes (19): CLAUDE.md Project Guide, AudioProcessor Resampling, CTC Greedy Decoder, GigaAMEngine ONNX Bridge, INT8 Quantization Strategy, MainActivity Compose UI, MelSpectrogram Feature Extraction, MicrophoneRecorder AudioRecord (+11 more)

### Community 7 - "Mel Spectrogram & Worker"
Cohesion: 0.20
Nodes (3): FlatSpectrogram, MelSpectrogram, TranscriptionWorker

### Community 10 - "Audio Processing"
Cohesion: 0.29
Nodes (4): AudioInfo, AudioProcessingException, AudioProcessor, FloatCollector

### Community 11 - "ONNX Engine & CTC"
Cohesion: 0.23
Nodes (5): CTCDecoder, Failure, GigaAMEngine, ModelLoadResult, Success

### Community 12 - "Session Detail UI"
Cohesion: 0.33
Nodes (9): showGoldToast(), ActionChip(), AudioPlayerCard(), formatDurationMs(), formatTime(), MetaCard(), MetaRow(), openSessionFolder() (+1 more)

### Community 16 - "ONNX Conversion"
Cohesion: 0.32
Nodes (5): EndToEndGigaAM, export_e2e_onnx(), main(), Fail conversion early if it produced an operator absent from ORT Android., validate_android_model()

### Community 18 - "Dictaphone Screen"
Cohesion: 0.43
Nodes (6): DictaphoneScreen(), formatDate(), formatDurationMs(), formatSize(), RecordingCard(), refreshAsync()

### Community 19 - "INT8 Quantization"
Cohesion: 0.40
Nodes (6): Android-Safe Quantization (no ConvInteger), INT8 Dynamic Quantization, EndToEndGigaAM, convert_gigaam main, validate_android_model, промпт — Original Spec

### Community 20 - "Logo Assets"
Cohesion: 0.33
Nodes (6): QazTriber Logo Dark SVG, QazTriber Logo For Dark Theme SVG, QazTriber Logo Light SVG, QazTriber Logo Light v2 SVG, App Auth Screenshot, App Onboarding Screenshot

### Community 21 - "Localization System"
Cohesion: 0.47
Nodes (3): AppLanguage, AppStrings, t()

### Community 22 - "Status Panel UI"
Cohesion: 0.53
Nodes (4): PulsingDot(), statusColor(), StatusIcon(), StatusPanel()

### Community 23 - "Segmentation Config"
Cohesion: 0.40
Nodes (4): Batch, OnAir, RecordingResult, SegmentationConfig

### Community 27 - "App Screenshots Nav"
Cohesion: 0.67
Nodes (3): App Home Screenshot, App Settings Screenshot, App Settings Bottom Nav Screenshot

## Knowledge Gaps
- **63 isolated node(s):** `$schema`, `type`, `SegmentationConfig`, `RecordingResult`, `OnAir` (+58 more)
  These have ≤1 connection - possible missing edges or undocumented components.
- **36 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `AppContent()` connect `MainActivity Navigation` to `Compose UI Screens`, `Microphone Recording`, `Audio Processing`, `ONNX Engine & CTC`, `Session Detail UI`, `Dictaphone Screen`?**
  _High betweenness centrality (0.132) - this node is a cross-community bridge._
- **Why does `Text` connect `Compose UI Screens` to `MainActivity Navigation`, `Microphone Recording`, `Session Detail UI`, `Dictaphone Screen`, `Status Panel UI`?**
  _High betweenness centrality (0.087) - this node is a cross-community bridge._
- **Why does `ModelDownloader` connect `MainActivity Navigation` to `Auth & Model Download`?**
  _High betweenness centrality (0.072) - this node is a cross-community bridge._
- **Are the 30 inferred relationships involving `Text` (e.g. with `AccountScreen()` and `ModelManagementCard()`) actually correct?**
  _`Text` has 30 INFERRED edges - model-reasoned connections that need verification._
- **Are the 9 inferred relationships involving `AppContent()` (e.g. with `.add()` and `.loadModel()`) actually correct?**
  _`AppContent()` has 9 INFERRED edges - model-reasoned connections that need verification._
- **Are the 7 inferred relationships involving `HomeScreen()` (e.g. with `QazTopBar()` and `QazGlassCard()`) actually correct?**
  _`HomeScreen()` has 7 INFERRED edges - model-reasoned connections that need verification._
- **What connects `Fail conversion early if it produced an operator absent from ORT Android.`, `$schema`, `type` to the rest of the system?**
  _67 weakly-connected nodes found - possible documentation gaps or missing edges._