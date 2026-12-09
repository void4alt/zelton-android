# Zelton Architecture

## Principles

1. Local-first: no tool depends on a server except where the network is the point (HTTP builder, optional currency refresh).
2. Registry-driven catalogue: every tool is a `ToolSpec` in one place; screens are dispatched by category and id, so adding tools does not require navigation rewrites.
3. Pure engines where possible: text/JSON/CSV/units/WAV/GIF logic has no Android imports, enabling fast JVM tests.
4. Isolated platform engines: bitmap, PDFBox, MediaCodec/Media3 code lives in focused packages and is invoked on background dispatchers.
5. Fail visibly: every tool screen has an error banner and a retry/reset path; no fake progress.

## Module decision

v1 uses a single Gradle module with enforced package boundaries instead of many Gradle modules. Rationale: build speed and reliability on a fresh project; the package layout mirrors the target clean-architecture split (core/data/domain/designsystem/feature/tools). Packaging can be split later without moving logic, because screens never touch Room/DAO directly and engines never touch Compose.

## Layer map

```
feature/  (Compose screens + ViewModels)
  ├── home, explore, library, settings, onboarding
  └── tool/  (ToolHost → family hosts; ToolViewModel; Exporter/SAF helpers)

domain/   ToolSpec, ToolCategory, ToolRegistry (search, popular, counts)

tools/    engines
  ├── engine/   pure: Json, Text, Diff, Dev (encode/jwt/hash/regex/time/color/sql/markup/yaml), Data (CSV), Units (converters/calculator), Qr payload builders
  ├── image/    ImageEngine (decode/encode/filters/blur/sharpen), ImageComposeEngine (watermark/meme/stitch/sheet/palette/bg-remove/exif)
  ├── pdf/      PdfEngine (PDFBox + PdfRenderer)
  └── media/    WavEngine, GifEncoder, AudioEngine (MediaCodec), VideoEngine (Media3/Movie)

data/     Room (favorites/usage/history/exports), repositories, DataStore settings

core/     ExportStore (cache), FileIo (SAF reads), ZipUtil, DI module, WorkManager cleanup

designsystem/  theme, typography, colors, components, brand, formatters
```

## Data flow

- Import: SAF → ContentResolver → sampled read/decode → engine → bytes.
- Run: screen coroutine (Default/IO) → engine → result state → UI preview + actions.
- Export: SAF `CreateDocument` writes the user copy; the same bytes are also staged in the app cache (pruned after 7 days) so Recent files and Sharesheet work.
- History: each run records tool id, success flag and a short summary in Room; usage counters drive Recently used; favorites are separate.

## Concurrency and memory

- All heavy work off the main thread; Media3 Transformer is created/started on the main looper as required and awaited in a suspend bridge.
- Bitmaps: bounds-first decode with power-of-two sampling capped at 3072 px for single-image tools and 1200–2400 px for previews/collages. Intermediates are recycled on reset. File reads are capped at 256 MB.
- Audio decode is capped at 20 minutes of PCM to bound memory (~40 MB at 44.1 kHz stereo).
- Video/GIF outputs are capped by explicit frame limits (100 GIF frames, 120 extracted frames).

## Error handling

- Engines throw `IllegalArgumentException`/`IllegalStateException` with human-readable messages; screens catch and render an ErrorBanner, recording failure in history.
- PDFBox loading/saving errors surface as messages (encrypted/corrupt PDFs are not crash paths).
- Network failures in HTTP Builder and currency refresh leave the last valid state intact.

## Testing strategy

- JVM unit tests per engine (JSON parse/round-trip, CSV quoting rules, text transforms, diff LCS, encoders, hashes, JWT, timestamps, colors, units, temperature, percentages, age/date, calculator, randomness, WAV header/trim/speed/volume, GIF container).
- Instrumented tests (androidTest): registry integrity and a Compose rendering test for the tool card. Not executed in the build environment used for this delivery (no emulator).

## Extension recipe (adding a tool)

1. Add a `ToolSpec` to the correct list in `domain/Tool.kt`.
2. Implement/point to an engine function (pure if possible).
3. Add the id to the correct family host (`TextToolHost`, `ImageToolHost`, `PdfToolHost`, `MediaToolHost`, `UtilityToolHost`).
4. Reuse scaffolds (TextToolScaffold, ToolPage, PickerCard, OutputActions, Exporter).
5. Add unit tests for logic that can run on the JVM; verify on device for bitmap/media work.
