# ZELTON — Pixel Honey Studio

A native, local-first Android utility studio independently engineered in Kotlin, Jetpack Compose, and Material 3 — uniting **104 real on-device tools** across **9 categories** with a bespoke espresso-and-honey pixel craft interface.

[![Android CI & Release](https://github.com/void4alt/zelton-android/actions/workflows/android-build.yml/badge.svg)](https://github.com/void4alt/zelton-android/actions/workflows/android-build.yml)
![Min SDK 26](https://img.shields.io/badge/Android-8.0%2B%20(API%2026)-FFC83D?style=flat-square&labelColor=24170F)
![Target SDK 35](https://img.shields.io/badge/Target%20SDK-35-F5A623?style=flat-square&labelColor=24170F)
![License MIT](https://img.shields.io/badge/License-MIT-7EC876?style=flat-square&labelColor=24170F)

> **Install on Android:** Download the ready-to-install `app-debug.apk` directly from the [GitHub Releases page](https://github.com/void4alt/zelton-android/releases/latest) (no account, subscription, or analytics).

---

## Screenshots

<table>
  <tr>
    <td align="center"><b>Home (Dark Espresso)</b><br><img src="screenshots/home_dark.png" width="220" alt="Home Dark"/></td>
    <td align="center"><b>Home (Cream Light)</b><br><img src="screenshots/home_light.png" width="220" alt="Home Light"/></td>
    <td align="center"><b>Explore Catalogue</b><br><img src="screenshots/explore_dark.png" width="220" alt="Explore Dark"/></td>
  </tr>
  <tr>
    <td align="center"><b>JSON Formatter Studio</b><br><img src="screenshots/json_formatter_light.png" width="220" alt="JSON Formatter"/></td>
    <td align="center"><b>Library &amp; History</b><br><img src="screenshots/library_dark.png" width="220" alt="Library"/></td>
    <td align="center"><b>Settings &amp; Privacy</b><br><img src="screenshots/settings_dark.png" width="220" alt="Settings"/></td>
  </tr>
</table>

---

## Why Zelton?

Every utility runs **natively on your phone** with dedicated previews, file inspection, and Android Storage Access Framework integration—never a WebView wrapper and never fake progress bars.

### Highlighted Studio Features

- **In-App Output Viewer (Inspect Before Downloading):** Tap **View** (or tap an image/PDF preview) on any generated file to inspect it full-screen before saving:
  - **Images:** Zoomable (1× / 2×) canvas with exact pixel dimensions and file size.
  - **PDF Documents:** Multi-page `PdfRenderer` viewer with previous/next page controls.
  - **ZIP Archives:** Browse compressed entries, see compression ratios, and preview text/JSON/code/image entries *directly from inside the ZIP* without extracting first.
  - **CSV & Data:** Interactive Table view vs. Raw source toggle.
  - **Code & Text:** Line-numbered monospace viewer with one-tap copy.
  - **Audio, Video & Binary:** Playable native audio/video inspection, plus SHA-256 digest and 512-byte hex dump for arbitrary binary outputs.
- **Extract to New Folder & Batch Folder Export:** In **ZIP Extractor** and every multi-file tool (`Split PDF`, `PDF to Images`, `GIF Frame Extractor`, etc.), tap **Extract to New Folder** / **Save All to New Folder**, name your folder, pick a parent directory in Android's system picker, and Zelton creates the new folder (preserving nested ZIP subdirectories) in one pass.
- **Specialized Tool Studios:** Purpose-built layouts for Image Compression (before/after original toggle & byte delta), PDF Merging (draggable/reorderable queue + live page counts), JSON Studio (syntax highlighting & cursor-jump error diagnostics), Live Converters, Scientific Calculator, Stopwatch/Timer, and CameraX QR Scanner.
- **Pixel Honey Studio Design System:** Espresso Dark (`#1C110B`) and Warm Cream Light (`#FFF9EC`) themes accented with Honey Yellow (`#FFC83D`) and Golden Amber (`#F5A623`), `Silkscreen` & `Press Start 2P` pixel typography paired with readable sans/monospace text, plus animated `BeeMascot` states and `PixelGarden` detailing.
- **Universal File Import:** Pick any Image, PDF, Audio, Video, CSV, JSON, or ZIP from Home; Zelton reads MIME/extension metadata and recommends matching tools right away.
- **Lazy Module Loading & Persistence:** Only compact `ToolDefinition` metadata loads at startup; processors instantiate lazily via Hilt `Provider<ZeltonTool>`. Favorites, recent tools, recent files, and history live in a local Room DB + Preferences DataStore.

---

## Complete Tool Catalogue (104 Implemented)

| Category | Module | Count | Implemented Capabilities |
|---|---|---:|---|
| **Image** | `:tools:image` | 21 | Compressor (JPEG/WebP + before/after delta), Converter (JPEG/PNG/WebP), Resizer, Cropper (1:1/4:3/16:9/inset), Rotator, Flipper, Color Matrix Filters, Grayscale, Sepia, Watermark, EXIF Metadata Viewer & Stripper, Color Extractor, 5-Color Palette PNG, Pixelator, Blur, Sharpen, Meme Generator, Screenshot Stitcher, Contact Sheet Grid, Image-to-PDF, Solid/Chroma Background Removal |
| **PDF** | `:tools:pdf` | 12 | Merge PDF (reorderable queue), Split PDF (ranges or per-page), Rotate PDF, Compress PDF (DPI & JPEG quality), PDF to Images, Images to PDF, Extract Text, Metadata Viewer & Stripper, Reorder Pages, Delete Pages, Text Watermark, Page Counter |
| **Developer** | `:tools:developer` | 24 | JSON Formatter / Validator / Minifier, XML / YAML / SQL / HTML / CSS / JS Formatters, Base64 Encode/Decode, URL Encode/Decode, JWT Decoder, UUID v4 & v7 Generator, Regex Tester, Hash Generator (MD5, SHA-1, SHA-256, SHA-512), Unix Timestamp Converter, Color Converter (HEX/RGB/HSL/WCAG contrast), Markdown Editor, Unified Diff Checker, HTTP Request Builder (cURL + optional live request), QR Generator (ZXing PNG), Cryptographic Password Generator |
| **Text** | `:tools:text` | 13 | Word & Character Counter, Case Converter, Text Cleaner, Duplicate Line Remover, Line Sorter, Text Reverser, Reading Time Calculator, Lorem Ipsum Generator, Markdown Converter, HTML-to-Text, Regex/Pattern Extractor, Find & Replace, Text Diff |
| **Data** | `:tools:data` | 9 | CSV to JSON (quoted fields & header detection), JSON to CSV, CSV Table Viewer, CSV Cleaner, CSV Merger, CSV Splitter, JSON Tree Explorer, Data Validator, SQL `INSERT` Generator |
| **Audio** | `:tools:audio` | 6 | Trimmer, Converter (WAV / M4A), Metadata Viewer, Speed Adjustment, Volume Adjustment, Waveform Viewer (PNG) |
| **Video** | `:tools:video` | 7 | Compressor, Trimmer, Converter (H.264 / H.265), Metadata Viewer, Thumbnail Extractor, GIF Creator, GIF Frame Extractor |
| **Utilities** | `:tools:utilities` | 10 | Unit Converter, Temperature Converter, Currency Converter, Percentage Calculator, Age Calculator, Date Calculator, Stopwatch & Countdown Timer, QR Scanner (CameraX + gallery image fallback), Scientific Calculator, Random Number Generator |
| **Files** | `:tools:files` | 2 | ZIP Archive Creator & Extractor (with Zip-Slip/bomb guards, in-app entry viewer & new-folder extraction), File Inspector & SHA Checksum |

See [docs/TOOL_CATALOGUE.md](docs/TOOL_CATALOGUE.md) and [docs/PROGRESS.md](docs/PROGRESS.md) for the full tool-by-tool breakdown and verification status.

---

## Architecture & Technology Stack

```text
zelton-android/
├── app/              # Entry point, MainActivity, Splash, Hilt app, Instrumentation tests
├── core/             # SafFileHelper (SAF single-doc & new-folder tree export), Dispatchers
├── domain/           # ToolDefinition, ZeltonTool, ToolRegistry, Repository contracts
├── data/             # Room DB (favorites, recents, history) & Preferences DataStore
├── designsystem/     # Pixel Honey theme, BeeMascot sprites, PixelGarden, shared UI kit
├── navigation/       # Bottom bar + adaptive NavHost across Home/Explore/Library/Settings/Tool
├── feature/          # home, explore, tool (OutputFileViewerDialog + specialized screens), library, settings
└── tools/            # 9 isolated feature engines (text, developer, data, image, pdf, audio, video, utilities, files)
```

- **UI:** Kotlin 2.0, Jetpack Compose, Material 3, Adaptive Window Layouts (`Android 8.0+ / API 26` min, `API 35` target)
- **DI & Concurrency:** Dagger Hilt (`@IntoMap Provider<ZeltonTool>`), Coroutines, StateFlow, WorkManager (`HiltWorkerFactory`)
- **Storage & I/O:** Room, DataStore, Android Storage Access Framework (`OpenDocument`, `CreateDocument`, `OpenDocumentTree` + `DocumentsContract`), `FileProvider` Sharesheet
- **Engines:** PdfBox-Android, Media3 Transformer, `MediaCodec`/`MediaExtractor`/`MediaMuxer`, `PdfRenderer`, ZXing Core, CameraX, `ExifInterface`, Coil, OkHttp

See [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md), [docs/DESIGN_SYSTEM.md](docs/DESIGN_SYSTEM.md), and [docs/REFERENCE_ANALYSIS.md](docs/REFERENCE_ANALYSIS.md) for deeper technical notes.

---

## Offline Capabilities & Privacy Policy

- **102 / 104 Tools Strictly Offline:** All Image, PDF, Text, Data, Audio, Video, Files, and most Developer/Utility tools make zero network calls and process everything in app-private workspace storage.
- **Explicitly Optional Network (2 Tools):**
  - `HTTP Request Builder` (`dev_http_builder`) generates cURL commands completely offline and sends live HTTP requests *only* when you toggle **Send live request**.
  - `Currency Converter` (`util_currency`) converts offline using built-in/custom rates and only fetches live FX rates when explicitly enabled.
- **Offline-Only Switch:** Turn on **Offline-only mode** in **Settings** to disable even those optional network features.
- **Automatic Cleanup:** Manage temporary workspace files or toggle **Auto-clean temporary files** in **Settings → Storage management**. No analytics, no crash trackers, no login walls.

---

## Download, Build & Test

### Option A — Install Prebuilt APK
1. Open the [**Latest GitHub Release**](https://github.com/void4alt/zelton-android/releases/latest).
2. Download `app-debug.apk`.
3. Transfer or open it on your Android 8.0+ phone and confirm installation.

### Option B — Build from Source
Requirements: **JDK 17**, **Android SDK Platform 35**, and **Build Tools 35.0.0**.

```bash
git clone https://github.com/void4alt/zelton-android.git
cd zelton-android

# Run all JVM/Robolectric unit tests, Android Lint, and build the debug APK
./gradlew :domain:test testDebugUnitTest :app:lintDebug :app:assembleDebug
```

Generated APK location:

```text
app/build/outputs/apk/debug/app-debug.apk
```

---

## Contributing & License

Contributions, bug reports, and new on-device tools are welcome — read [CONTRIBUTING.md](CONTRIBUTING.md) first.
Released under the [MIT License](LICENSE).
