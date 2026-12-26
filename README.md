# ZELTON — Pixel Honey Studio

A native, local-first Android utility studio independently engineered in Kotlin, Jetpack Compose, and Material 3 — uniting **200 real on-device tools** across **12 categories** with a bespoke espresso-and-honey pixel craft interface.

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

Every utility runs **natively on your phone** with dedicated studios, file inspection, and Android Storage Access Framework integration—never a remote wrapper and never fake progress bars.

### Highlighted Studio Features

- **Student Hub (`hub/student`) & Academic Suite:** Dedicated hub pairing Room-persisted deadlines/exams/timetables (`student_items`) with 25 Student tools (GPA/CGPA/SGPA, Maharashtra HSC & MHT-CET/JEE helpers, attendance planners, Pomodoro timer, interactive Flashcard Quiz, MCQ & viva generators, STEM/Matrix/Equation/Quadratic solvers, Molarity, and 118-element Periodic Table) plus academic writing & citation tools.
- **Developer Center (`hub/developer`) & Sandboxed Playgrounds:** Dedicated hub featuring live sandboxed `HTML Preview Editor` (WebView), `JavaScript Playground` (WebView console capture), offline `Python Playground` (`PythonSubsetVm`), and in-memory `SQL Query Playground` (SQLite with preloaded tables), alongside CSS Flexbox/Grid/Gradient/Shadow generators, SVG optimizer/rasterizer, Cron/Subnet/IP tools, and 39 total Developer tools.
- **Flagship 3-Mode GPS Geotag Studio (`GpsGeotagStudioPanel`):**
  1. **Live GPS Mode:** Capture via Camera or pick from Gallery, lock live device GPS on demand, require explicit write confirmation, and verify coordinates via EXIF read-back.
  2. **Custom Map Mode:** Interactive offline world map (plus optional live OpenStreetMap + Leaflet tiles & Nominatim search when online), offline city/landmark index, altitude, and EXIF timestamp editing.
  3. **Existing Photo EXIF Editor:** Inspect camera/GPS metadata, load existing tags, convert PNG/WebP to JPEG for standard EXIF GPS persistence, or strip all GPS tags cleanly.
- **GIF & Interactive Media/Image/PDF/Dev Studios:**
  - **Video to GIF & Image to GIF (`GifStudioPanels`):** Filmstrip scrubber (for video) and reorderable multi-image queue (`2–50` frames with aspect fit modes), Floyd-Steinberg error-diffusion dithering, Infinite / Play Once / Boomerang looping via `:core` `GifCodec`, native animated playback via `coil-gif`, and **White / Dark Caption Box** (`CaptionBoxRenderer`) with live WYSIWYG frame+caption preview.
  - **Image Studios (`ImageStudioPanels`):** Dedicated visual studios for **Meme & White Caption Box** (`image_meme`), **Cropper** (`image_crop` aspect overlay + live pixel readout), **Filters** (`image_filters` live `ColorFilter`), and **Watermark** (`image_watermark` live placement/opacity).
  - **PDF Workbench (`PdfWorkbenchPanel`):** Visual `PdfRenderer` page thumbnail selector and reorder workbench for `Split PDF`, `Delete PDF Pages`, and `Reorder PDF Pages`.
  - **Media Trimmers & Dev Studios (`MediaScrubberPanels`, `DevProStudioPanels`):** Audio PCM waveform / video filmstrip scrubbers (`audio_trim`, `video_trim`), plus live regex match highlighting (`dev_regex`), colorized diff viewer (`dev_diff`), and RGB/HSL + WCAG AA/AAA color studio (`dev_color_convert`).
- **In-App Output Viewer (`OutputFileViewerDialog` — Inspect Before Downloading):** Tap **View** (or tap an image/PDF preview) on any generated file to inspect it full-screen before saving:
  - **Images & Animated GIFs:** Zoomable (1× / 2×) canvas with exact pixel dimensions, file size, native `coil-gif` animation, frame-count badge, and Play/Pause toggle.
  - **PDF Documents:** Multi-page `PdfRenderer` viewer with previous/next page controls.
  - **ZIP Archives:** Browse compressed entries, see compression ratios, and preview text/JSON/code/image entries *directly from inside the ZIP* without extracting first.
  - **CSV & Data:** Interactive Table view vs. Raw source toggle.
  - **Code & Text:** Line-numbered monospace viewer with one-tap copy.
  - **Audio, Video & Binary:** Playable native audio/video inspection, plus SHA-256 digest and 512-byte hex dump for arbitrary binary outputs.
