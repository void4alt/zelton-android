<div align="center">

<img src="screenshots/zelton_logo.png" width="140" alt="Zelton Pixel Honey Logo"/>

# ZELTON — Pixel Honey Studio

**200 Local-First Android Utilities · Hybrid Kotlin + Rust Native Engine**

[![Android CI & Release](https://github.com/void4alt/zelton-android/actions/workflows/android-build.yml/badge.svg)](https://github.com/void4alt/zelton-android/actions/workflows/android-build.yml)
![Native Engine: Rust JNI](https://img.shields.io/badge/Native_Engine-Rust_JNI-DE5833?style=flat-square&logo=rust&logoColor=white&labelColor=24170F)
![UI: Kotlin + Compose](https://img.shields.io/badge/UI-Kotlin_%2B_Compose-7F52FF?style=flat-square&logo=kotlin&logoColor=white&labelColor=24170F)
![200 Native Tools](https://img.shields.io/badge/Tools-200_On--Device-FFC83D?style=flat-square&labelColor=24170F)
![Android 8.0+ / API 35](https://img.shields.io/badge/Android-8.0%2B_%7C_Target_35-F5A623?style=flat-square&labelColor=24170F)
![License MIT](https://img.shields.io/badge/License-MIT-7EC876?style=flat-square&labelColor=24170F)

<br/>

**[Download Latest APK](https://github.com/void4alt/zelton-android/releases/latest)** &nbsp;·&nbsp; **[Tool Catalogue (200)](docs/TOOL_CATALOGUE.md)** &nbsp;·&nbsp; **[Architecture](docs/ARCHITECTURE.md)** &nbsp;·&nbsp; **[Rust Crate](rust/zelton_native/Cargo.toml)**

</div>

> **Install on Android:** Grab `app-debug.apk` from [GitHub Releases](https://github.com/void4alt/zelton-android/releases/latest) — **100% local-first**, zero accounts, zero subscriptions, and 198/200 tools work strictly offline.

---

## Powered by Rust (`zelton_native`)

Zelton pairs a **Jetpack Compose Pixel Honey UI** with a compiled **Rust JNI compute core** (`rust/zelton_native`) cross-compiled with Android NDK `27.2.12479018` to stripped shared libraries (`libzelton_native.so`) for **`arm64-v8a`**, **`armeabi-v7a`**, and **`x86_64`**.

```mermaid
flowchart LR
    UI["Jetpack Compose Pro Studios<br/>(Pixel Honey UI · Material 3)"] --> Kotlin["Kotlin Tool Engines<br/>(CameraX · Media3 · PdfRenderer · SAF)"]
    Kotlin --> Bridge["ZeltonNativeBridge<br/>(:core JNI Layer)"]
    Bridge -->|"Android Device (Native .so)"| Rust["Rust Engine (zelton_native)<br/>arm64-v8a · armeabi-v7a · x86_64"]
    Bridge -->|"JVM Host Unit Tests"| Fallback["Pure Kotlin Fallback"]
```

| Rust Module | JNI Entrypoints | Accelerated Zelton Capabilities |
|---|---|---|
| [`media.rs`](rust/zelton_native/src/media.rs) | `nativeQuantizeAndDitherFrame`<br/>`nativeApplyPixelFilter`<br/>`nativeExtractDominantColors` | Floyd-Steinberg GIF color quantization (`GifCodec`), Grayscale, Sepia, Pixelate, Box Blur, Sharpen, Chroma/BG Removal, Dominant Color & Palette Extraction |
| [`crypto.rs`](rust/zelton_native/src/crypto.rs) | `nativeComputeDigests` | High-speed SHA-256, SHA-512, SHA-1, and MD5 hashing (`dev_hash`, `files_sha256_verify`) |
| [`diff_data.rs`](rust/zelton_native/src/diff_data.rs) | `nativeLineDiff`<br/>`nativeColumnStats` | Myers/LCS unified line diff (`dev_diff`) and quoted CSV/TSV numeric column statistics (`data_column_stats`) |
| [`lib.rs`](rust/zelton_native/src/lib.rs) | `nativeVersion` | Exports `zelton_native 0.1.0 (rust)` status directly to **Settings → About Zelton** |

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

## Key Studio Experiences

- **Pro QR & Smart Payload Actions (`QrProStudioPanel` & `SmartPayloadParser`):** Live CameraX scanner with torch, 1×/2× zoom, rotation fallback, and gallery import. Detected **URLs display the full link + host and always ask for confirmation before opening in your browser**; auto-detects Wi-Fi, UPI, Email, Phone, SMS, Geo, vCard, and JSON with native one-tap actions.
- **Video to GIF & Image to GIF Studios (`GifStudioPanels`):** Filmstrip trim scrubbers, reorderable multi-image frame queues (2–50 frames), aspect fit modes, Boomerang looping, Rust-accelerated Floyd-Steinberg dithering, live animated `coil-gif` playback, and non-cropping **White / Dark Caption Box** headers.
- **Flagship 3-Mode GPS Geotag Studio (`GpsGeotagStudioPanel`):** Live Camera/Gallery GPS lock, interactive offline + optional OpenStreetMap/Nominatim map picker, and full photo EXIF GPS inspector/stripper.
- **Dedicated Category Studios Across All 200 Tools:** Interactive Cropper, Live Color Filters, Split-Compare Image Workbench, `PdfRenderer` Page Workbench, Audio Waveform / Video Trimmers, Developer Regex/Diff/JWT/Password/CSS/HTTP/JS/SQL/Python Playgrounds, Data Table & Chart Studios, 118-Element Periodic Table & Attendance Gauges, Loan EMI Charts, and ZIP Explorer.
- **In-App Output Viewer & Batch Export:** Inspect Images, Animated GIFs (with Play/Pause + Zoom), Multi-page PDFs, ZIP entries, CSV tables, Audio/Video, and binary SHA-256/Hex dumps *before* saving — or **Extract to New Folder** / **Download All as ZIP** via Android Storage Access Framework.

---

## Complete Tool Catalogue (200 Tools · 12 Categories)

| Category | Module | Count | Capabilities |
|---|---|---:|---|
| **Image** | `:tools:image` + `rust` | 32 | Compressor, Converter, Resizer, Cropper, Rotator, Flipper, Filters, Grayscale, Sepia, Watermark, EXIF Metadata, Color Extractor, Palette, Pixelate, Blur, Sharpen, Meme & White Caption Box, Screenshot Stitcher, Contact Sheet, Image-to-PDF, **Image to GIF**, BG Removal, Handwriting, Signature Pad, ID/Passport Photo, DPI/Aspect Calculators, Favicon/App Icons, Social Resizer, Certificate |
| **PDF** | `:tools:pdf` | 18 | Merge, Split, Rotate, Compress, PDF-to-Images, Images-to-PDF, Extract Text, Metadata Viewer/Stripper, Reorder/Delete Pages, Watermark, Page Counter, Page Numbers, AES-128 Protect, Unlock, Text Search, Page Size Converter, Page-by-Page Compare |
| **Documents** | `:tools:documents` | 6 | DOCX → PDF, PDF → DOCX, Resume/CV Builder, Cover Letter, Citation Generator (APA/MLA/Chicago/IEEE/Harvard), Bibliography (incl. BibTeX) |
| **Developer** | `:tools:developer` + `rust` | 39 | JSON/XML/YAML/SQL/HTML/CSS/JS Formatters, Base64/URL, JWT Decoder, UUID v4/v7, Regex Tester, Hash Generator, Unix Timestamp, Color/WCAG, Markdown Editor, Diff Checker, HTTP Builder, QR Generator (ECC/Colors/Payload Tabs), Password Generator, HTML/JS/Python/SQLite Playgrounds, CSS Visual Generators, SVG Optimizer/PNG, Cron, IP/IPv4 Subnet, Ports, Markdown Table |
| **Student** | `:tools:student` | 25 | GPA/CGPA/SGPA, % ↔ CGPA, Marks/HSC/MHT-CET/JEE Helpers, Grades, Attendance Gauges, Timetable, Planner, Pomodoro, Exam Countdown, Deadlines, Flashcards/Quiz, MCQ/Random Questions, Formula Sheet, Scientific Calc, Matrix, Equation & Quadratic Solvers, Physics Units, Chemistry Molarity, 118-Element Periodic Table |
| **Text** | `:tools:text` | 13 | Live Word/Char Counter, Case Converter, Cleaner, Deduplicator, Sorter, Reverser, Reading Time, Lorem Ipsum, Markdown/HTML-to-Text, Smart Extractor, Find & Replace, Line Diff |
| **Data** | `:tools:data` + `rust` | 19 | CSV ↔ JSON, CSV Table Viewer/Cleaner/Merger/Splitter, JSON Tree Explorer, Validator, SQL `INSERT`, XLSX ↔ JSON/CSV, TSV → CSV, Formula Helper, Duplicates, PII Anonymizer, Random Dataset, Column Stats, Chart PNG (Bar/Line/Pie) |
| **Audio** | `:tools:audio` | 10 | Waveform Trimmer, WAV/M4A Converter, Metadata, Speed (Sonic DSP), Volume, Waveform PNG, Live Mic Recorder, Voice Export, Fade In/Out, Silence Remover |
| **Video** | `:tools:video` + `rust` | 10 | Compressor, Filmstrip Trimmer, H.264/H.265 Converter, Metadata, Thumbnail Extractor, **Video to GIF** (Dither/Boomerang/Caption Box), GIF Frames, Subtitle Extractor, Frame Capture, Aspect Ratio |
| **GPS & Geo** | `:tools:gps` | 6 | Live & Custom 3-Mode GPS Geotag Studio, Coordinate Converter, Distance & Bearing, Location QR, Photo EXIF GPS Viewer |
| **Utilities** | `:tools:utilities` | 15 | Unit/Temp/Currency Converters, %, Age & Date Calculators, Stopwatch & Timer, **Pro QR Scanner** (CameraX + Gallery + Smart Actions), Scientific Calc, RNG, World Clock, DST Time Zone, Loan EMI, Simple & Compound Interest |
| **Files** | `:tools:files` + `rust` | 7 | ZIP Creator/Extractor (in-app viewer + new folder), File Inspector, SHA-256 Verifier, Duplicate Finder, Magic-Byte Spoof Detector, Batch QR Image Reader, Secure Token Generator |

Full inventory and verification ledger: [docs/TOOL_CATALOGUE.md](docs/TOOL_CATALOGUE.md) · [docs/PROGRESS.md](docs/PROGRESS.md)

---

## Architecture

```text
zelton-android/
├── rust/zelton_native/  # Rust crate (cdylib) -> libzelton_native.so (arm64-v8a, armeabi-v7a, x86_64)
├── scripts/             # build_rust_android.sh NDK cross-compile script
├── core/                # ZeltonNativeBridge (JNI + JVM fallback), SafFileHelper, SmartPayloadParser, GifCodec, CaptionBoxRenderer
├── domain/              # ToolDefinition, ZeltonTool, ToolRegistry contracts
├── data/                # Room DB v2 + Preferences DataStore
├── designsystem/        # Pixel Honey Studio theme, BeeMascot sprites, UI kit
├── feature/             # Home, Explore, Tool Studios, Library, Settings
└── tools/               # 12 isolated category engines (200 tools)
```

---

## Privacy & Offline Guarantee

- **198 / 200 Tools Strictly Offline:** Zero accounts, zero telemetry, zero remote file uploads.
- **Explicitly Optional Network:** `HTTP Request Builder` (`Send live request`), `Currency Converter` (live FX sync), and `Custom Location Geotagger` (optional OSM tiles) only access the network when toggled by you and are blocked whenever **Settings → Offline-only mode** is active.

---

## Download, Build & Test

### Install Prebuilt APK
1. Open the [**Latest GitHub Release**](https://github.com/void4alt/zelton-android/releases/latest).
2. Download `app-debug.apk` and install on Android 8.0+ (API 26+).

### Build from Source (Kotlin + Rust)
Requires **JDK 17**, **Android SDK 35**, **Android NDK `27.2.12479018`**, and **Rust** (`aarch64-linux-android`, `armv7-linux-androideabi`, `x86_64-linux-android`).

```bash
git clone https://github.com/void4alt/zelton-android.git
cd zelton-android

# 1. Run Rust unit tests & cross-compile .so binaries
(cd rust/zelton_native && cargo test)
./scripts/build_rust_android.sh

# 2. Run Android JVM/Robolectric tests, Lint & build Debug APK
./gradlew :domain:test testDebugUnitTest :app:lintDebug :app:assembleDebug
```

Released under the [MIT License](LICENSE).
