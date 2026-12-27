# Chimera — AGENTS.md

## Build & Verify

```powershell
# Full build
./gradlew build

# Lint-only failures (AGP 9.3.0 treats LocalContextGetResourceValueCall as error)
# Fix: extract context.getString(...) to composable-scoped val with stringResource(...)

# JVM unit tests (testBuildType is benchmark)
./gradlew :app:testBenchmarkUnitTest

# Static quality gates (existing findings are tracked in config/detekt/baseline.xml)
./gradlew :app:detekt
./gradlew :app:lintDebug

# Build debug APK (outputs to app/build/outputs/apk/debug/)
./gradlew :app:assembleDebug

# Build and install directly via adb
./gradlew :app:installDebug

# Compile the Android processing benchmarks
./gradlew :app:compileBenchmarkAndroidTestKotlin

# Run Android image correctness tests on a connected device
./gradlew :integrationtest:connectedDebugAndroidTest

# Refresh AboutLibraries metadata and the dependency lists in both READMEs
./gradlew :app:updateReadmeWithLicenses
```

- `compileSdk` = 37.2, `targetSdk` = 36, `minSdk` = 29, `applicationId` = `com.rerokutosei.chimera`
- Java/Kotlin toolchain = 21 (`sourceCompatibility`/`targetCompatibility` = `VERSION_21`)
- `versionName` comes from the `appVerName` Gradle property (`-PappVerName=...`); an optional leading `v` is normalized away and `versionCode` is derived from the semantic version. Dev build type appends `.dev` / `-dev` suffix.
- AGP = 9.5.3, Gradle Wrapper = 9.9.4, Kotlin = 2.5.0, Compose BOM = 2026.12.00
- Release builds fall back to debug signing when no release keystore is available; distributable builds should provide `KEYSTORE_PATH`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, and `KEY_PASSWORD`.
- JVM tests use JUnit 4 under `app/src/test`; fixed synthetic Bitmap benchmarks use AndroidX Benchmark under `app/src/androidTest` with the non-debug `benchmark` build type.
- License metadata is updated explicitly with `:app:updateReadmeWithLicenses`; ordinary builds and tests must not rewrite tracked documentation.
- Detekt uses `config/detekt/baseline.xml` for reviewed historical findings and `maxIssues: 0` to reject new findings. Update the baseline only as an explicit, reviewed maintenance change.
- Baseline Profile generation and StartupBenchmark measurements require a connected device. On WSL2, run them from the Windows checkout whose `local.properties` points to the Windows Android SDK.
- Kotlin serialization plugin (`kotlin("plugin.serialization")`) already applied; Navigation `2.10.0` supports `@Serializable` route types via `toRoute<>()`
- HorizontalPager from `androidx.compose.foundation.pager` available (no extra dependency needed)

## Architecture

- **Single Activity** (`MainActivity`) → Jetpack Compose, no Fragments
- **No Services, no BroadcastReceivers** (except per-user request)
- **Adaptive Layout**: On large screens / tablets (width ≥ 840dp), `MainScreen` switches to a dual-pane workstation with an `AppNavigationRail` on the left and a live `WorkstationCanvas` with embedded settings on the right. On compact screens (< 840dp), it renders a single-column layout with a floating capsule navigation bar (`FloatingModeNavigationBar`).
- Gradle modules: `:app`, `:baselineprofile` (Macrobenchmark and baseline profile generator), `:integrationtest` (device-side correctness tests), and four library modules under `t8rin/` (fancy-slider, embedded-picker-core, embedded-picker-library, image-reorder-carousel)
- Navigation: type-safe via `@Serializable sealed class Route` in `ui/navigation/Route.kt` — routes: `Main`, `Settings`, `ImageViewer(...)`, `Mosaic`
- State: `ViewModel` + `MutableStateFlow` + DataStore Preferences; no Room, no network
- Five ViewModels: `MainViewModel`, `SettingsViewModel`, `StitchViewModel` (stitch orchestration), `ImageViewerViewModel` (viewer and cut-save orchestration), `MosaicViewModel` (non-destructive mosaic editing, undo/redo snapshots, and export)
- App theme: `AppTheme` with `shouldUseDarkTheme()` composable in `ui/theme/Theme.kt`
- Compose `Flow`/`StateFlow` values are collected with `collectAsStateWithLifecycle()`; `lifecycle-runtime-compose` is an explicit dependency

