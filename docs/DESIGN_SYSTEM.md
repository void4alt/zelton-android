# Zelton Design System — Pixel Honey Studio

The `:designsystem` module implements the **Zelton — Pixel Honey Studio** visual language across Jetpack Compose and Material 3. It pairs retro pixel typography (`Silkscreen` and `Press Start 2P`), an animated pixel-art bee mascot (`BeeMascot`), and a warm espresso-dark & cream-light honey palette while isolating UI tokens from `:domain` and `:feature:*` modules.

## 1. Package Layout

```text
designsystem/src/main/kotlin/com/zelton/designsystem/
├── color/ZeltonColors.kt
├── typography/ZeltonTypography.kt
├── dimensions/ZeltonSpacing.kt
├── shapes/ZeltonShapes.kt
├── theme/Theme.kt
└── components/
    ├── PixelBeeMascot.kt
    ├── PixelGarden.kt
    ├── PixelHoneyComponents.kt
    ├── ZeltonBeeLogo.kt
    ├── ZeltonBottomBar.kt
    ├── ZeltonButton.kt
    ├── ZeltonCard.kt
    ├── ZeltonCategoryChip.kt
    ├── ZeltonCategoryIcon.kt
    ├── ZeltonDialog.kt
    ├── ZeltonEmptyState.kt
    ├── ZeltonFilePicker.kt
    ├── ZeltonLoadingState.kt
    ├── ZeltonSearchBar.kt
    ├── ZeltonSlider.kt
    ├── ZeltonSnackbar.kt
    ├── ZeltonStatusComponents.kt
    └── ZeltonToolCard.kt
```

## 2. Color Palette & Semantic Tokens

Access via `MaterialTheme.colorScheme` or `ZeltonTheme.colors` (`LocalZeltonColors.current`).

### Dark Theme (Dark Espresso + Honey Yellow)

| Role | Token (`ZeltonTheme.colors`) | Hex | Material 3 Role |
|---|---|---|---|
| Background | `backgroundPrimary` | `#1C110B` | `background` |
| Secondary Background | `backgroundSecondary` | `#21130C` | `surfaceContainerLow` |
| Card Surface | `surfaceCard` | `#251710` | `surface` |
| Elevated Surface | `surfaceElevated` / `cardElevated` | `#352114` | `surfaceVariant` / `surfaceContainerHigh` |
| Highest Surface | `ZeltonPalette.ObsidianHighest` | `#40291A` | `surfaceContainerHighest` |
| Honey Accent | `honeyBrand` / `primaryAccent` | `#FFC83D` | `primary` |
| On Honey Ink | `onHoneyBrand` / `onPrimaryAccent` | `#24170F` | `onPrimary` |
| Secondary Accent | `secondaryAccent` | `#F5A623` | — |
| Primary Text | `textPrimary` | `#F7E8CB` | `onBackground` / `onSurface` |
| Secondary Text | `textSecondary` | `#D6BA8E` | `onSurfaceVariant` |
| Muted Text | `textMuted` | `#A98C64` | — |
| Border | `border` | `#8A6642` | `outline` |
| Subtle Border | `borderSubtle` | `#4E3423` | `outlineVariant` |
| Success | `success` | `#7EC876` | — |
| Warning | `warning` | `#F5A623` | — |
| Error | `error` | `#FFB4AB` | `error` |

### Light Theme (Cream `#FFF9EC` + Toasted Brown `#81502F`)

| Role | Token (`ZeltonTheme.colors`) | Hex |
|---|---|---|
| Background | `backgroundPrimary` | `#FFF9EC` |
| Background | `backgroundPrimary` | `#F8F7F4` |
| Secondary Background | `backgroundSecondary` | `#F1EFEA` |
| Card Surface | `surfaceCard` | `#FFFFFF` |
| Elevated Surface | `surfaceElevated` | `#E9E6DF` |
| Primary Accent | `primaryAccent` | `#9A6300` (`onPrimaryAccent` `#FFFFFF`) |
| Secondary Accent | `secondaryAccent` | `#7A4E00` |
| Primary Text | `textPrimary` | `#14151B` |
| Secondary Text | `textSecondary` | `#4A4D5E` |
| Muted Text | `textMuted` | `#66697B` |
| Border | `border` | `#D9D5CC` |
| Success | `success` | `#0E7C5B` |
| Warning | `warning` | `#9A5B00` |
| Error | `error` | `#C42B3E` |

