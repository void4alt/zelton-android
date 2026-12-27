<div align="center">

<img src="screenshots/zelton_logo.png" width="132" alt="Zelton"/>

# ZELTON

**200 On-Device Android Utilities · Offline-First · Kotlin + Rust**

[![Android CI & Release](https://github.com/void4alt/zelton-android/actions/workflows/android-build.yml/badge.svg)](https://github.com/void4alt/zelton-android/actions/workflows/android-build.yml)
![Engine: Kotlin + Rust](https://img.shields.io/badge/Engine-Kotlin_%2B_Rust-DE5833?style=flat-square&logo=rust&logoColor=white)
![Tools: 200](https://img.shields.io/badge/Tools-200_On--Device-FFC83D?style=flat-square)
![Android 8.0+](https://img.shields.io/badge/Android-8.0%2B_(API_26%E2%80%9335)-42C99A?style=flat-square)
![License: MIT](https://img.shields.io/badge/License-MIT-7EC876?style=flat-square)

**[Download APK (v2.4.3)](https://github.com/void4alt/zelton-android/releases/latest)** · **[Tool Catalogue (200)](docs/TOOL_CATALOGUE.md)** · **[Architecture](docs/ARCHITECTURE.md)**

</div>

Zelton is a local-first Android utility suite packing **200 real on-device tools** across **12 categories**—built with **Kotlin + Jetpack Compose** and accelerated by a compiled **Rust (`zelton_native`)** native compute engine for `arm64-v8a`, `armeabi-v7a`, and `x86_64`.

---

## Key Capabilities

- **Strictly Local & Private:** 198 of 200 tools work 100% offline on your device. No accounts, no subscriptions, no ads, and no background analytics. Optional network features (live HTTP request send, live currency sync, OpenStreetMap tiles) only run when you explicitly turn them on and respect **Offline-only mode**.
- **QR Scanner & Generator:** Live camera and gallery QR/barcode decoding (with torch, zoom, and rotation fallback). Detected URLs show the full domain and ask for confirmation before opening your browser, while Wi-Fi, UPI, email, phone, SMS, coordinates, vCards, and JSON offer instant native actions.
- **GIF, Image, PDF & Media Tools:** Video-to-GIF and Image-to-GIF with Floyd-Steinberg dithering, Boomerang loop, and top/bottom caption boxes; interactive image cropping, filters, watermarks, background removal, and palette extraction; PDF merge, split, reorder, compress, text extraction, watermark, and AES-128 password protection; audio/video trimmers, format converters, and voice recording.
- **GPS Geotagging:** Capture or edit photo EXIF GPS coordinates using live device GPS, a custom map picker, or the EXIF inspector.
- **Student Hub & Developer Center:** GPA/CGPA/SGPA and attendance calculators, exam countdown, timetable, Pomodoro timer, flashcards, 118-element Periodic Table, scientific/matrix/quadratic solvers, plus offline HTML/JavaScript/Python/SQLite playgrounds, JWT decoder, regex tester, diff checker, hash generator, CSS generators, and subnet tools.
- **In-App File Viewer & Batch Export:** Preview images, animated GIFs, multi-page PDFs, ZIP contents, CSV tables, audio/video, and SHA-256/hex outputs before saving—or extract/export batches directly to a new folder or ZIP archive.

---

## 200 Tools Across 12 Categories

| Category | Tools | Highlights |
|---|---:|---|
| **Developer** | 39 | JSON/XML/YAML/SQL/HTML/CSS/JS Formatters, Base64/URL, JWT Decoder, UUID v4/v7, Regex Tester, Hash Generator, Diff Checker, HTTP Builder, QR Generator, Password Generator, HTML/JS/Python/SQLite Playgrounds, CSS Generators, SVG Optimizer/PNG, Cron, IP/Subnet, Ports |
| **Image** | 32 | Compressor, Converter, Resizer, Cropper, Rotator, Flipper, Filters, Grayscale, Sepia, Watermark, EXIF Metadata, Color & Palette Extractor, Pixelate, Blur, Sharpen, Meme/Caption Box, Stitcher, Contact Sheet, Image-to-PDF, Image-to-GIF, BG Removal, Signature Pad, ID/Passport Photo, Favicon/App Icons |
| **Student** | 25 | GPA/CGPA/SGPA, Marks & Percentage Helpers, Attendance Planners, Timetable, Study Planner, Pomodoro Timer, Exam Countdown, Deadlines, Flashcards & Quiz, MCQ Generator, Formula Sheets, Scientific/Matrix/Quadratic/Equation Solvers, Physics Units, Chemistry Molarity, Periodic Table |
| **Data** | 19 | CSV ↔ JSON, CSV Viewer/Cleaner/Merger/Splitter, JSON Tree Explorer, Validator, SQL `INSERT`, Excel (XLSX) ↔ JSON/CSV, TSV → CSV, Formula Helper, Duplicates, PII Anonymizer, Random Dataset, Column Stats, Chart Generator |
| **PDF** | 18 | Merge, Split, Rotate, Compress, PDF ↔ Images, Extract Text, Metadata Viewer/Stripper, Reorder/Delete Pages, Watermark, Page Counter, Page Numbers, AES-128 Protect, Unlock, Text Search, Page Size Converter, PDF Compare |
| **Utilities** | 15 | Unit/Temperature/Currency Converters, Percentage/Age/Date Calculators, Stopwatch & Timer, QR Scanner, Scientific Calculator, RNG, World Clock, Time Zone Converter, Loan EMI, Simple & Compound Interest |
| **Text** | 13 | Word/Character Counter, Case Converter, Cleaner, Deduplicator, Sorter, Reverser, Reading Time, Lorem Ipsum, Markdown/HTML-to-Text, Pattern Extractor, Find & Replace, Text Diff |
| **Audio** | 10 | Trimmer, WAV/M4A Converter, Metadata, Speed & Volume Adjustment, Waveform Viewer, Audio Recorder, Voice Export, Fade In/Out, Silence Remover |
| **Video** | 10 | Compressor, Trimmer, H.264/H.265 Converter, Metadata, Thumbnail & Frame Capture, Video-to-GIF, GIF Frame Extractor, Subtitle Extractor, Aspect Ratio Converter |
| **Files** | 7 | ZIP Creator & Extractor, File Inspector, SHA-256 Verifier, Duplicate Finder, Magic-Byte File Type Detector, Batch QR Image Reader, Secure Token Generator |
| **Documents** | 6 | DOCX ↔ PDF, Resume/CV Builder, Cover Letter Generator, Citation & Bibliography Generators (APA, MLA, Chicago, IEEE, Harvard, BibTeX) |
| **GPS & Geo** | 6 | Live & Custom GPS Geotag Studio, Coordinate Converter, Distance & Bearing Calculator, Location QR Generator, Photo EXIF GPS Viewer |

See the complete list in [docs/TOOL_CATALOGUE.md](docs/TOOL_CATALOGUE.md).

---

## Powered by Kotlin + Rust

Heavy compute paths—Floyd-Steinberg GIF color quantization, image pixel filters, dominant color extraction, SHA/MD5 hashing, unified line diffing, and CSV column statistics—execute in native **Rust** (`rust/zelton_native` compiled to `libzelton_native.so` via Android NDK) while **Kotlin + Jetpack Compose** powers Android UI, CameraX, Media3, `PdfRenderer`, and Storage Access Framework integration.

---

## Install & Build

### Download APK
1. Open [**Latest GitHub Release**](https://github.com/void4alt/zelton-android/releases/latest).
2. Download `app-debug.apk` and install on Android 8.0+ (API 26+).

### Build from Source
Requires **JDK 17**, **Android SDK 35**, **Android NDK `27.2.12479018`**, and **Rust** (`aarch64-linux-android`, `armv7-linux-androideabi`, `x86_64-linux-android`).

```bash
git clone https://github.com/void4alt/zelton-android.git
cd zelton-android

(cd rust/zelton_native && cargo test)
./scripts/build_rust_android.sh
./gradlew :domain:test testDebugUnitTest :app:lintDebug :app:assembleDebug
```

Released under the [MIT License](LICENSE).
