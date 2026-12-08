# ZELTON

A native, local-first Android utility platform inspired by the workflow of Jellykit, independently engineered in Kotlin, Jetpack Compose, and Material 3.

## Overview

Zelton provides **104 genuine, on-device utilities** across **9 categories** (Image, PDF, Developer, Text, Data, Audio, Video, Utilities, Files). Every tool executes locally on Android 8.0+ (API 26+) using native APIs, PdfBox-Android, Media3, ZXing, and pure Kotlin engines—without accounts, subscriptions, or hidden file uploads.

## Key Features

- **Dark-First Design System**: Deep charcoal (`#0B0D12`) and graphite surfaces (`#131720`) paired with electric violet (`#7C5CFF`) and electric blue (`#38BDF8`) accents, plus Light and System theme support.
- **Universal File Import**: Pick any Image, PDF, CSV, JSON, Audio, Video, or ZIP file from Home; Zelton inspects MIME/extension metadata and routes directly to matching tools.
- **Lazy Engine Loading**: Startup indexes lightweight `ToolDefinition` descriptors only; heavy processing engines instantiate on demand when opened or run.
- **Explore & Discovery**: Live search, category chips, `Popular`, `A–Z`, `Recently added`, `Recently used`, and `Favorites` filtering.
- **Workspace Persistence**: Local Room database for favorites, recent tools, recent files, and processing history; DataStore for theme and privacy preferences.
- **Native I/O**: Storage Access Framework (`ACTION_OPEN_DOCUMENT` / `ACTION_CREATE_DOCUMENT`), `FileProvider` Sharesheet integration, and automatic temporary cache cleanup.

## Tool Categories (104 Implemented)

| Category | Module | Count | Examples |
|---|---|---:|---|
| Image | `:tools:image` | 21 | Compressor, Converter, Resizer, Cropper, Rotate/Flip, Filters, Grayscale, Sepia, Watermark, EXIF Viewer/Strip, Color/Palette Extractor, Pixelate, Blur, Sharpen, Meme, Stitcher, Contact Sheet, Image-to-PDF, Solid/Chroma Background Removal |
| PDF | `:tools:pdf` | 12 | Merge, Split, Rotate, Compress, PDF-to-Images, Images-to-PDF, Extract Text, Metadata Viewer/Strip, Reorder Pages, Delete Pages, Watermark, Page Counter |
| Developer | `:tools:developer` | 24 | JSON Formatter/Validator/Minifier, XML/YAML/SQL/HTML/CSS/JS Formatters, Base64, URL, JWT Decoder, UUID v4/v7, Regex Tester, Hash (MD5/SHA-1/256/512), Timestamp, Color Converter, Markdown Editor, Diff, HTTP Request Builder, QR Generator, Password Generator |
| Text | `:tools:text` | 13 | Word/Char Counter, Case Converter, Text Cleaner, Duplicate Line Remover, Sorter, Reverser, Reading Time, Lorem Ipsum, Markdown Converter, HTML-to-Text, Extractor, Find & Replace, Text Diff |
| Data | `:tools:data` | 9 | CSV to JSON, JSON to CSV, CSV Viewer, CSV Cleaner, CSV Merger, CSV Splitter, JSON Tree Explorer, Data Validation, SQL INSERT Generator |
| Audio | `:tools:audio` | 6 | Trimmer, Converter (WAV/M4A), Metadata Viewer, Speed Adjustment, Volume Adjustment, Waveform Viewer |
| Video | `:tools:video` | 7 | Compressor, Trimmer, Converter (H.264/H.265), Metadata Viewer, Thumbnail Extractor, GIF Creator, GIF Frame Extractor |
| Utilities | `:tools:utilities` | 10 | Unit Converter, Temperature Converter, Currency Converter, Percentage, Age, Date, Stopwatch & Timer, QR Scanner, Scientific Calculator, Random Number Generator |
| Files | `:tools:files` | 2 | ZIP Creator & Extractor, File Inspector & Checksum |

See [docs/TOOL_CATALOGUE.md](docs/TOOL_CATALOGUE.md) and [docs/PROGRESS.md](docs/PROGRESS.md) for the complete status breakdown across implemented, experimental, and planned capabilities.

## Architecture & Technology Stack

- **Language & UI**: Kotlin 2.0, Jetpack Compose, Material 3, Adaptive Navigation
- **Architecture**: Clean multi-module architecture (`app`, `core`, `designsystem`, `domain`, `data`, `navigation`, `feature/*`, `tools/*`)
- **DI & Async**: Dagger Hilt, Kotlin Coroutines & Flow (with WorkManager `HiltWorkerFactory` configured)
- **Persistence**: Room Database, Preferences DataStore
- **Media & Documents**: Android Storage Access Framework, Media3 Transformer, MediaCodec/PCM, PdfBox-Android, ZXing Core, CameraX, ExifInterface, Coil, OkHttp (optional live HTTP/FX)
- **Min SDK**: 26 (Android 8.0) · **Target SDK**: 35

See [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) and [docs/REFERENCE_ANALYSIS.md](docs/REFERENCE_ANALYSIS.md).

## Offline Capabilities & Privacy Policy

- **100% Offline**: 102 of 104 tools run strictly offline with zero network requests.
- **Explicitly Network-Optional (2 tools)**: `HTTP Request Builder` builds cURL commands offline and only performs HTTP calls when *Send live request* is toggled on; `Currency Converter` operates offline with reference/manual rates and only fetches live FX rates when explicitly toggled on.
- **Offline-Only Mode**: Enable *Offline-only mode* in **Settings** to block even optional network features.
- **No Telemetry / No Uploads**: Zelton collects zero analytics, requires no login, and keeps all files on-device.

## Build & Installation

### Requirements
- JDK 17
- Android SDK Platform 35 & Build Tools 35.0.0

### Build Locally

```bash
git clone https://github.com/void4alt/zelton-android.git
cd zelton-android
./gradlew :domain:test testDebugUnitTest :app:lintDebug :app:assembleDebug
```

Debug APK output path:

```text
app/build/outputs/apk/debug/app-debug.apk
```

### Download Prebuilt APK

Download the latest CI debug APK artifact from the **Actions** tab (`zelton-debug-apk`) or **Releases** page on GitHub.

## Contributing & License

Contributions are welcome—see [CONTRIBUTING.md](CONTRIBUTING.md).
Licensed under the [MIT License](LICENSE).