### Content Color Safety

`ZeltonExtendedColors.contentColorFor(backgroundColor)` resolves dark ink (`#14151B`) on light surfaces and light ink (`#F5F5FA`) on dark surfaces. `ZeltonCard`, `ZeltonSurfaceCard`, `ZeltonSnackbar`, `ZeltonFilePicker`, `OfflineModeBanner`, `ZeltonLoadingIndicator`, and `ZeltonErrorBanner` all bind explicit `contentColor` so text and icons never lose contrast inside nested surfaces.

### Theme Entry Points

- `ZeltonTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit)`
- `ZeltonTheme(themeMode: ZeltonThemeMode, content: @Composable () -> Unit)` where `ZeltonThemeMode` is `DARK`, `LIGHT`, or `SYSTEM`.

## 3. Typography (`ZeltonTypography`)

| Style | Size | Line Height | Weight | Notes |
|---|---|---|---|---|
| `displayLarge` | 32sp | 40sp | Bold | Hero titles |
| `headlineLarge` | 26sp | 32sp | Bold | Screen display headers |
| `headlineMedium` | 26sp | 32sp | SemiBold | Top-level section headers |
| `headlineSmall` | 22sp | 28sp | SemiBold | Sub-headers |
| `titleLarge` | 22sp | 28sp | SemiBold | Brand wordmark & sheet headers |
| `titleMedium` | 18sp | 24sp | SemiBold | Card & dialog titles |
| `titleSmall` | 16sp | 22sp | SemiBold | Tool row titles |
| `bodyLarge` | 16sp | 24sp | Normal | Primary body copy |
| `bodyMedium` | 14sp | 20sp | Normal | Descriptions & secondary copy |
| `bodySmall` | 12sp | 16sp | Normal | Captions & helper notes |
| `labelLarge` | 13sp | 18sp | SemiBold | Buttons & chips |
| `labelMedium` | 11sp | 16sp | Medium | Badges & nav labels |
| `labelSmall` | 11sp | 14sp | Medium (Monospace) | File metadata, error coordinates, slider values |
| `ZeltonMonoStyle` | 13sp | 19sp | Medium (Monospace) | Code/JSON/CSV editors & output |

## 4. Spacing (`ZeltonSpacing`) & Shapes (`ZeltonTheme.shapes`)

### 4dp Spacing Scale (`com.zelton.designsystem.dimensions.ZeltonSpacing` / `ZeltonTheme.spacing`)

- `xs` / `dp4` = `4.dp`
- `sm` / `dp8` = `8.dp`
- `md` / `dp12` = `12.dp`
- `lg` / `dp16` = `16.dp`
- `xl` / `dp20` = `20.dp`
- `xxl` / `dp24` = `24.dp`
- `xxxl` / `dp32` = `32.dp`
- `huge` / `dp40` = `40.dp`
- `massive` / `dp48` = `48.dp`
- `minTouchTarget` = `48.dp`, `borderWidth` = `1.dp`

### Corner Shapes (`com.zelton.designsystem.shapes.ZeltonShapeTokens` / `ZeltonTheme.shapes`)

- `small` = `10.dp` (chips, icon containers, text buttons)
- `input` = `14.dp` (search bars, buttons, compact tool rows, snackbars, banners)
- `card` = `18.dp` (cards, tool cards, pill cards)
- `large` = `22.dp` (feature banners, sheets)
- `dialog` = `24.dp` (modal dialogs)
- `pill` = `CircleShape` (status badges)

