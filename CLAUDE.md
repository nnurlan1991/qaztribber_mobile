# CLAUDE.md

## Общая информация

**QazTriber Mobile** — Android-приложение (Kotlin, Jetpack Compose) для **офлайн-распознавания речи** на базе моделей **GigaAM-Multilingual** (200M и 600M). Модели сконвертированы в формат ONNX (INT8-квантование) и выполняются локально на устройстве через **onnxruntime-android**.

## Тестирование

Приложение тестируется **напрямую через USB-кабель** на физическом Android-устройстве (сборка и деплой через Android Studio, кнопка Run).

## Структура проекта

```
qaztribber_mobile/
├── android_app/                  # Android-приложение (Gradle + Kotlin)
│   ├── app/src/main/java/com/example/transcriber/
│   │   ├── MainActivity.kt       # Activity + Compose UI (TranscriberApp, кнопки, табы)
│   │   ├── GigaAMEngine.kt       # ONNX-инференс: loadModel, transcribe, close
│   │   ├── AudioProcessor.kt     # Декодирование и ресемплинг входного аудио (16 кГц)
│   │   ├── MicrophoneRecorder.kt # Захват аудио с микрофона (AudioRecord)
│   │   ├── MelSpectrogram.kt     # Извлечение mel-спектрограммы (80 фильтров)
│   │   └── CTCDecoder.kt         # Жадный CTC-декодер (argmax → removal of blanks/repeats)
│   ├── app/build.gradle.kts      # Зависимости: onnxruntime-android 1.16.0, Compose, Coroutines
│   └── ...
├── assets/                       # Файлы моделей и словарей (НЕ в репозитории — >100 MB)
│   ├── gigaam_200m_int8.onnx     # ~214 MB
│   ├── gigaam_600m_int8.onnx     # ~591 MB
│   ├── vocab.json                # Словарь токенов (в репозитории)
│   └── mel_filters.json          # Коэффициенты mel-фильтров (в репозитории)
├── convert_gigaam.py             # Скрипт конвертации PyTorch → ONNX INT8
└── requirements.txt              # Python-зависимости для конвертации (torch, onnx, ...)
```

## Архитектура пайплайна распознавания

```
Микрофон (16 кГц, моно)
    │
    ▼
MicrophoneRecorder  ──▶  AudioProcessor (ресемплинг)
    │
    ▼
MelSpectrogram  ──▶  80 mel-фильтров, окно 25ms, шаг 10ms
    │
    ▼
GigaAMEngine (ONNX Runtime)  ──▶  logits [time × vocab_size]
    │
    ▼
CTCDecoder  ──▶  текст (жадный CTC)
```

## Ключевые компоненты

### 1. `GigaAMEngine.kt` — центральный мост
- Связывает ONNX-инференс с жизненным циклом записи. Имеет наибольшую betweenness-центральность.
- `loadModel()` — загружает `.onnx`, инициализирует `CTCDecoder` и `OrtSession`.
- `transcribe(floatArray)` — прогоняет аудио через модель, возвращает текст.
- `close()` — освобождает сессию.

### 2. `MainActivity.kt` — UI и оркестрация
- Jetpack Compose: `TranscriberApp()`, `ModelTabButton()`, `RecordButton()`.
- `runInference()` — точка входа для инференса (с микрофона или из файла).
- `transcribeAudioFile()` — распознавание из аудиофайла (WAV).
- `onCreate()` инициализирует `GigaAMEngine`, `MelSpectrogram`, `MicrophoneRecorder`.

### 3. `AudioProcessor.kt` — подготовка аудио
- `decodeAndResample()` — декодирует WAV и приводит к 16 кГц моно.
- `resample()` — внутренний ресемплер на sinc-интерполяции.

### 4. `MicrophoneRecorder.kt` — захват с микрофона
- `startRecording()` / `stopRecording()` — управление `AudioRecord`.
- Пишет сырые PCM-данные в буфер, возвращает `FloatArray`.

### 5. `MelSpectrogram.kt` — признаки
- `loadFilters()` — загружает `mel_filters.json` (80 фильтров).
- `extractFeatures()` — окно Ханна 25ms, шаг 10ms, FFT → mel-банк → логарифм.
- `FlatSpectrogram` — дата-класс результата.

### 6. `CTCDecoder.kt` — декодирование
- `decode()` — жадный CTC: argmax по времени → удаление повторов и blank-токенов → строка.

## Модели

| Модель | Размер | ONNX |
|--------|--------|------|
| GigaAM-Multilingual 200M | ~214 MB | `gigaam_200m_int8.onnx` |
| GigaAM-Multilingual 600M | ~591 MB | `gigaam_600m_int8.onnx` |

Обе модели квантованы в INT8 (`convert_gigaam.py` → `EndToEndGigaAM` → ONNX export → `onnxruntime.quantization`).

## Сборка и запуск

1. Поместить `.onnx` файлы в `android_app/app/src/main/assets/`
2. Открыть `android_app/` в Android Studio
3. Подключить устройство по USB, нажать Run
4. minSdk = 26, targetSdk = 34, compileSdk = 34

## Технический стек

- **Язык:** Kotlin 1.9.22
- **UI:** Jetpack Compose + Material 3
- **Инференс:** ONNX Runtime Android 1.16.0
- **Аудио:** Android AudioRecord (PCM 16-bit, 16 кГц, моно)
- **Конвертация моделей:** Python 3, PyTorch, ONNX, onnxruntime quantization