- **Extract to New Folder, Save All to New Folder & Download All as ZIP:** In **ZIP Extractor** and every multi-file tool (`Split PDF`, `PDF to Images`, `GIF Frame Extractor`, batch image tools, etc.), tap **Extract to New Folder** / **Save All to New Folder** (creates a named SAF folder preserving nested ZIP subdirectories via `SafFileHelper.saveFilesToNewFolder`) or **Download All as ZIP** (`SafFileHelper.createZipArchiveFromGeneratedFiles`).
- **Part 10 Power-User Upgrades:** Global `Ctrl+K` / `Cmd+K` Quick Search command palette (`QuickSearchCommandDialog`), per-tool Info sheet (`usageGuide`, `supportedFormatsLabel`, `relatedToolIds`), and multi-file `supportsBatch` workflows.
- **Pixel Honey Studio Design System:** Espresso Dark (`#1C110B`) and Warm Cream Light (`#FFF9EC`) themes accented with Honey Yellow (`#FFC83D`) and Golden Amber (`#F5A623`), `Silkscreen` & `Press Start 2P` pixel typography paired with readable sans/monospace text, plus animated `BeeMascot` states and `PixelGarden` detailing.
- **Universal File Import & Lazy Loading:** Pick any Image, PDF, Audio, Video, DOCX, XLSX, CSV, JSON, SVG, or ZIP from Home; Zelton inspects MIME/extension metadata and recommends matching tools right away. Only compact `ToolDefinition` metadata loads at startup while processors instantiate lazily via Hilt `Provider<ZeltonTool>`.

---

## Complete Tool Catalogue (200 Implemented across 12 Categories)