## 5. Component Contracts

| Component | File | Purpose |
|---|---|---|
| `ZeltonBeeLogoMark`, `ZeltonWordmark`, `ZeltonLogoMark` | `ZeltonBeeLogo.kt` | Geometric hexagonal honeybee emblem and crisp `ZELTON` lockup (`ZeltonLogoMark` preserved for backwards compatibility). |
| `ZeltonCard`, `ZeltonSurfaceCard` | `ZeltonCard.kt` | Bordered surface cards with automatic dark-on-light / light-on-dark `contentColor`. |
| `ZeltonPrimaryButton`, `ZeltonSecondaryButton`, `ZeltonOutlinedButton`, `ZeltonTextButton` | `ZeltonButton.kt` | 48dp min-height accessible button hierarchy; primary uses Honey-Gold fill. |
| `ZeltonSearchBar` | `ZeltonSearchBar.kt` | Single-line search field with `14.dp` radius, Honey-Gold focus border, and accessible clear button. |
| `ZeltonToolCard`, `ZeltonToolCompactRow`, `ZeltonToolPillCard` | `ZeltonToolCard.kt` | Tool discovery cards for Explore grids, Home lists, routing sheets, and carousels. |
| `ZeltonCategoryChip` | `ZeltonCategoryChip.kt` | Category/filter chip with optional count, category stroke icon, and Honey-Gold selected fill. |
| `ZeltonCategoryIcon`, `zeltonCategoryIconFor` | `ZeltonCategoryIcon.kt` | Consistent `Icons.Outlined.*` stroke icons mapped to all 9 category IDs (`image`, `pdf`, `developer`, `text`, `data`, `audio`, `video`, `utilities`, `files`). |
| `ZeltonBottomBar`, `ZeltonNavigationRail`, `ZeltonTopBar` | `ZeltonBottomBar.kt` | Adaptive navigation chrome (bottom bar on phones, navigation rail on `>=600.dp`) and consistent top bar. |
| `ZeltonConfirmDialog`, `ZeltonContentDialog` | `ZeltonDialog.kt` | `24.dp` rounded dialogs for destructive/standard confirmations and scrollable modal content. |
| `ZeltonSlider` | `ZeltonSlider.kt` | Step-snapping parameter slider with deterministic numeric/unit formatting and `stateDescription` semantics. |
| `ZeltonFilePicker` | `ZeltonFilePicker.kt` | File selection card with Honey-Gold CTA, empty hint, and reorder/remove controls. |
| `ZeltonEmptyState` | `ZeltonEmptyState.kt` | Centered empty state with circular icon badge and optional action. |
| `ZeltonLoadingIndicator`, `ZeltonLoadingState` | `ZeltonLoadingState.kt` | Inline progress banner and full loading card with Honey-Gold progress indicator. |
| `ZeltonSnackbarHost`, `ZeltonSnackbar` | `ZeltonSnackbar.kt` | Elevated bordered snackbars with semantic error styling and Honey-Gold actions. |
| `LocalStatusBadge`, `OfflineModeBanner`, `ZeltonErrorBanner` | `ZeltonStatusComponents.kt` | On-device/network badge, offline mode warning banner, and line/column error diagnostic banner. |

## 6. Iconography & Launcher Identity

- **Adaptive Launcher Icon** (`app/src/main/res/drawable/ic_launcher_background.xml`, `ic_launcher_foreground.xml`, `mipmap-anydpi-v26/ic_launcher.xml`, `ic_launcher_round.xml`): renders the hexagonal cell + geometric honeybee mark in `#F5B82E` / `#FFCA3A` on an `#09090D` obsidian background inside the `66x66` safe zone.
- **Category Icons**: outlined Material vector stroke icons (`Image`, `PictureAsPdf`, `Code`, `TextSnippet`, `TableChart`, `GraphicEq`, `Videocam`, `Build`, `FolderZip`) keep uniform visual weight across home category tiles, filter chips, and tool cards.
