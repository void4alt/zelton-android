# Reference Analysis — Jellykit (public surface)

Date: 2026-12-09. Method: public HTTP fetches of https://jellykit.site/, its `llms.txt` / `llms-full.txt` documents, category indexes and several individual tool pages (image-compress, pdf-merge, json-formatter, password-generator, qr-generator, csv-to-json). No authentication, no private endpoints, no source copying.

## 1. Observed product facts

- Positioning: "548 free online tools ... No sign-up, no upload: everything runs in your browser."
- 12 categories: Image (86), PDF (61), Data (25), Developer (91), Text (61), Design (33), Files (12), Utilities (79), Business (23), Social media (17), Privacy & security (20), Media (40).
- Each tool has its own page at `/tools/<tool-id>/` with: title, one-line description, the interactive tool UI, a "How to" section, FAQ, Related tools, Popular tools.
- Home: persistent left sidebar navigation (collapsible), brand mark, theme toggle, search entry, sponsor strip, category browsing, popular/tool lists, footer with privacy/local-processing messaging. Mobile collapses the sidebar into a drawer.
- Visuals: light-first "paper" palette with a 4-tile brand mark; dark mode supported via a data-theme attribute and localStorage; strong display typography; bordered cards.
- Performance posture: client-side processing ("never uploaded"), no account, no watermark, no usage limit; PWA manifest, multi-language alternates (~23 locales).
- Discovery: global search, category filtering, per-category indexes, related/popular cross-links, SEO one-line descriptions per tool, `llms.txt` catalogue for agents.
- Individual tools sample:
  - image-compress: live quality preview + output size comparison.
  - pdf-merge: multi-file picker with reorder, single merged output.
  - json-formatter: indentation control, validate + beautify + minify in one tool.
  - password-generator: strength/entropy estimate, charset toggles.
  - qr-generator: payload types (text, URL, Wi-Fi, contacts), PNG/SVG output.
  - csv-to-json: header detection, quoted-field handling, array-of-objects output.
- Errors: inline validation messages near the input; invalid JSON reports position; file tools refuse unsupported formats.
- Offline behaviour: everything is claimed local in-browser; no server processing is exposed publicly.

## 2. Category hierarchy → Zelton mapping

| Jellykit category | Zelton category | Scope decision |
|---|---|---|
| Image | Images | 21 high-value tools (edit/inspect/convert/collage/PDF bridge) |
| PDF | PDF | 12 core document operations |
| Developer | Developer | 26 formatters/encoders/generators/references |
| Text | Text | 14 counters/transformers/comparators |
| Data | Data | 10 CSV/JSON tools |
| Media (audio part) | Audio | 6 audio tools |
| Media (video part) | Video | 7 video tools |
| Utilities | Utilities | 12 converters/calculators |
| Design, Files, Business, Social, Privacy & security | Not shipped in v1 | Out of the initial 108-tool scope; catalogue architecture supports adding categories without rewriting the app |

## 3. Tool inventory (Zelton v1 = 108 tools)

The full table with ids, descriptions and offline status is generated from the code registry into [TOOL_CATALOGUE.md](TOOL_CATALOGUE.md). Counts: Image 21, PDF 12, Developer 26, Text 14, Data 10, Audio 6, Video 7, Utilities 12 (the Utilities count includes a Storage Calculator beyond the reference list).

## 4. Input/output specifications per family

| Family | Input | Output | Engine |
|---|---|---|---|
| Text/dev/data transforms | pasted text or imported text file (SAF) | text, copy/save/share as .txt/.json/.csv/.sql/.html | pure Kotlin engines |
| Image single ops | one image (SAF, sampled to ≤3072 px) | PNG/JPG/WebP bytes + preview + size comparison | Bitmap/Canvas |
| Image multi ops | 2+ images | stitched/contact-sheet PNG, or PDF | Bitmap/Canvas, PDFBox |
| PDF ops | one or more PDFs | PDF/images/text/ZIP | PDFBox-Android + PdfRenderer |
| Audio | audio file | WAV (all DSP), M4A/AAC (converter), PNG waveform, text metadata | MediaExtractor/MediaCodec |
| Video | video file | MP4 (H.264/AAC via Media3), JPEG thumbnail, GIF, ZIP of frames | Media3 Transformer, MediaMetadataRetriever, Movie |
| Utilities | numeric/text/date fields | computed text, QR PNG, camera scan result | pure Kotlin + ZXing |

## 5. Processing requirements and Android strategy

- Local processing: all tools implemented with on-device libraries; no server API in any tool except the HTTP Builder (user-directed) and the optional currency refresh.
- Large files: bitmap decode uses `inSampleSize` and a 3072 px cap; media ops stream from ContentResolver; file reads are capped at 256 MB with a clear error.
- Background safety: heavy work runs on Dispatchers.IO/Default inside view-model-scoped coroutines; the UI stays responsive with explicit progress states. A periodic WorkManager job prunes cache exports older than 7 days.
- Persistence: Room for favorites/recents/history/export records; DataStore for theme and onboarding.
- SAF import/export and Sharesheet through a FileProvider.

## 6. Features requiring native adaptation (vs browser reference)

- Live quality preview: adapted to explicit “Process → preview + size” because re-encoding on every slider tick is wasteful on mid-range phones. Options remain adjustable before running.
- Browser-only APIs (WebCodecs, File System Access, AVIF encode) replaced with Android equivalents (MediaCodec/Media3, SAF, JPEG/PNG/WebP). AVIF output is not offered; it is listed as planned.
- ZIP download replaced with SAF save + Sharesheet; multi-output tools also offer a single ZIP.
- PDF compression is implemented as deliberate rasterize+JPEG rebuild (lossy, text becomes non-selectable) with a UI note, instead of pretending to losslessly shrink arbitrary PDFs.
- Audio speed is tape-style (pitch shifts) and documented in the tool UI; time-stretch without pitch shift is planned.
- Currency conversion ships offline snapshot rates with an explicit optional live refresh (frankfurter.app, ECB data), so offline claims stay honest.
- QR scanning uses the camera via ZXing Embedded; generated QR supports text/URL/Wi-Fi/email/phone/SMS/contact payloads.

## 7. Limitations and testing requirements

- Image/PDF/media engines need Android runtime verification (no emulator in this build environment). They are implemented and compile-verified; PROGRESS.md marks them “device verification pending”.
- PDFBox text extraction cannot read scanned-only PDFs (no OCR). The UI says so.
- GIF frame extraction uses `android.graphics.Movie` (deprecated but functional); very large GIFs are capped at 120 frames.
- Video export depends on device hardware encoders; some codecs may fail on specific devices and surface an error message instead of crashing.
- HTTP Builder allows cleartext HTTP (documented, intentional for a developer tool).
- Unit tests cover pure engines; instrumented UI tests exist for the registry and tool-card rendering, but were not executed in this environment because no emulator/device was available.
