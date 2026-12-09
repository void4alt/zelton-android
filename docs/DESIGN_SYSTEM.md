# Zelton Design System (Obsidian + Honey-Gold)

The `:designsystem` module implements the **Zelton Bee Obsidian + Honey-Gold** visual language across Jetpack Compose and Material 3. It is dark-first, WCAG-accessible in both Dark and Light themes, and isolates UI tokens and components from `:domain` and `:feature:*` modules.

## 1. Package Layout

```text
designsystem/src/main/kotlin/com/zelton/designsystem/
├── color/ZeltonColors.kt
├── typography/ZeltonTypography.kt
├── dimensions/ZeltonSpacing.kt
├── shapes/ZeltonShapes.kt
├── theme/Theme.kt
└── components/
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

### Dark Theme (Obsidian + Honey-Gold, Default)

| Role | Token (`ZeltonTheme.colors`) | Hex | Material 3 Role |
|---|---|---|---|
| Background | `backgroundPrimary` | `#09090D` | `background` / `surfaceContainerLowest` |
| Secondary Background | `backgroundSecondary` | `#101116` | `surfaceContainerLow` |
| Card Surface | `surfaceCard` | `#151720` | `surface` / `surfaceContainer` |
| Elevated Surface | `surfaceElevated` / `cardElevated` | `#1B1E29` | `surfaceVariant` / `surfaceContainerHigh` |
| Highest Surface | `ZeltonPalette.ObsidianHighest` | `#222634` | `surfaceContainerHighest` |
| Primary Accent | `primaryAccent` / `honeyBrand` | `#F5B82E` | `primary` |
| On Primary Accent | `onPrimaryAccent` | `#141108` | `onPrimary` |
| Secondary Accent | `secondaryAccent` | `#FFCA3A` | `secondary` |
| Primary Text | `textPrimary` | `#F5F5FA` | `onBackground` / `onSurface` |
| Secondary Text | `textSecondary` | `#A1A3B4` | `onSurfaceVariant` |
| Muted Text | `textMuted` | `#717486` | — |
| Border | `border` | `#292C39` | `outline` |
| Subtle Border | `borderSubtle` | `#1E212C` | `outlineVariant` |
| Success | `success` | `#42C99A` | `tertiary` |
| Warning | `warning` | `#F0B75A` | — |
| Error | `error` | `#F16C79` | `error` |

### Light Theme (WCAG-AA Accessible Ivory + Burnished Amber)

| Role | Token (`ZeltonTheme.colors`) | Hex |
|---|---|---|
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
