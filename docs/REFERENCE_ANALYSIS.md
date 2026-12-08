# Reference Analysis: Jellykit (`https://jellykit.site/`)

> Observed via direct browser inspection on 2026-12-05. This document captures publicly observable product behavior, UX patterns, category taxonomy, and technical translation to **ZELTON**, an independent native Android application.

---

## 1. Executive Summary

Jellykit is a local-first web utility suite presenting **547 unique tools** (sidebar shows 696 category-tagged listings across 12 functional categories + 1 sponsored `Career` entry) that execute client-side in the browser with no file uploads or mandatory accounts.

Zelton adapts this utility-suite concept into a **native Android 8.0+ (API 26+) offline-first platform** built with Kotlin, Jetpack Compose, Material 3, Room, DataStore, Hilt, WorkManager, Storage Access Framework (SAF), PDFBox-Android, Media3, and ZXing. Zelton uses an original dark-first visual identity (deep charcoal, graphite surfaces, electric violet and blue accents) and native Android system integrations (Sharesheet, SAF document pickers, background `WorkManager` workers, scoped cache cleanup).

---

## 2. Observed Web Features & UX Patterns

### 2.1 Homepage & Navigation Architecture
- **Desktop / Tablet Shell**:
  - Collapsible left sidebar with brand header, `Search everything (⌘K)` trigger, workspace links (`Home`, `Recent`, `Favorites`), collapsible `Tools` category tree with per-category item counts, and footer links (`Privacy`, `Settings`, `Contact`).
  - Top bar with breadcrumb/context title, global search shortcut, language selector (22 locales), `Local` processing badge (popover explaining zero-upload execution), and theme switcher (`Light`, `Dark`, `System`).
- **Mobile Shell (`390×844` viewport)**:
  - Collapsible sidebar is replaced by a compact top bar (brand, `Local` badge, locale/actions) and a fixed 5-slot bottom navigation bar (`Home`, `Browse`, prominent `Search`, `Recent`, `Settings`).
- **Home Dashboard Sections**:
  1. Hero + Universal Multi-Type Dropzone (`Image, PDF, CSV, JSON, ZIP, Text, Audio, Video, SVG, Font` with `Choose file` and `Paste` actions) that auto-detects input type and routes to matching tools.
  2. `Quick actions` (12 high-frequency shortcuts: Photo Editor, Image Compressor, Image Converter, Merge PDF, Split PDF, Compress PDF, CSV Studio, JSON Formatter, Password Generator, Unit Converter, ZIP Creator, Word Counter).
  3. `Your workspace` (`Recent files`, `Recently used` tools with relative timestamps and open counts, `Your tools` starred favorites).
  4. `Curated · Most used` (top 8 tools).
  5. `Browse tools` category grid + per-category preview strips.

### 2.2 Search, Discovery & Filtering
- **Global Search Modal**: Live-filters across tool names, descriptions, categories, and recent files; supports empty-state feedback and total local tool count indicator.
- **Category Catalogue (`/images/`, etc.)**:
  - Sort options: `Recommended`, `Popular`, `Recently used`, `A–Z`.
  - Format/capability filter chips (e.g., `All`, `Works with Image`, `Works with SVG`, `Works with PDF`).
  - Inline keyword filter narrowing the visible grid immediately.

### 2.3 Individual Tool Anatomy (5 Inspected Tools)
1. **Image Compressor (`/tools/image-compress/`)**:
   - Input: file picker, drag-drop, or clipboard paste.
   - Behavior: live preview updates when quality/format controls change; displays original vs. compressed size; exports compressed output locally.
   - Formats: JPEG, PNG, WebP, AVIF (plus GIF/SVG notes).
2. **Merge PDF (`/tools/pdf-merge/`)**:
   - Input: multi-file PDF selection + drag-to-reorder + optional page ranges per document.
   - Behavior: explicit `Merge` action button (disabled until inputs exist); produces merged PDF locally.
3. **JSON Formatter (`/tools/json-formatter/`)**:
   - Input: text editor + `Open` file + `Sample` loader.
   - Controls: output tabs (`Raw`, `Tree`, `Table`, `Schema`, `YAML`, `CSV`), indentation (`2 spaces`, `4 spaces`, `Tab`), `Sort keys`, `JSON Lines`, `Beautify`, `Minify`.
   - Output & Diagnostics: live background-worker validation, document stats (Size, Depth, Keys, Objects, Arrays, Values), collapsible tree view, `Copy`, `Export`. Invalid JSON displays exact `Line X, column Y` inline error with a `Go to error` jump action.
