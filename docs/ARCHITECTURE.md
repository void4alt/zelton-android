# Zelton Architecture

## 1. Design Goals

- **Local-First Execution**: All file, document, student, media, GPS, and text utilities execute on-device using a Hybrid Kotlin + Rust JNI Engine (`rust/zelton_native`), Android framework APIs, PdfBox-Android, Media3, ZXing, `ExifInterface`, SQLite, `coil-gif` animated decoding, and offline OOXML/Python/GIF89a engines.
- **Lazy Engine Loading**: Startup loads only lightweight `ToolDefinition` descriptors into `ToolRegistry`. Heavy processors (`ZeltonTool` implementations) are bound via Hilt `@IntoMap` `Provider<ZeltonTool>` and instantiated strictly when opened or executed.
- **Clean Multi-Module Boundaries**: Each tool category and each UI screen is isolated in its own Gradle module.
- **Memory & Storage Safety**: Bitmaps decode with `inSampleSize` bounding, SAF URIs stream via `ContentResolver`, ZIP extraction enforces Zip-Slip/bomb guards, and temporary working files are cleared automatically after execution (configurable in Settings).

## 2. Module Dependency Graph (23 Gradle Modules)

```text
:app
 ├── :navigation (depends on :domain, :designsystem, :feature:*)
 │    ├── :feature:home (depends on :domain, :core, :designsystem)
 │    ├── :feature:explore (depends on :domain, :designsystem)
 │    ├── :feature:tool (depends on :domain, :core, :designsystem, :tools:gps)
 │    ├── :feature:library (depends on :domain, :core, :designsystem)
 │    └── :feature:settings (depends on :domain, :core, :designsystem)
 ├── :data (Room + DataStore; depends on :domain, :core)
 ├── :designsystem (Pixel Honey M3 theme, BeeMascot, PixelGarden, icons)
 ├── :core (DispatcherProvider, SafFileHelper, SqlStatementHelper, WavWriter, MathExpressionEvaluator, GifCodec, CaptionBoxRenderer, ZeltonNativeBridge; depends on :domain)
 ├── :domain (ToolDefinition, ZeltonTool, ToolRegistry, Repository interfaces)
 └── :tools:* (12 isolated engines; each depends on :domain, :core)
      ├── :tools:text
      ├── :tools:developer (also depends on :tools:text)
      ├── :tools:data (also depends on :tools:developer)
      ├── :tools:image (uses :core `GifCodec` & `CaptionBoxRenderer` for `image_to_gif` & `image_meme`)
      ├── :tools:pdf (also depends on :tools:image)
      ├── :tools:documents (also depends on :tools:pdf)
      ├── :tools:audio
      ├── :tools:video (also depends on :tools:image; uses :core `GifCodec` & `CaptionBoxRenderer` for `video_to_gif`)
      ├── :tools:student
      ├── :tools:gps
      ├── :tools:utilities
      └── :tools:files
```

## 3. Data & Execution Flow

1. **Discovery (`ToolRegistry`)**: Aggregates `Set<ToolDefinition>` across all 200 tools and 12 categories for instant search, category counts, sorting (`Popular`, `A–Z`, `Recently added`, `Recently used`), favorite filtering, related tool recommendations (`relatedToolIds`), and MIME/extension routing (`suggestForInput` including `.docx`, `.xlsx`, `.tsv`, `.svg`, images, PDF, audio, video, CSV/JSON).
2. **Navigation & Dedicated Hubs (`ZeltonNavHost` / `HubScreens`)**:
   - Adaptive bottom bar / navigation rail across `home`, `explore`, `library`, and `settings`, plus dedicated hub routes `hub/student` (`StudentHubScreen`) and `hub/developer` (`DevCenterScreen`) and global `Ctrl+K` / `Cmd+K` `QuickSearchCommandDialog`.
3. **Persistence (`Room` + `DataStore`)**:
   - `ZeltonDatabase` (v2) stores `favorites`, `recent_tools`, `history`, `recent_files`, and `student_items` (`StudentDao` / `StudentRepository` for timetables, planners, assignments, exams, flashcard decks, and formula sheets).
   - `DataStorePreferencesRepository` persists `ThemeMode` (`Dark`, `Light`, `System`), `offlineOnlyMode`, `autoCleanTempFiles`, and `onboardingCompleted`.
