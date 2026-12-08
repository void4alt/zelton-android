# Contributing to Zelton

Zelton is a local-first, modular Android utility suite. Every utility listed in the catalogue must perform its actual operation on-device without stubs or fake progress states.

## Adding a New Tool

1. Choose the appropriate `:tools:<category>` module (or create a new module if introducing a new category).
2. Define an immutable `ToolDefinition` describing its `id`, `name`, `shortDescription`, `category`, `inputType`, `outputType`, `options`, and `supportedExtensions`.
3. Implement `ZeltonTool` with real, memory-safe local processing (`SafFileHelper` for SAF/URIs, `Dispatchers.Default`/`IO`).
4. Bind both the `ToolDefinition` (`@Provides @IntoSet`) and `ZeltonTool` (`@Binds @IntoMap @StringKey("<id>")`) in Hilt so `ToolRegistry` discovers the metadata while keeping the processor lazy-loaded.
5. Add unit tests covering valid inputs, edge cases, and error diagnostics.
6. Update `docs/PROGRESS.md` and `docs/TOOL_CATALOGUE.md`.

## Verification Before PR

```bash
./gradlew :domain:test testDebugUnitTest :app:lintDebug :app:assembleDebug
```