| Category | Module | Count | Implemented Capabilities |
|---|---|---:|---|
| **Image** | `:tools:image` | 32 | Compressor, Converter, Resizer, Watermark (`image_watermark_studio`), Metadata (batch-ready), Cropper (`image_crop_studio`), Rotator, Flipper, Color Matrix Filters (`image_filters_studio`), Grayscale, Sepia, Color Extractor, 5-Color Palette PNG, Pixelator, Blur, Sharpen, Meme & White Caption Box (`image_meme_studio`), Screenshot Stitcher, Contact Sheet Grid, Image-to-PDF, **Image to GIF** (`image_to_gif_studio`), Background Removal, Handwriting Previewer, Signature Creator (`signature_pad`), ID Photo Maker, Passport Photo Resizer, DPI & Aspect Ratio Calculators, Favicon & App Icon Generators, Social Media Resizer, Certificate Generator |
| **PDF** | `:tools:pdf` | 18 | Merge, Split, Rotate, Compress, PDF to Images, Images to PDF, Extract Text, Metadata Viewer & Stripper, Reorder Pages, Delete Pages, Text Watermark, Page Counter, Page Number Adder, AES-128 Password Protection, Password Unlocker, Text Search, Page Size Converter (A4/Letter/Legal/A5), Page-by-Page PDF Comparison |
| **Documents** | `:tools:documents` | 6 | Word (DOCX) to PDF, PDF to Word (DOCX), Resume / CV Builder (PDF), Cover Letter Generator, Citation Generator (APA/MLA/Chicago/IEEE/Harvard), Bibliography Generator (incl. BibTeX) |
| **Developer** | `:tools:developer` | 39 | JSON Formatter/Validator/Minifier, XML/YAML/SQL/HTML/CSS/JS Formatters, Base64 & URL Codecs, JWT Decoder, UUID v4/v7, Regex Tester, Hash Generator, Unix Timestamp, Color/WCAG Contrast, Markdown Editor, Diff Checker, HTTP Request Builder, QR Generator, Secure Password Generator, HTML Preview Editor, CSS Gradient/Shadow/Flexbox/Grid Generators, SVG Optimizer & SVG-to-PNG, JS Playground, Python Playground, SQLite Query Playground, Cron Generator, IP Info, IPv4 Subnet Calculator, Network Port Reference, Markdown Table Generator |
| **Student** | `:tools:student` | 25 | GPA, CGPA, SGPA, Percentage ↔ CGPA, Marks Percentage (Practical/HSC/MHT-CET/JEE helpers), Exam Grade, Attendance & Required Attendance Calculators, Study Timetable & Study Planner, Pomodoro Timer, Exam Countdown, Assignment Tracker, Flashcard Creator & Room-backed Flashcard Quiz, MCQ & Random Question Generators, Formula Sheet Creator, Scientific & STEM Calculator, Matrix Calculator, Equation & Quadratic Solvers, Physics Units, Chemistry Molarity, 118-Element Periodic Table Explorer |
| **Text** | `:tools:text` | 13 | Word & Character Counter, Case Converter, Text Cleaner, Duplicate Line Remover, Line Sorter, Text Reverser, Reading Time Calculator, Lorem Ipsum Generator, Markdown Converter, HTML-to-Text, Regex/Pattern Extractor, Find & Replace, Text Diff |
| **Data** | `:tools:data` | 19 | CSV ↔ JSON, CSV Viewer/Cleaner/Merger/Splitter, JSON Tree Explorer, Data Validation, SQL `INSERT` Generator, Excel (XLSX) ↔ JSON & XLSX to CSV, TSV to CSV, Spreadsheet Formula Helper, Duplicate Data Finder, PII Data Anonymizer, Random Dataset Generator, Column Statistics, Data Visualization Chart PNG (Bar/Line/Pie) |
| **Audio** | `:tools:audio` | 10 | Trimmer, Converter (WAV / M4A), Metadata Viewer, Speed Adjustment (Sonic DSP), Volume Adjustment, Waveform Viewer (PNG), Live Microphone Audio Recorder (`audio_recorder`), Voice Recorder Export, Audio Fade In/Out, Audio Silence Remover |
| **Video** | `:tools:video` | 10 | Compressor, Trimmer (`media_trim_studio`), Converter (H.264 / H.265), Metadata Viewer, Thumbnail Extractor, **Video to GIF** (`video_to_gif_studio`: filmstrip, speed/FPS/dither/boomerang & caption box), GIF Frame Extractor, Subtitle Extractor (SRT/WebVTT), Video Frame Capture, Aspect Ratio Converter (16:9 / 9:16 / 1:1 / 4:5) |
| **GPS & Geo** | `:tools:gps` | 6 | GPS Geotag Photo Studio (Live), Custom Location Geotagger (3-mode `GpsGeotagStudioPanel`), GPS Coordinate Converter (DD/DMS/DDM/UTM), GPS Distance & Bearing Calculator, Location QR Generator, Photo EXIF & GPS Viewer |
| **Utilities** | `:tools:utilities` | 15 | Unit Converter, Temperature Converter, Currency Converter, Percentage/Age/Date Calculators, Stopwatch & Countdown Timer, QR Scanner (CameraX + image fallback), Scientific Calculator, Random Number Generator, World Clock, DST-Aware Time Zone Converter, Loan EMI, Simple Interest, Compound Interest |
| **Files** | `:tools:files` | 7 | ZIP Creator & Extractor (with Zip-Slip/bomb guards, in-app entry viewer & new-folder extraction), File Inspector & Checksum, SHA-256 File Verifier, File Duplicate Finder, Magic-Byte File Type Detector, Batch QR Code Reader from Image, Secure Random Token Generator |

See [docs/TOOL_CATALOGUE.md](docs/TOOL_CATALOGUE.md) and [docs/PROGRESS.md](docs/PROGRESS.md) for the full tool-by-tool breakdown and verification status.

---

## Architecture & Technology Stack