## Stitch & Cut Engine

- `ImageStitcher` (`utils/stitch/`) is the entry point — `StitchViewModel` calls its `stitchImages()` / `stitchOverlay()`.
- Layering: `ImageStitcher` → `KotlinStitchingEngine` → a `StitchingStrategy` selected by a private engine helper (`DirectStitchingStrategy` / `OverlayStitchingStrategy`, both extend `BaseStitchingStrategy`).
- `StitchResult` is a sealed class: `BitmapResult(bitmap)` / `ErrorResult(failure: StitchFailure)`.
- Domain failures are separated into `StitchFailure`, `CutFailure`, and `SaveFailure` under `domain/error/`; UI code maps them to localized strings.
- `StitchingOptions` (defined in `strategy/StitchingStrategy.kt`) carries spacing, spacing color, overlay settings, width scale, orientation, output format, high-memory-limit flag, and multithreading flag.
- `ImageStitcher` owns one `BitmapLoader` and reuses a `KotlinStitchingEngine`; the loader is injected into the engine so bitmap tracking and recycling stay coherent.
- `StitchViewModel` is the sole owner of the stitched result Bitmap; viewer UI borrows it and must not recycle it.
- The abandoned C++/Kotlin dual-engine abstractions are fully removed: there is no `StitchingEngine` interface or `StitcherFactory`.
- Settings needed by strategies are read through suspend flows in `ImageStitcher` and passed in `StitchingOptions`; strategies and `MemoryLimitCalculator` must not use `runBlocking` for DataStore access.
- Cut/Split Mode uses `SplitConfig(rows, cols)` with independent `1..20` sliders, `‹ / ›` step buttons, up to `20 × 20` slices, a warning highlight above 20 slices, and a confirmation dialog before saving more than 20 slices. `SplitSettingsCard` holds only the two axis sliders; `SplitGridPreviewCard` sits as a standalone card directly below it (above the Clear/Add/Split buttons when images are selected, and still visible when empty), thinning divider strokes when `max(rows, cols) > 10`.

## Package Layout

```
data/local/       — DataStore-based managers: StitchSettingsManager, ImageSettingsManager,
                    MosaicSettingsManager, UserPreferencesManager
data/model/       — enums/data classes: SplitConfig, AppColorScheme, PredefinedColorSchemes,
                    ThemeMode, ImageInfo, ImageListDirectionMode, MosaicModels
data/repository/  — ThemeRepository, ImageRepository
domain/error/     — DomainFailures (StitchFailure, CutFailure, SaveFailure)
domain/usecase/   — SaveSplitImagesUseCase
ui/main/          — MainScreen, MainViewModel, WorkstationCanvas, AppNavigationRail,
                    FloatingModeNavigationBar, MainContentSections, MainSelectionCallbacks,
                    ParameterSettingsCard, SplitSettingsCard, BottomActionButtons, TopAppBar,
                    CustomSegmentedButton, ImagePickerButton, EmbeddedPickerDialog,
                    EstimatedResolutionCard, WelcomeDialog, ErrorDialog
ui/settings/      — SettingsScreen, SettingsViewModel, ImageOutputSettings, DisplaySettings,
                    PerformanceSettings, FilePickerSettings, OtherSettings, About,
                    OpenSourceLicenses, PrivacyPolicy, ComButton, SettingsComponents
ui/viewer/        — ImageViewerScreen, ImageViewerViewModel, ImageResultPreviewer,
                    AdaptiveDisplay, PreviewSource
ui/theme/         — Theme (AppTheme, shouldUseDarkTheme), Type, CustomColorPickerDialog,
                    SpacingColorPickerDialog, ColorSchemePreview
ui/navigation/    — NavGraph, Route
ui/mosaic/        — MosaicScreen, MosaicViewModel, MosaicCanvas, MosaicControls,
                    MosaicNavigator, MosaicTabPickerContent
ui/stitch/        — StitchViewModel (drives ImageStitcher)
utils/mosaic/     — MosaicAlgorithms, MosaicRenderer, MosaicImageLoader, MosaicOperationSync
utils/stitch/     — ImageStitcher, StitchResult, StitchOrientation
utils/stitch/engine/  — KotlinStitchingEngine
utils/stitch/layout/  — StitchLayoutCalculator (pure Kotlin layout and output-format validation)
utils/stitch/strategy/— StitchingStrategy + StitchingOptions, BaseStitchingStrategy,
                        DirectStitchingStrategy, OverlayStitchingStrategy
utils/image/      — BitmapLoader, ImageSaver, ImageSharer, ImageSplitter, EstimateResolution,
                    ResolutionMemoryRisk
utils/performance/— ProcessingPerformance stage timing and Trace sections
utils/color/      — ColorUtils
utils/common/     — LogManager, MemoryLimitCalculator, OwnedResource, ToastUtil, LinkTextUtil
```

