<p align="center">
  <img src="docs/branding/icon-512.png" width="140" alt="Zelton — pixel bee logo" />
</p>

<h1 align="center">Zelton</h1>

<p align="center"><strong>Pixel Honey Studio — a powerful toolbox inside a little pixel honey garden.</strong></p>

Zelton is a local-first Android utility platform: 108 working tools for images, PDFs, developer tasks, text, data, media and everyday calculations — in one native app. Every file is processed on-device. No account, no sign-up, no upload.

Built from scratch with Kotlin and Jetpack Compose. Functionally inspired by the publicly observable feature set of Jellykit (https://jellykit.site/), with an original identity, architecture, UI and implementation. No proprietary source, branding or assets were copied.

## Highlights

- 108 implemented tools across 8 categories (see [docs/TOOL_CATALOGUE.md](docs/TOOL_CATALOGUE.md)).
- Local-first: image/PDF/audio/video/text processing happens on the device.
- Searchable catalogue with favorites, recents, local history and recent exports.
- Pixel Honey design system: honey and caramel gradients, cream surfaces, Silkscreen + Press Start 2P pixel typography, light and dark themes, an animated pixel bee mascot and a hand-drawn pixel garden.
- Storage Access Framework import/export, Android Sharesheet integration.
- Background cache cleanup via WorkManager; sampled bitmap decoding for mid-range devices.
- Unit tests for the shared engines (JSON, CSV, text, diff, encoding, hashing, JWT, regex, timestamps, colors, units, temperature, percentages, age/date math, calculator, randomness, WAV, GIF).

## Screenshots

Real device captures, not mockups:

| Home | Explore |
| --- | --- |
| ![Home](docs/screenshots/home.png) | ![Explore](docs/screenshots/explore.png) |

## Tool categories

| Category | Tools | Examples |
|---|---|---|
| Images | 21 | compress, convert, resize, crop, rotate, filters, watermark, meme, stitch, contact sheet, background remover |
| PDF | 12 | merge, split, rotate, compress, render pages, extract text, reorder, delete pages, watermark, page count |
| Developer | 26 | JSON/XML/YAML/SQL/HTML/CSS/JS formatters, Base64, URL, JWT, UUID v4/v7, regex, hashes, timestamps, color converter, diff, HTTP builder, QR generate, passwords |
| Text | 14 | counters, case converter, cleaner, dedupe/sort/reverse, reading time, lorem ipsum, Markdown/HTML conversion, extraction, find & replace, diff |
| Data | 10 | CSV↔JSON, CSV viewer/cleaner/merger/splitter, JSON viewer/tree, validation, SQL INSERT generator |
| Audio | 6 | trim, convert (WAV/M4A), metadata, speed, volume, waveform |
| Video | 7 | compress, trim, convert, metadata, thumbnail, GIF creator, GIF frame extractor |
| Utilities | 12 | unit/storage/temperature/currency converters, percentages, age/date math, stopwatch, timer, QR scanner, calculator, random numbers |

## Technology stack

Kotlin 2.0 · Jetpack Compose (Material 3) · Navigation Compose · Room · DataStore · Hilt · WorkManager · Coroutines/Flow · Coil · PDFBox-Android · Media3 Transformer · ZXing · Markwon · OkHttp · SnakeYAML.

Minimum Android version: 8.0 (API 26). Target/compile SDK 35.

## Architecture

Single Gradle module (`app`) with strict package boundaries mirroring clean architecture:

```
app/src/main/java/app/zelton/
├── core/          # io, util, DI, work
├── data/          # Room entities/dao, repositories, DataStore settings
├── domain/        # ToolSpec registry and categories
├── designsystem/  # theme, components, brand
├── navigation/    # routes
├── feature/       # home, explore, library, settings, onboarding, tool screens
└── tools/         # engines: engine/ image/ pdf/ media/
```

Engines are pure Kotlin where possible (JSON, CSV, text, units, WAV, GIF) so they are JVM-testable; Android-dependent engines (bitmap, PDFBox, MediaCodec/Media3) are isolated and called only from screens. See [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md).

## Build

Requirements: JDK 17 and the Android SDK (platform 35, build-tools 34+).

```bash
./gradlew assembleDebug        # APK at app/build/outputs/apk/debug/app-debug.apk
./gradlew testDebugUnitTest    # JVM unit tests
./gradlew lintDebug            # Android lint
```

CI runs the same checks on every push and pull request (.github/workflows/android-build.yml) and uploads the debug APK as an artifact.

## Installation

Download the latest APK from [Releases](https://github.com/void4alt/zelton-android/releases/latest), or build locally. The app has no backend and no account system; installing is enough.

## Offline capabilities

- 106 of 108 tools run fully offline.
- `http-request` requires a network connection by definition.
- `currency-convert` ships built-in offline rates; the live ECB refresh button needs internet and is optional.
- Every online tool is labelled in the catalogue and on its tool screen.

## Privacy policy

Zelton does not collect, transmit or sell personal data. Files and text are processed locally with Android APIs and bundled libraries. There are no analytics SDKs, no ad SDKs, no accounts and no background uploads. The app requests INTERNET only for the HTTP Request Builder and the optional currency rate refresh. CAMERA is used only for the QR scanner. Temporary exports live in the app cache and are cleaned by a periodic WorkManager job and by Settings → Clear cache. Full text: [docs/PRIVACY.md](docs/PRIVACY.md).

## Status: implemented vs experimental vs planned

- **Implemented:** all 108 catalogue tools (see docs/PROGRESS.md for per-tool status).
- **Experimental:** video compression/GIF quality tuning on low-end devices; PDF compression is rasterizing (lossy) by design; audio speed changes pitch (tape-style).
- **Planned:** batch image operations, PDF signing/redaction, more unit categories. These are not advertised in-app.

## Contributing

See [CONTRIBUTING.md](CONTRIBUTING.md). New tools must implement real processing, ship unit tests for pure logic, and follow the registry/engine/screen pattern.

## License

MIT — see [LICENSE](LICENSE).

## Attribution

Functionally inspired by the public feature set of Jellykit (jellykit.site). Zelton is an independent implementation with original code, design and branding.