4. **Word Counter (`/tools/word-counter/`)**:
   - Input: text area + `Open` file + `Clear`.
   - Controls: configurable `Reading speed (WPM)` (default 238).
   - Output: live counts (Words, Characters with/without spaces, Sentences, Paragraphs, Lines, Unique words, UTF-8 bytes), readability metrics (Reading/Speaking time, Avg word/sentence length, Longest word), top frequent words.
5. **CSV to JSON (`/tools/csv-to-json/`)**:
   - Input: dual CSV / JSON panes + `Sample` + file import.
   - Controls: direction (`CSV → JSON`, `JSON → CSV`), delimiter (`Comma`, `Semicolon`, `Tab`, `Pipe`), type detection (`numbers, booleans, nulls`), dotted header nesting (`a.b → {a:{b}}`), `Swap`, `Copy`, `Export`.

### 2.4 Local Persistence & Privacy Model
- Favorites, recent tool history (timestamp + open count), recent files (optional cached copies, disabled by default), and preferences are stored locally (IndexedDB / `localStorage` on web).
- Settings exposes storage usage (`KB` / `MB`), toggle for keeping recent file copies, and `Erase all local data`.
- Privacy disclosures distinguish local WebAssembly/Canvas/Worker processing from explicit limits (memory caps on huge files, no offline OCR, browser codec variance).

---

## 3. Category Hierarchy (Observed vs. Zelton Mapping)

| Reference Category | Observed Count | Zelton Native Module | Core Capabilities |
|---|---:|---|---|
| Images | 99 | `tools:image` | Compress, convert (JPEG/PNG/WEBP), resize, crop, rotate/flip, filters (grayscale, sepia, invert, blur, sharpen, pixelate, vignette), watermark, EXIF view/strip, color/palette extract, meme, stitcher, contact sheet, image-to-PDF, solid/chroma background removal |
| PDF | 61 | `tools:pdf` | Merge, split, rotate, compress/re-render, PDF-to-images, images-to-PDF, extract text, metadata view/strip, reorder/delete pages, watermark, page counter |
| Developer | 134 | `tools:developer` | JSON/XML/YAML/SQL/HTML/CSS/JS formatters & minifiers, JSON validator, Base64/URL/Hex encode/decode, JWT decoder, UUID v4/v7, Regex tester, Hash (MD5/SHA-1/SHA-256/SHA-512), Timestamp/Unix, Color converter, Diff checker, HTTP request builder, QR generator, Password/secret generator |
| Text | 68 | `tools:text` | Word/char/line/sentence/reading-time counters, case converters, cleaner, dedup lines, sort/reverse lines, Lorem Ipsum, Markdown<->HTML/text, extractors (URLs, emails, numbers, hashtags), find & replace, text diff |
| Data | 38 | `tools:data` | CSV↔JSON, CSV viewer/cleaner/merger/splitter, JSON viewer/tree explorer, JSON/CSV validation, SQL INSERT generator, statistics calculator |
| Utilities | 91 | `tools:utilities` | Unit/temperature/bytes/speed/area converters, percentage/age/date/EMI/discount/scientific calculators, stopwatch, timer, RNG, currency converter (offline cached/manual + explicit online rate sync), CameraX QR scanner |
| Media (Audio/Video) | 41 | `tools:audio`, `tools:video` | Audio metadata, waveform viewer, WAV converter, trimmer, speed/volume; Video metadata, thumbnail extractor, trimmer, compressor/converter (Media3), video-to-GIF, GIF frame extractor |
| Files & Security | 53 (17+36) | `tools:files` | File inspector/MIME/hash, ZIP creator & extractor, AES file/text encrypt/decrypt, batch rename/export |

*(Sponsored `Career`, `Business` templates, and `Social` presets map cleanly into `tools:image` aspect presets, `tools:text`, and `tools:utilities` without copying web sponsorships.)*

---

## 4. Input / Output & Processing Specifications

- **Text / Code Tools**:
  - Input: `String` via Compose `TextField`, clipboard paste, or SAF `ACTION_OPEN_DOCUMENT` (`text/*`, `application/json`, `text/csv`, etc.).
  - Processing: `Dispatchers.Default` pure-Kotlin processors with debounced live execution for small payloads (< 256 KB) and explicit run + cancellation for large files.
  - Output: Preview + stats + line/column error diagnostics + Clipboard copy + SAF `ACTION_CREATE_DOCUMENT` export + Android Sharesheet (`Intent.ACTION_SEND`).