## Conventions

- String resources must be added to both `values/strings.xml` (English) and `values-zh-rCN/strings.xml` (Simplified Chinese)
- English and Simplified Chinese are the only maintained app languages; do not add Traditional Chinese, Japanese, Spanish, or other locale resource directories
- `CustomSegmentedButtonRow` in `ui/main/CustomSegmentedButton.kt` is reused for mode/grid selection
- ParameterSettingsCard is hidden in cut mode; its state auto-preserves when switching back to stitch mode
- `PreviewSource.FromBitmapWithGrid(bitmap, cols, rows)` for cut grid preview
- Cut preview (both `ImageViewerScreen` and `WorkstationCanvas`) uses `HorizontalPager` with 3-page LRU caching (`[page-1, page, page+1]`); recycle evicted bitmaps through `BitmapLoader`
- Cut save actions are partitioned into **"Save Current Slices"** (`saveCurrentCutImage`) and **"Save All Images"** (`saveAllCutImages`)
- Cut-save decoding belongs on `Dispatchers.IO`; bitmap splitting belongs on `Dispatchers.Default`
- Cut saving is driven by `ImageViewerViewModel` through `SaveSplitImagesUseCase`; process and recycle one generated piece at a time.
- `ImageSaver.saveToGallery()` returns `ImageSaveResult`; do not reintroduce callback-based save APIs.
- Embedded Picker permission decisions must use `MediaAccessPermissions`: Android 12L and below use `READ_EXTERNAL_STORAGE`, Android 13 uses `READ_MEDIA_IMAGES`, and Android 14+ accepts either full access or `READ_MEDIA_VISUAL_USER_SELECTED` partial access.
- Embedded Picker remains available on every supported Android version; do not hide or disable it solely because the system Photo Picker is available.
- Performance changes must be supported by the fixed benchmark datasets and documented in `docs/Performance_Baseline.md`.
- Estimated result memory uses a conservative ARGB_8888 calculation; `ResolutionMemoryRisk` marks results at or above 512 MiB as `Risky`.
- `Risky` changes the estimated-resolution capsule to the theme error color and adds an accessibility state description, but must not disable stitching; only `Invalid` blocks the start action.
- Spacing fill color stored as hex string (e.g. `"#FF000000"`) in DataStore
- StitchSettingsManager uses generic `getPref<T>()` / `setPref<T>()` helpers for DataStore access
- Use `LogManager.debug(tag) { ... }` for interpolated messages in loops or other hot paths

## Commit Convention

- All commits must follow Conventional Commits: `<type>(<optional-scope>): <description>`.
- Allowed types are `feat`, `fix`, `perf`, `refactor`, `docs`, `test`, `build`, `ci`, `chore`, `style`, and `revert`.
- Use a scope whenever it clarifies classification, especially `deps`, `release`, `lint`, `build`, `ci`, `docs`, and `test`.
- Reserve unscoped `fix:` for product defects. Internal corrections must use an explicit scope such as `fix(lint):`, `fix(build):`, or `fix(ci):` so release notes classify them as maintenance.
- Dependency updates use `fix(deps):` or `chore(deps):`; version-release commits use `chore(release):`.
- Keep the subject concise, imperative, and without a trailing period. Use the body to explain motivation, constraints, or non-obvious tradeoffs.
- Mark breaking changes with `!` after the type/scope and include a `BREAKING CHANGE:` footer.
- Codex-assisted commits must include `Co-Authored-By: Codex <noreply@openai.com>`.

## DataStore Keys (StitchSettingsManager)

