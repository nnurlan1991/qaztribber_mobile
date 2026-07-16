# Graph Report - .  (2026-07-16)

## Corpus Check
- 1 files · ~10,396 words
- Verdict: corpus is large enough that graph structure adds value.

## Summary
- 102 nodes · 181 edges · 14 communities (13 shown, 1 thin omitted)
- Extraction: 88% EXTRACTED · 12% INFERRED · 0% AMBIGUOUS · INFERRED: 21 edges (avg confidence: 0.86)
- Token cost: 0 input · 0 output

## Community Hubs (Navigation)
- [[_COMMUNITY_UI & Compose Components|UI & Compose Components]]
- [[_COMMUNITY_Inference & CTC Decoding|Inference & CTC Decoding]]
- [[_COMMUNITY_Model Conversion & Quantization|Model Conversion & Quantization]]
- [[_COMMUNITY_Audio Processing & Resampling|Audio Processing & Resampling]]
- [[_COMMUNITY_Foreground Recording Service|Foreground Recording Service]]
- [[_COMMUNITY_Microphone Recording & Control|Microphone Recording & Control]]
- [[_COMMUNITY_Mel Spectrogram Features|Mel Spectrogram Features]]
- [[_COMMUNITY_App Assets & Models|App Assets & Models]]
- [[_COMMUNITY_Gradle Build Config|Gradle Build Config]]
- [[_COMMUNITY_Gradle Settings|Gradle Settings]]
- [[_COMMUNITY_Community 10|Community 10]]
- [[_COMMUNITY_Community 11|Community 11]]

## God Nodes (most connected - your core abstractions)
1. `GigaAMEngine` - 20 edges
2. `TranscriberApp()` - 14 edges
3. `AudioProcessor` - 13 edges
4. `HomeScreen()` - 11 edges
5. `MicrophoneRecorder` - 9 edges
6. `RecordingService` - 9 edges
7. `MelSpectrogram` - 8 edges
8. `CTCDecoder` - 7 edges
9. `RecordingController` - 6 edges
10. `EndToEndGigaAM` - 6 edges

## Surprising Connections (you probably didn't know these)
- `EndToEndGigaAM` --semantically_similar_to--> `GigaAMEngine`  [INFERRED] [semantically similar]
  convert_gigaam.py → android_app/app/src/main/java/com/example/transcriber/GigaAMEngine.kt
- `MicrophoneRecorder` --participate_in--> `ASR Pipeline: Mic→Mel→ONNX→CTC`  [INFERRED]
  android_app/app/src/main/java/com/example/transcriber/MicrophoneRecorder.kt → CLAUDE.md
- `MelSpectrogram` --participate_in--> `ASR Pipeline: Mic→Mel→ONNX→CTC`  [INFERRED]
  android_app/app/src/main/java/com/example/transcriber/MelSpectrogram.kt → CLAUDE.md
- `GigaAMEngine` --references--> `gigaam_200m_int8.onnx`  [EXTRACTED]
  android_app/app/src/main/java/com/example/transcriber/GigaAMEngine.kt → README.md
- `GigaAMEngine` --references--> `vocab.json`  [EXTRACTED]
  android_app/app/src/main/java/com/example/transcriber/GigaAMEngine.kt → README.md

## Communities (14 total, 1 thin omitted)

### Community 0 - "UI & Compose Components"
Cohesion: 0.18
Nodes (13): CTC Greedy Decoding, ASR Pipeline: Mic→Mel→ONNX→CTC, CLAUDE.md — Project Docs, промпт — Original Spec, CTCDecoder, GigaAMEngine, Failure, ModelLoadResult (+5 more)

### Community 1 - "Inference & CTC Decoding"
Cohesion: 0.16
Nodes (12): Android-Safe Quantization (no ConvInteger), INT8 Dynamic Quantization, EndToEndGigaAM, validate_android_model, export_e2e_onnx(), main(), Fail conversion early if it produced an operator absent from ORT Android., onnxruntime (+4 more)

### Community 2 - "Model Conversion & Quantization"
Cohesion: 0.33
Nodes (4): AudioProcessor, AudioInfo, AudioProcessingException, FloatCollector

### Community 3 - "Audio Processing & Resampling"
Cohesion: 0.3
Nodes (10): formatDuration(), HeaderRow(), HomeScreen(), LanguageChip(), LanguageSection(), OfflinePanel(), PendingFileCard(), PrimaryAction() (+2 more)

### Community 4 - "Foreground Recording Service"
Cohesion: 0.33
Nodes (3): 3-Hour Recording Limit, MicrophoneRecorder, RecordingController

### Community 6 - "Mel Spectrogram Features"
Cohesion: 0.4
Nodes (5): Android App Assets, gigaam_200m_int8.onnx, mel_filters.json, GigaAM-Multilingual Mobile ASR, vocab.json

### Community 7 - "App Assets & Models"
Cohesion: 0.5
Nodes (5): ModelTabButton(), QaztribberTheme(), runInference(), transcribeAudioFile(), TranscriberApp()

### Community 8 - "Gradle Build Config"
Cohesion: 0.5
Nodes (3): Mel Spectrogram Feature Extraction, MelSpectrogram, FlatSpectrogram

### Community 9 - "Gradle Settings"
Cohesion: 0.5
Nodes (4): SectionCard(), TextActionButton(), TextOverlay(), TextSection()

### Community 10 - "Community 10"
Cohesion: 0.67
Nodes (3): SettingsChoice(), SettingsLinkCard(), SettingsScreen()

### Community 11 - "Community 11"
Cohesion: 0.67
Nodes (3): AudioSection(), RecordButton(), Waveform()

## Knowledge Gaps
- **14 isolated node(s):** `GigaAM-Multilingual Mobile ASR`, `mel_filters.json`, `ONNX INT8 Quantization`, `SpeechToTextScreen.kt`, `GigaAM-Multilingual` (+9 more)
  These have ≤1 connection - possible missing edges or undocumented components.
- **1 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `GigaAMEngine` connect `UI & Compose Components` to `Inference & CTC Decoding`, `Audio Processing & Resampling`, `Microphone Recording & Control`, `Mel Spectrogram Features`, `App Assets & Models`, `Gradle Build Config`?**
  _High betweenness centrality (0.448) - this node is a cross-community bridge._
- **Why does `AudioProcessor` connect `Model Conversion & Quantization` to `UI & Compose Components`, `Audio Processing & Resampling`, `Foreground Recording Service`?**
  _High betweenness centrality (0.182) - this node is a cross-community bridge._
- **Why does `EndToEndGigaAM` connect `Inference & CTC Decoding` to `UI & Compose Components`?**
  _High betweenness centrality (0.161) - this node is a cross-community bridge._
- **Are the 4 inferred relationships involving `GigaAMEngine` (e.g. with `.onCreate()` and `MelSpectrogram`) actually correct?**
  _`GigaAMEngine` has 4 INFERRED edges - model-reasoned connections that need verification._
- **Are the 3 inferred relationships involving `TranscriberApp()` (e.g. with `.add()` and `.startRecording()`) actually correct?**
  _`TranscriberApp()` has 3 INFERRED edges - model-reasoned connections that need verification._
- **Are the 4 inferred relationships involving `MicrophoneRecorder` (e.g. with `.onCreate()` and `.start()`) actually correct?**
  _`MicrophoneRecorder` has 4 INFERRED edges - model-reasoned connections that need verification._
- **What connects `GigaAM-Multilingual Mobile ASR`, `mel_filters.json`, `ONNX INT8 Quantization` to the rest of the system?**
  _14 weakly-connected nodes found - possible documentation gaps or missing edges._