4. **Tool Host (`ToolViewModel` / `ToolScreen`)**:
   - Renders inputs (`TEXT`, `IMAGE`, `MULTI_IMAGE`, `PDF`, `MULTI_PDF`, `AUDIO`, `VIDEO`, `FILE`, `MULTI_FILE`, `NONE`), declarative options (`SelectOption`, `ToggleOption`, `SliderOption`, `TextOption`), Tool Info sheet (`usageGuide`, `supportedFormatsLabel`, `relatedToolIds`), or specialized interactive studios:
     - Core & Hub Studios: `stopwatch_timer`, `calculator`, `qr_scanner`, `gps_geotag_studio` (`GpsGeotagStudioPanel`), `signature_pad`, `audio_recorder`, `html_preview`, `js_playground`, `sql_playground`, `pomodoro_timer`, `flashcard_quiz`.
     - Modular Media, Image, PDF & Dev Studios: `GifStudioPanels` (`video_to_gif_studio`, `image_to_gif_studio`), `ImageStudioPanels` (`image_meme_studio`, `image_crop_studio`, `image_filters_studio`, `image_watermark_studio`), `PdfWorkbenchPanel` (`pdf_workbench`), `MediaScrubberPanels` (`media_trim_studio`), and `DevProStudioPanels` (`dev_pro_studio`).
   - Shared media engine in `:core` (`com.zelton.core.media`): `GifCodec` (GIF89a encoder/decoder with Floyd-Steinberg dithering, configurable `loopCount`, disposal method 2, and `buildBoomerangFrames`) and `CaptionBoxRenderer` (uncropped White/Dark `StaticLayout` caption bar expansion shared across `video_to_gif`, `image_to_gif`, and `image_meme`), avoiding any circular dependency between `:tools:video` and `:tools:image`.
   - `ZeltonApplication` implements `coil.ImageLoaderFactory` with `coil-gif` (`ImageDecoderDecoder.Factory` on API 28+ and `GifDecoder.Factory` on API 26–27) for native animated GIF playback in studios and `OutputFileViewerDialog`.
   - Executes `ZeltonTool.execute` on `Dispatchers.Default`, supports debounced live preview where `supportsLivePreview = true` (and `specialUiKey == null`), surfaces line/column error diagnostics with cursor jump, inspects generated outputs in `OutputFileViewerDialog` (Image/GIF playback with Play/Pause & frame count, `PdfRenderer` multi-page PDF, in-ZIP entry inspection, CSV table/raw, code/text, audio/video, binary SHA-256/hex), and exports via Android SAF (`CreateDocument`), `OpenDocumentTree` new-folder creation (`SafFileHelper.saveFilesToNewFolder`), batch ZIP bundling (`SafFileHelper.createZipArchiveFromGeneratedFiles`), or `FileProvider` Sharesheet (`ACTION_SEND`).

## 4. Hybrid Kotlin + Rust JNI Engine

- **Native Crate (`rust/zelton_native`)**: Implements performance-critical kernels (`nativeVersion`, `nativeQuantizeAndDitherFrame`, `nativeApplyPixelFilter`, `nativeExtractDominantColors`, `nativeComputeDigests`, `nativeLineDiff`, `nativeColumnStats`) compiled into `libzelton_native.so`.
- **Cross-Compilation (`./scripts/build_rust_android.sh`)**: Uses Android NDK `27.2.12479018` (`aarch64-linux-android`, `armv7-linux-androideabi`, `x86_64-linux-android`) to output `libzelton_native.so` into `core/src/main/jniLibs/{arm64-v8a,armeabi-v7a,x86_64}/` (gitignored, built in CI before Gradle packaging).
- **JVM Fallback (`com.zelton.core.rust.ZeltonNativeBridge`)**: Loads `zelton_native` on Android devices and transparently falls back to pure-Kotlin implementations when running on host JVM / Robolectric unit tests where Android `.so` binaries are unavailable.