| Key | Type | Default | Note |
|-----|------|---------|------|
| stitch_mode | String | DIRECT_VERTICAL | |
| width_scale | String | MIN_WIDTH | |
| overlay_area | Int | 10 | |
| overlay_mode | String | DISABLED | |
| image_spacing | Int | 0 | |
| image_spacing_color | String | #FF000000 | |
| cut_rows / cut_cols | Int | 1 / 4 | Current `SplitConfig` dimensions (`1..20` each, warns above 20 total slices) |
| cut_preset | String | — | Legacy CutPreset id (`grid_4`, `grid_9`, `x_3`, `x_4`), read only when migrating old settings |
| cut_grid | Int | — | Legacy 2/3 grid size, read only when migrating old settings |
| multi_thread_enabled | Boolean | false | |

## DataStore Keys (ImageSettingsManager)

| Key | Type | Note |
|-----|------|------|
| output_image_format | Int | 0: PNG, 1: JPEG, 2: WEBP |
| output_image_quality | Int | 0–100 |
| auto_clear_images | Boolean | |
| use_saf_picker | Boolean | use Storage Access Framework picker |
| use_embedded_picker | Boolean | use embedded-picker library |
| slider_thumb_shape | Int | FancySlider thumb shape |
| image_list_direction | Int | image list direction mode |

Other managers: `UserPreferencesManager` (`first_launch`), `MosaicSettingsManager` (`mosaic_settings`).

## Mosaic Editor

- Entry points: 3rd item in `AppNavigationRail` / `FloatingModeNavigationBar`, `打码` shortcut button in `ImageViewerScreen` & `WorkstationCanvas` (borrowing `StitchViewModel` bitmap via `LocalMosaicNavigator` without recycling), and single-image `ACTION_SEND` / `ACTION_EDIT` intent-filters on `MainActivity` (via `LocalIncomingMosaicRequest`).
- Keep `MainScreen`, `WorkstationCanvas`, `ImageViewerScreen`, and `AppNavGraph` function signatures unchanged unless explicitly updating `config/detekt/baseline.xml`.
- Operations use normalized `[0..1]` coordinates so 2048px preview matches full-resolution export; `MosaicViewModel` keeps `undoStack` / `redoStack` snapshots for exact undo/redo across move, resize, effect change, delete, and Low-Poly reshuffle.
- Highlight rendering uses a unified single-pass backdrop layer separated from the redaction brush layer: `RectOp(HIGHLIGHT)` and `BrushOp(HIGHLIGHT)` paint onto `highlightMaskLayer`, `EraseBrushOp(target = EraseTarget.HIGHLIGHT)` clears excess bright areas back to dim/blur, and the mask punches out the unified backdrop once with `DST_OUT`. `EraseBrushOp(target = EraseTarget.REDACTION)` affects only normal `BrushOp` strokes. Changing highlight mode or dim alpha syncs all existing highlight ops.
- Debug builds include an isolated Demo Mode (`app/src/debug/java/com/rerokutosei/chimera/demo/DemoModeLoader.kt`, with no-op stubs in `src/release/` and `src/benchmark/`), triggered via `--ez demo true` and `--es demo_scene stitch|split|mosaic|settings` (plus `--ei demo_count`, `--ez demo_auto_run`). Demo wallpapers live only under `app/src/debug/assets/demo/` and are excluded from release APKs and GPL-3.0.
- `MosaicAlgorithms` contains pure Kotlin pixel mosaic, StackBlur, median border color sampling, and Bowyer-Watson Delaunay Low-Poly (JVM unit tested in `MosaicAlgorithmsTest`).
- `ImageSharer` adds `FLAG_ACTIVITY_NEW_TASK` when invoked with a non-`Activity` context.

## Dark Mode

- Do NOT call `isSystemInDarkTheme()` directly for color adjustments in settings UI
- Use `shouldUseDarkTheme()` composable from `ui/theme/Theme.kt` (honors user's ThemeMode: AUTO/DARK/LIGHT)
- Or derive `isDark` via `when (uiState.themeMode) { ... }` pattern (see `DisplaySettings.kt:216-219`)
- `ColorUtils.adjustColorForDarkTheme(color)` lowers brightness; black is exempted

## Lint and Detekt

- AGP 9.3.0 treats `LocalContextGetResourceValueCall` as error
- Fix pattern: extract string to composable-scoped `val` with `stringResource(R.string.xxx)` before using in non-composable lambdas
- Lint and detekt are independent CI jobs; passing one does not imply that the other ran.
- Do not regenerate `config/detekt/baseline.xml` in CI. Generate it explicitly with `./gradlew :app:detektBaseline` only after reviewing which historical findings should remain deferred.
