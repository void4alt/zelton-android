# Capturing screenshots

No emulator was available in the build environment that produced this repository, so screenshots are intentionally not fabricated. To capture real ones:

1. Build and install: `./gradlew installDebug` (or install the CI debug APK).
2. Open the app and complete onboarding.
3. Capture these screens (device or emulator):
   - Home (branding, search, import, popular, categories)
   - Explore with a query and a category filter
   - A tool screen mid-process (Image Compressor with result preview)
   - Library (favorites + recent files)
   - Settings (appearance + privacy cards)
4. Save as PNG in `screenshots/` with names: `home.png`, `explore.png`, `tool-image-compress.png`, `library.png`, `settings.png`.
5. Add them to README under the Screenshots section.

Do not commit mockups or marketing renders that do not match the running app.