- **Image Tools**:
  - Input: SAF `PickVisualMedia` / `ACTION_OPEN_DOCUMENT` (`image/*`) or incoming `ACTION_SEND` share intent.
  - Processing: Sampled preview decoding (`BitmapFactory.Options.inSampleSize`) to avoid OOM on mid-range devices; full-resolution processing on `Dispatchers.Default`; EXIF read/strip via `androidx.exifinterface.media.ExifInterface`.
  - Output: Before/after dimensions & byte delta, preview thumbnail, save to `MediaStore` / SAF, share via `FileProvider`.
- **PDF Tools**:
  - Input: Single or multiple SAF PDF URIs (`application/pdf`), copied safely to app-scoped cache during processing and deleted in `finally` blocks.
  - Processing: `PdfBox-Android` (`PDDocument`, `PDFMergerUtility`, `PDFTextStripper`, `PDFRenderer` / Android `android.graphics.pdf.PdfRenderer` + `PdfDocument`).
  - Output: Multi-page preview thumbnails, extracted text, page counts, or exported PDF/PNG files.
- **Audio & Video Tools**:
  - Input: SAF audio/video URIs (`audio/*`, `video/*`).
  - Processing: `MediaMetadataRetriever` for metadata & thumbnails; `MediaExtractor` / `MediaMuxer` / PCM WAV DSP for audio trim, WAV conversion, waveform peaks, volume/speed; `androidx.media3:media3-transformer` for hardware-accelerated video trim/resize/transcode; pure Kotlin/Android GIF encoder/decoder for GIF tools.
  - Background: Long operations run in `ToolViewModel` on `Dispatchers.Default` with progress callbacks (`(Float, String) -> Unit`); `ZeltonApplication` also initializes `HiltWorkerFactory` for `WorkManager` support.

---

## 5. Native Android Adaptations & Limitations

1. **Mobile-First Navigation**: Replaced Jellykit's persistent desktop sidebar with adaptive Material 3 navigation: bottom bar (`Home`, `Explore`, `Library`, `Settings`) on phones (`< 600dp`), navigation rail on tablets (`>= 600dp`), and inline live search on `Home` and `Explore` (plus a `ModalBottomSheet` for Universal File Import routing).
2. **Scoped Storage & Memory Safety**: Android 8–15 scoped storage requires SAF `ContentResolver` streams instead of raw filesystem paths; large bitmaps and multi-page PDFs use `inSampleSize` previews and explicit `recycle()` / stream closing to stay stable on mid-range 4 GB RAM devices.
3. **True Offline vs. Explicit Online Features**:
   - **100% Offline**: All Text, Developer (except sending live HTTP requests), Data, Image, PDF, Files, Audio, Video, and Utility calculators/timers/QR tools run completely offline.
   - **Explicitly Online (User-Triggered Only)**: Sending live HTTP requests in HTTP Request Builder, and optionally syncing live FX rates in Currency Converter (which still operates offline with editable/cached rates).
4. **Media Codec & Background Removal Boundaries**:
   - Audio/Video encoding relies on Android platform `MediaCodec` + `MediaMuxer` (AAC/M4A, MP4/H.264/HEVC, PCM/WAV) without bundling a ~30 MB FFmpeg binary, keeping APK size lean.
   - Background removal implements deterministic solid-color / chroma-key / edge-flood background removal natively on `Bitmap` pixels without downloading external cloud models.

---

## 6. Testing & Verification Requirements

- **Unit Tests (`testDebugUnitTest`)**:
  - JSON validation/formatting/error line+column accuracy, XML/YAML/SQL/HTML/CSS/JS formatting, Base64/URL/JWT/Hash/UUID/Regex/Diff/Color math.
  - RFC-4180 CSV parser (quoted fields, embedded commas/newlines, custom delimiters, dotted nesting, SQL INSERT escaping).
  - Text counters, cleaners, case converters, Markdown<->HTML.
  - Real `Bitmap` transformations (compress size delta, resize dimensions, crop bounds, rotate/flip, grayscale/sepia/blur/pixelate pixel verification) and real `PdfDocument` / `PDFBox` merge/split/page-count/text-extraction via Robolectric or JVM tests.
  - `ToolRegistry` search/filter/sort integrity and `Room` / `DataStore` persistence tests.
- **UI & Integration Tests**:
  - Compose UI tests verifying Home search, Explore category/sort/favorite filters, Tool execution + export/reset/error states, Library history persistence/clear, and Settings theme/storage controls.
- **Build & Lint Verification**:
  - `./gradlew :domain:test testDebugUnitTest :app:lintDebug :app:assembleDebug` must pass cleanly locally and in GitHub Actions before release.
