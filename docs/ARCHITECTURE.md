# Zelton Architecture

## 1. Design Goals

- **Local-First Execution**: All file and text utilities execute on-device using Kotlin, Android framework APIs, PdfBox-Android, Media3, and ZXing.
- **Lazy Engine Loading**: Startup loads only lightweight `ToolDefinition` descriptors into `ToolRegistry`. Heavy processors (`ZeltonTool` implementations) are bound via Hilt `@IntoMap` `Provider<ZeltonTool>` and instantiated strictly when opened or executed.
- **Clean Multi-Module Boundaries**: Each tool category and each UI screen is isolated in its own Gradle module.
- **Memory & Storage Safety**: Bitmaps decode with `inSampleSize` bounding, SAF URIs stream via `ContentResolver`, and temporary working files are cleared automatically after execution (configurable in Settings).

## 2. Module Dependency Graph (20 Gradle Modules)

```text
:app
 ├── :navigation (depends on :domain, :designsystem, :feature:*)
 │    ├── :feature:home (depends on :domain, :core, :designsystem)
 │    ├── :feature:explore (depends on :domain, :designsystem)
 │    ├── :feature:tool (depends on :domain, :core, :designsystem)
 │    ├── :feature:library (depends on :domain, :core, :designsystem)
 │    └── :feature:settings (depends on :domain, :core, :designsystem)
 ├── :data (Room + DataStore; depends on :domain, :core)
 ├── :designsystem (Material 3 dark-first theme, components, logo)
 ├── :core (DispatcherProvider, SafFileHelper; depends on :domain)
 ├── :domain (ToolDefinition, ZeltonTool, ToolRegistry, Repository interfaces)
 └── :tools:* (each depends on :domain, :core)
      ├── :tools:text
      ├── :tools:developer (also depends on :tools:text)
      ├── :tools:data (also depends on :tools:developer)
      ├── :tools:image
      ├── :tools:pdf (also depends on :tools:image)
      ├── :tools:audio
      ├── :tools:video (also depends on :tools:image)
      ├── :tools:utilities
      └── :tools:files
```

## 3. Data & Execution Flow

1. **Discovery (`ToolRegistry`)**: Aggregates `Set<ToolDefinition>` for instant search, category counts, sorting (`Popular`, `A–Z`, `Recently added`, `Recently used`), favorite filtering, and MIME/extension routing (`suggestForInput`).
2. **Persistence (`Room` + `DataStore`)**:
   - `ZeltonDatabase` stores `favorites`, `recent_tools`, `recent_files`, and `history`.
   - `DataStorePreferencesRepository` persists `ThemeMode` (`Dark`, `Light`, `System`), `offlineOnlyMode`, `autoCleanTempFiles`, and `onboardingCompleted`.
3. **Tool Host (`ToolViewModel` / `ToolScreen`)**:
   - Renders inputs (`TEXT`, `IMAGE`, `MULTI_IMAGE`, `PDF`, `MULTI_PDF`, `AUDIO`, `VIDEO`, `FILE`, `NONE`), declarative options (`SelectOption`, `ToggleOption`, `SliderOption`, `TextOption`), or interactive panels (`Stopwatch & Timer`, `Calculator`, `QR Scanner`).
   - Executes `ZeltonTool.execute` on `Dispatchers.Default`, supports debounced live preview where `supportsLivePreview = true`, surfaces line/column error diagnostics with cursor jump, and exports outputs via Android SAF (`ACTION_CREATE_DOCUMENT`) or `FileProvider` Sharesheet (`ACTION_SEND`).
