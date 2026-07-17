# QazTriber Mobile

Офлайн-приложение для распознавания речи на базе моделей **GigaAM-Multilingual (200M и 600M)** под Android.

Приложение разработано ТОО «Aidi-labs» и предназначено для высокоточного распознавания речи и транскрибации аудиозаписей на русском, казахском и других языках. Все вычисления выполняются локально на устройстве — без передачи аудиоданных на внешние серверы.

## Возможности

- **Офлайн-распознавание речи** — модели работают локально через ONNX Runtime
- **Две модели на выбор** — GigaAM 220M (быстрая) и 600M (максимальная точность)
- **Запись с микрофона** — прямая транскрибация в реальном времени
- **Распознавание из файлов** — поддержка WAV и других аудиоформатов
- **История сессий** — журнал всех транскрибаций с метаданными
- **Сегментация аудио** — автоматическая нарезка длинных записей на фрагменты
- **Фоновая обработка** — транскрибация продолжается при сворачивании приложения
- **Скачивание моделей с сервера** — модели загружаются с VPS при первом запуске
- **Аутентификация** — Firebase Auth (Email/Password + Google)
- **Личный кабинет** — управление моделями и аккаунтом

## Скачивание моделей

Файлы квантованных ONNX-моделей **не включены** в APK. Модели скачиваются с сервера при первом запуске:

- **small_model.onnx** (~305 МБ) — модель 220M
- **large_model.onnx** (~797 МБ) — модель 600M

Сервер моделей: `https://qaztribber.aidi-lab.kz/models/`

### Запуск проекта

1. **Клонируйте репозиторий**:
   ```bash
   git clone https://github.com/nnurlan1991/qaztribber_mobile.git
   ```

2. **Откройте проект**:
   Откройте папку `android_app` в **Android Studio**.

3. **Запустите сборку**:
   Нажмите кнопку **Run** в Android Studio для установки на физическое устройство.
   При первом запуске приложение предложит скачать модели.

## Технический стек

- **Язык:** Kotlin 1.9.22
- **UI:** Jetpack Compose + Material 3
- **Инференс:** ONNX Runtime Android 1.16.0
- **Аудио:** Android AudioRecord (PCM 16-bit, 16 кГц, моно)
- **Аутентификация:** Firebase Auth (Email/Password + Google Sign-In)
- **База данных:** Room (журнал сессий)
- **Фоновые задачи:** WorkManager (транскрибация), Foreground Service (уведомления)
- **Скачивание моделей:** HTTP с поддержкой докачки (Range requests)
- **Конвертация моделей:** Python 3, PyTorch, ONNX, onnxruntime quantization

## Лицензирование и благодарности

### Разработчик

Приложение разработано **ТОО «Aidi-labs»**.

### Использованная модель

Приложение использует **open-source модель GigaAM Multilingual от Sber** (Сбер) для высокоточного распознавания речи и транскрибации. Модель поддерживает русский, казахский и другие языки.

Модель GigaAM Multilingual распространяется по **лицензии MIT**.

```
MIT License

Copyright (c) Sber AI

Permission is hereby granted, free of charge, to any person obtaining a copy
of this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights
to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
copies of the Software, and to permit persons to whom the Software is
furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in all
copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
SOFTWARE.
```

### Благодарности

- **Sber AI** — за открытую модель GigaAM Multilingual
- **Microsoft** — за ONNX Runtime
- **Google** — за Jetpack Compose и Android SDK