```text
zelton-android/
├── app/              # Entry point, MainActivity (Ctrl+K), Splash, Hilt app, Instrumentation tests
├── core/             # SafFileHelper (single-doc, new-folder tree & ZIP bundle export), GifCodec, CaptionBoxRenderer, SqlStatementHelper, WavWriter, Dispatchers
├── domain/           # ToolDefinition, ZeltonTool, ToolRegistry, Repository contracts
├── data/             # Room DB v2 (favorites, recents, history, student_items) & Preferences DataStore
├── designsystem/     # Pixel Honey theme, BeeMascot sprites, PixelGarden, shared UI kit
├── navigation/       # Bottom bar + adaptive NavHost across Home/Explore/Library/Settings/Hubs/Tool
├── feature/          # home (+ StudentHub/DevCenter/QuickSearch), explore, tool (OutputFileViewerDialog + Studios), library, settings
├── rust/             # zelton_native Rust JNI crate (quantization/dithering, pixel filters, digests, diff, stats)
└── tools/            # 12 isolated feature engines (image, pdf, documents, developer, student, text, data, audio, video, gps, utilities, files)
```

- **UI:** Kotlin 2.0, Jetpack Compose, Material 3, Adaptive Window Layouts (`Android 8.0+ / API 26` min, `API 35` target)
- **DI & Concurrency:** Dagger Hilt (`@IntoMap Provider<ZeltonTool>`), Coroutines, StateFlow, WorkManager (`HiltWorkerFactory`)
- **Storage & I/O:** Room (v2), DataStore, Android Storage Access Framework (`OpenDocument`, `CreateDocument`, `OpenDocumentTree` + `DocumentsContract`), `FileProvider` Sharesheet
- **Engines:** Hybrid Kotlin + Rust JNI (`rust/zelton_native` built with NDK `27.2.12479018`, exposed via `:core` `ZeltonNativeBridge` with pure-Kotlin JVM fallback for unit tests), PdfBox-Android, Media3 Transformer, `MediaCodec`/`MediaExtractor`/`MediaMuxer`, `AudioRecord`, `PdfRenderer`, ZXing Core, CameraX, `ExifInterface`, Android `SQLiteDatabase`, Sandboxed `WebView`, `PythonSubsetVm`, OOXML DOCX/XLSX codecs, `GifCodec` & `CaptionBoxRenderer`, Coil (`coil-gif`), OkHttp

See [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md), [docs/DESIGN_SYSTEM.md](docs/DESIGN_SYSTEM.md), and [docs/REFERENCE_ANALYSIS.md](docs/REFERENCE_ANALYSIS.md) for deeper technical notes.

---

## Offline Capabilities & Privacy Policy

- **198 / 200 Tools Strictly Offline:** All Image, PDF, Documents, Student, Text, Data, Audio, Video, Files, and nearly all Developer/GPS/Utility tools make zero network calls and process everything in app-private workspace storage.
- **Explicitly Optional Network (2 `requiresNetwork = true` Tools + Optional Map Tiles):**
  - `HTTP Request Builder` (`dev_http_builder`) generates cURL commands completely offline and sends live HTTP requests *only* when you toggle **Send live request**.
  - `Currency Converter` (`util_currency`) converts offline using built-in/custom rates and only fetches live FX rates when explicitly enabled.
  - `Custom Location Geotagger` (`gps_geotag_custom`) pins coordinates and searches built-in cities completely offline, and only loads OpenStreetMap Leaflet tiles or Nominatim search when explicitly enabled while **Offline-only mode** is off.
- **Offline-Only Switch:** Turn on **Offline-only mode** in **Settings** to disable all optional network features.
- **Automatic Cleanup:** Manage temporary workspace files or toggle **Auto-clean temporary files** in **Settings → Storage management**. No analytics, no crash trackers, no login walls.

---

## Download, Build & Test

### Option A — Install Prebuilt APK
1. Open the [**Latest GitHub Release**](https://github.com/void4alt/zelton-android/releases/latest).
2. Download `app-debug.apk`.
3. Transfer or open it on your Android 8.0+ phone and confirm installation.

### Option B — Build from Source
Requirements: **JDK 17**, **Android SDK Platform 35**, **Build Tools 35.0.0**, **Android NDK 27.2.12479018**, and **Rust** (`aarch64-linux-android`, `armv7-linux-androideabi`, `x86_64-linux-android` targets).

```bash
git clone https://github.com/void4alt/zelton-android.git
cd zelton-android

# Build native Rust .so libraries into core/src/main/jniLibs/
./scripts/build_rust_android.sh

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
