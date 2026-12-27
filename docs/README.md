<div align="center">
<img src="images/chimera.svg" alt="logo" width="150">
</div>

<p align="center">
  <img alt="Release" src="https://img.shields.io/github/v/release/ReRokutosei/Chimera?color=FF6598&include_prereleases&logo=github&style=for-the-badge&labelColor=FF6598" />
  <img alt="Downloads" src="https://img.shields.io/github/downloads/ReRokutosei/Chimera/total?color=FF6598&style=for-the-badge&logo=github&labelColor=FF6598" />
  <br>
  <img alt="GPLv3" src="https://img.shields.io/badge/License-GPL%20v3-238636?style=for-the-badge&logo=gnu&logoColor=white&labelColor=238636&color=238636" />
  <img alt="Android 10+" src="https://img.shields.io/badge/Android-10%2B-3DDC84?style=for-the-badge&logo=android&logoColor=white&labelColor=3DDC84&color=3DDC84" />
  <br>
  <img alt="Kotlin" src="https://img.shields.io/badge/Kotlin-CD15ED?logo=kotlin&logoColor=white&style=for-the-badge" />
  <img alt="Material You" src="https://custom-icon-badges.demolab.com/badge/material%20you-6200EE?style=for-the-badge&logoColor=white&logo=material-you" />
  <br>
  <img alt="Jetpack Compose" src="https://img.shields.io/badge/Jetpack%20Compose-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white" />
  <img alt="DeepWiki" src="https://img.shields.io/badge/ASK%20DEEPWIKI-0D7FC0?style=for-the-badge" />
</p>

<p align="center"><strong>English | <a href="README_CN.md">简体中文</a></strong></p>

## Overview

Chimera is an Android app for stitching, splitting, and redacting (mosaic/blur) images, built with Kotlin and Jetpack Compose for Android 10 and later.

All decoding, stitching, cutting, and saving happen locally on your device. Chimera does not request the `INTERNET` permission and never uploads your images.

> [!TIP]
> If you need the desktop version, please go to the [ChimeraWeb](https://github.com/ReRokutosei/ChimeraWeb).

## UI Preview

### Mobile

<div align="center">
  <img src="../fastlane/metadata/android/en-US/images/phoneScreenshots/phone_01.webp" alt="Stitch mode" width="24%">
  <img src="../fastlane/metadata/android/en-US/images/phoneScreenshots/phone_02.webp" alt="Split mode" width="24%">
  <img src="../fastlane/metadata/android/en-US/images/phoneScreenshots/phone_07.webp" alt="Mosaic editor" width="24%">
  <img src="../fastlane/metadata/android/en-US/images/phoneScreenshots/phone_03.webp" alt="Settings" width="24%">
</div>

### Tablet

<div align="center">
  <img src="../fastlane/metadata/android/en-US/images/sevenInchScreenshots/en_tab01.webp" alt="Tablet Stitch">
  <br>
  <img src="../fastlane/metadata/android/en-US/images/sevenInchScreenshots/en_tab02.webp" alt="Tablet Split">
  <br>
  <img src="../fastlane/metadata/android/en-US/images/sevenInchScreenshots/en_tab04.webp" alt="Tablet Mosaic">
  <br>
  <img src="../fastlane/metadata/android/en-US/images/sevenInchScreenshots/en_tab03.webp" alt="Tablet Settings">
</div>

## Features

### Image access

<div align="center">
  <img src="../fastlane/metadata/android/en-US/images/phoneScreenshots/phone_05.webp" alt="Photo Picker" width="32%">
  <img src="../fastlane/metadata/android/en-US/images/phoneScreenshots/phone_04.webp" alt="SAF" width="32%">
  <img src="../fastlane/metadata/android/en-US/images/phoneScreenshots/phone_06.webp" alt="Embedded Picker" width="32%">
</div>

Three selectors are provided:

- **System Photo Picker**: Grants access only to selected images without requiring storage permissions.
- **Storage Access Framework (SAF)**: Selects image files through the system file picker.
- **Embedded Picker**: Built with components from ImageToolbox, supporting album browsing and search. Requires media read permission (on Android 14+, partial access shows only the photos you grant).

### Stitching, splitting, and mosaic

- Direct vertical or horizontal stitching with configurable spacing and fill color.
- Original, minimum-alignment, and maximum-alignment scaling modes.
- Overlay mode for keeping a configurable trailing section of each subsequent image (useful for stitching subtitle screenshots).
- Drag-and-drop reordering of selected images.
- Custom row/column splitting (`1..20 × 1..20`) with a warning above 20 slices, preview pager, and single/batch saving.
- Built-in non-destructive **Mosaic Editor** (pixel mosaic, StackBlur, solid color with automatic border sampling, Low-Poly Delaunay, spotlight/highlight dim mode, undo/redo, and direct `ACTION_SEND` / `ACTION_EDIT` entry).

### Display and output

- Adaptive layout for phones and tablets.
- Light, dark, and system-default themes.
- Material You dynamic color on Android 12+.
- JPEG, PNG, and WebP output (quality setting applies to JPEG and WebP).
- Optional multithreaded decoding and scaling.

## Performance

### Multithreaded stitching

Median runtime on fixed synthetic datasets (Pixel 9 Pro AVD, Android 15 x86_64, ART `speed`):

| Scenario | Sequential | Multithreaded | Change |
| --- | ---: | ---: | ---: |
| Direct horizontal (10 × 720×480, min align) | 78.47 ms | 46.28 ms | **-41.0%** |
| Direct vertical (50 × 320×180, max align) | 83.53 ms | 51.45 ms | **-38.4%** |
| Overlay vertical (10 × 720×480, min align) | 54.99 ms | 32.47 ms | **-41.0%** |

### Baseline Profile

Physical device medians (8 iterations per case, excluding the first-launch agreement countdown):

| Device | Cold startup (Uncompiled → Profile) | Settings flow (Uncompiled → Profile) |
| --- | ---: | ---: |
| Xiaomi 25113PN0EC (Android 16) | 203.1 ms → 162.3 ms (**-20.0%**) | 2,079.6 ms → 2,032.3 ms (-2.3%) |
| Samsung SM-T733 (Android 14) | 704.2 ms → 678.9 ms (**-3.6%**) | 3,913.7 ms → 3,782.8 ms (-3.3%) |

See [Image Processing Performance Baseline](Performance_Baseline.md) for full datasets, stage timings, and test commands.

## Debug Demo Mode & Sample Assets

Debug builds include a standalone demo mode under `app/src/debug/` (excluded from release APKs):

```bash
# Stitch (default 4 images; add --ez demo_auto_run true to open the stitched result directly)
adb shell am start -n com.rerokutosei.chimera.dev/com.rerokutosei.chimera.MainActivity --ez demo true --es demo_scene stitch --ei demo_count 4

# Split / Mosaic / Settings
adb shell am start -n com.rerokutosei.chimera.dev/com.rerokutosei.chimera.MainActivity --ez demo true --es demo_scene split
adb shell am start -n com.rerokutosei.chimera.dev/com.rerokutosei.chimera.MainActivity --ez demo true --es demo_scene mosaic
adb shell am start -n com.rerokutosei.chimera.dev/com.rerokutosei.chimera.MainActivity --ez demo true --es demo_scene settings
```

Demo images and screenshots use official *Honkai: Star Rail* wallpapers available via the MiYouShe app (`工具箱 → 游戏壁纸`). They live exclusively under `app/src/debug/assets/demo/` and are excluded from release APKs and the GPL-3.0 license. © miHoYo. All rights reserved.

## Technical limits

### Output dimensions

- JPEG: maximum 65,535 pixels per side.
- WebP: maximum 16,383 pixels per side.
- PNG: no format-specific dimension cap, limited only by Android Bitmap limits and available memory.

Output format does not affect memory usage during decoding or stitching.

### Memory

Uncompressed bitmaps take roughly 2–4 bytes per pixel in memory (covering source images, scaled copies, previews, and the output canvas), which is much larger than the saved file size.

If stitching fails due to low memory, reduce the number or resolution of input images. The "High Memory Limit" option relaxes Chimera's built-in preflight check, which allows larger outputs but increases the chance of OOM crashes.

### Photo Picker ordering

Android's Photo Picker may return images out of selection order ([known Android bug](https://issuetracker.google.com/issues/264215151)). Use the Embedded Picker, SAF, or reorder images manually if order matters.

## Build and verification

[![FOSSA Status](https://app.fossa.com/api/projects/git%2Bgithub.com%2FReRokutosei%2FChimera.svg?type=shield)](https://app.fossa.com/projects/git%2Bgithub.com%2FReRokutosei%2FChimera?ref=badge_shield)

Requirements:

- JDK 21
- Android SDK Platform 37
- The repository's Gradle Wrapper

```bash
git clone --depth 1 https://github.com/ReRokutosei/Chimera.git
cd Chimera
./gradlew :app:testBenchmarkUnitTest
./gradlew :app:detekt
./gradlew :app:lintDebug
./gradlew :app:assembleDebug
# Or build and install directly to a connected device:
./gradlew :app:installDebug
```

Outputs follow the standard AGP layout: `app/build/outputs/apk/<buildType>/app-<buildType>.apk`.

Release builds use the debug signing key when no release keystore is configured. For distributable builds, provide `KEYSTORE_PATH`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, and `KEY_PASSWORD` through environment variables or user-level Gradle properties, then run `./gradlew :app:assembleRelease`.

## Privacy, warranty, and license

- [Privacy Policy](PrivacyPolicy_EN.md)
- [Disclaimer](Disclaimer_EN.md)
- [GNU General Public License v3.0](../LICENSE)

<p align="center">
  <a href="https://app.fossa.com/projects/git%2Bgithub.com%2FReRokutosei%2FChimera?ref=badge_large">
    <img src="https://app.fossa.com/api/projects/git%2Bgithub.com%2FReRokutosei%2FChimera.svg?type=large" alt="FOSSA Status" />
  </a>
</p>

## Credits

- Components derived from [ImageToolbox](https://github.com/T8RIN/ImageToolbox): Embedded Picker, Fancy Slider, and Image Reorder Carousel.
- Application icon designed by [Freepik](https://www.freepik.com/icon/animal_13228011).
- Sample screenshots and background assets feature *Bocchi the Rock!*, whose rights belong to their respective owners.

## Dependencies

<details>
<summary><strong>Click Here to View</strong></summary>

- [AboutLibraries Core Library](https://github.com/mikepenz/AboutLibraries) 15.3.0 | Under Apache License 2.0
- [Accompanist Drawable Painter library](https://github.com/google/accompanist/) 0.32.0 | Under Apache License 2.0
- [Activity](https://developer.android.com/jetpack/androidx/releases/activity#1.13.1) 1.13.1 | Under Apache License 2.0
- [Activity Compose](https://developer.android.com/jetpack/androidx/releases/activity#1.13.1) 1.13.1 | Under Apache License 2.0
- [Activity Kotlin Extensions](https://developer.android.com/jetpack/androidx/releases/activity#1.13.1) 1.13.1 | Under Apache License 2.0
- [Android App Startup Runtime](https://developer.android.com/jetpack/androidx/releases/startup#1.1.1) 1.1.1 | Under Apache License 2.0
- [Android Arch-Common](https://developer.android.com/jetpack/androidx/releases/arch-core#2.2.0) 2.2.0 | Under Apache License 2.0
- [Android Arch-Runtime](https://developer.android.com/jetpack/androidx/releases/arch-core#2.2.0) 2.2.0 | Under Apache License 2.0
- [Android Graphics Path](https://developer.android.com/jetpack/androidx/releases/graphics#1.1.0) 1.1.0 | Under Apache License 2.0
- [Android Resource Inspection - Annotations](https://developer.android.com/jetpack/androidx/releases/resourceinspection#1.0.1) 1.0.1 | Under Apache License 2.0
- [AndroidX Autofill](https://developer.android.com/jetpack/androidx) 1.0.0 | Under Apache License 2.0
- [AndroidX Futures](https://developer.android.com/topic/libraries/architecture/index.html) 1.1.0 | Under Apache License 2.0
- [AndroidX Test Library](https://developer.android.com/testing) 1.0.1 | Under Apache License 2.0
- [AndroidX Test Library](https://developer.android.com/testing) 1.6.1 | Under Apache License 2.0
- [AndroidX Widget ViewPager2](https://developer.android.com/jetpack/androidx) 1.0.0 | Under Apache License 2.0
- [androidx.core:core-viewtree](https://developer.android.com/jetpack/androidx/releases/core#1.0.0) 1.0.0 | Under Apache License 2.0
- [androidx.customview:poolingcontainer](https://developer.android.com/jetpack/androidx/releases/customview#1.0.0) 1.0.0 | Under Apache License 2.0
- [Annotation](https://developer.android.com/jetpack/androidx/releases/annotation#1.10.0) 1.10.0 | Under Apache License 2.0
- [AppCompat](https://developer.android.com/jetpack/androidx/releases/appcompat#1.8.0) 1.8.0 | Under Apache License 2.0
- [AppCompat Resources](https://developer.android.com/jetpack/androidx/releases/appcompat#1.8.0) 1.8.0 | Under Apache License 2.0
- [atomicfu](https://github.com/Kotlin/kotlinx.atomicfu) 0.28.0 | Under Apache License 2.0
- [Benchmark - Common](https://developer.android.com/jetpack/androidx/releases/benchmark#1.5.0) 1.5.0 | Under Apache License 2.0
- [Benchmark TraceProcessor](https://developer.android.com/jetpack/androidx/releases/benchmark#1.5.0) 1.5.0 | Under Apache License 2.0
- [coil](https://github.com/coil-kt/coil) 2.7.0 | Under Apache License 2.0
- [coil-base](https://github.com/coil-kt/coil) 2.7.0 | Under Apache License 2.0
- [coil-compose](https://github.com/coil-kt/coil) 2.7.0 | Under Apache License 2.0
- [coil-compose-base](https://github.com/coil-kt/coil) 2.7.0 | Under Apache License 2.0
- [collections](https://developer.android.com/jetpack/androidx/releases/collection#1.6.0) 1.6.0 | Under Apache License 2.0
- [Collections Kotlin Extensions](https://developer.android.com/jetpack/androidx/releases/collection#1.6.0) 1.6.0 | Under Apache License 2.0
- [colorpicker-compose](https://github.com/skydoves/colorpicker-compose/) 1.3.0 | Under Apache License 2.0
- [Compose Animation](https://developer.android.com/jetpack/androidx/releases/compose-animation#1.13.1) 1.13.1 | Under Apache License 2.0
- [Compose Animation](https://github.com/JetBrains/compose-multiplatform) 1.12.0 | Under Apache License 2.0
- [Compose Animation Core](https://developer.android.com/jetpack/androidx/releases/compose-animation#1.13.1) 1.13.1 | Under Apache License 2.0
- [Compose Animation Core](https://github.com/JetBrains/compose-multiplatform) 1.12.0 | Under Apache License 2.0
- [Compose Foundation](https://developer.android.com/jetpack/androidx/releases/compose-foundation#1.13.1) 1.13.1 | Under Apache License 2.0
- [Compose Foundation](https://github.com/JetBrains/compose-multiplatform) 1.12.0 | Under Apache License 2.0
- [Compose Geometry](https://developer.android.com/jetpack/androidx/releases/compose-ui#1.13.1) 1.13.1 | Under Apache License 2.0
- [Compose Geometry](https://github.com/JetBrains/compose-multiplatform) 1.12.0 | Under Apache License 2.0
- [Compose Graphics](https://developer.android.com/jetpack/androidx/releases/compose-ui#1.13.1) 1.13.1 | Under Apache License 2.0
- [Compose Graphics](https://github.com/JetBrains/compose-multiplatform) 1.12.0 | Under Apache License 2.0
- [Compose Layouts](https://developer.android.com/jetpack/androidx/releases/compose-foundation#1.13.1) 1.13.1 | Under Apache License 2.0
- [Compose Layouts](https://github.com/JetBrains/compose-multiplatform) 1.12.0 | Under Apache License 2.0
- [Compose Material Ripple](https://developer.android.com/jetpack/androidx/releases/compose-material#1.13.1) 1.13.1 | Under Apache License 2.0
- [Compose Material3 Components](https://developer.android.com/jetpack/androidx/releases/compose-material3#1.5.0) 1.5.0 | Under Apache License 2.0
- [Compose Material3 Ripple](https://developer.android.com/jetpack/androidx/releases/compose-material3#1.5.0) 1.5.0 | Under Apache License 2.0
- [Compose Navigation](https://developer.android.com/jetpack/androidx/releases/navigation#2.10.2) 2.10.2 | Under Apache License 2.0
- [Compose Runtime](https://developer.android.com/jetpack/androidx/releases/compose-runtime#1.13.1) 1.13.1 | Under Apache License 2.0
- [Compose Runtime](https://github.com/JetBrains/compose-multiplatform) 1.12.0 | Under Apache License 2.0
- [Compose Runtime Annotation](https://developer.android.com/jetpack/androidx/releases/compose-runtime#1.13.1) 1.13.1 | Under Apache License 2.0
- [Compose Runtime Retain](https://developer.android.com/jetpack/androidx/releases/compose-runtime#1.13.1) 1.13.1 | Under Apache License 2.0
- [Compose Saveable](https://developer.android.com/jetpack/androidx/releases/compose-runtime#1.13.1) 1.13.1 | Under Apache License 2.0
- [Compose Saveable](https://github.com/JetBrains/compose-multiplatform) 1.12.0 | Under Apache License 2.0
- [Compose Testing manifest dependency](https://developer.android.com/jetpack/androidx/releases/compose-ui#1.13.1) 1.13.1 | Under Apache License 2.0
- [Compose Tooling](https://developer.android.com/jetpack/androidx/releases/compose-ui#1.13.1) 1.13.1 | Under Apache License 2.0
- [Compose Tooling Data](https://developer.android.com/jetpack/androidx/releases/compose-ui#1.13.1) 1.13.1 | Under Apache License 2.0
- [Compose UI](https://developer.android.com/jetpack/androidx/releases/compose-ui#1.13.1) 1.13.1 | Under Apache License 2.0
- [Compose UI](https://github.com/JetBrains/compose-multiplatform) 1.12.0 | Under Apache License 2.0
- [Compose UI Preview Tooling](https://developer.android.com/jetpack/androidx/releases/compose-ui#1.13.1) 1.13.1 | Under Apache License 2.0
- [Compose UI Text](https://developer.android.com/jetpack/androidx/releases/compose-ui#1.13.1) 1.13.1 | Under Apache License 2.0
- [Compose UI Text](https://github.com/JetBrains/compose-multiplatform) 1.12.0 | Under Apache License 2.0
- [Compose Unit](https://developer.android.com/jetpack/androidx/releases/compose-ui#1.13.1) 1.13.1 | Under Apache License 2.0
- [Compose Unit](https://github.com/JetBrains/compose-multiplatform) 1.12.0 | Under Apache License 2.0
- [Compose Util](https://developer.android.com/jetpack/androidx/releases/compose-ui#1.13.1) 1.13.1 | Under Apache License 2.0
- [Compose Util](https://github.com/JetBrains/compose-multiplatform) 1.12.0 | Under Apache License 2.0
- [ConstraintLayout](https://developer.android.com/jetpack/androidx/releases/constraintlayout#2.2.1) 2.2.1 | Under Apache License 2.0
- [ConstraintLayout Core](https://developer.android.com/jetpack/androidx/releases/constraintlayout#1.1.1) 1.1.1 | Under Apache License 2.0
- [Core](https://developer.android.com/jetpack/androidx/releases/core#1.20.0) 1.20.0 | Under Apache License 2.0
- [Core Kotlin Extensions](https://developer.android.com/jetpack/androidx/releases/core#1.20.0) 1.20.0 | Under Apache License 2.0
- [Custom View](https://developer.android.com/jetpack/androidx/releases/customview#1.2.0) 1.2.0 | Under Apache License 2.0
- [DataStore](https://developer.android.com/jetpack/androidx/releases/datastore#1.3.0) 1.3.0 | Under Apache License 2.0
- [DataStore Core](https://developer.android.com/jetpack/androidx/releases/datastore#1.3.0) 1.3.0 | Under Apache License 2.0
- [DataStore Core Okio](https://developer.android.com/jetpack/androidx/releases/datastore#1.3.0) 1.3.0 | Under Apache License 2.0
- [DynamicAnimation](https://developer.android.com/jetpack/androidx/releases/dynamicanimation#1.1.0) 1.1.0 | Under Apache License 2.0
- [Emoji2](https://developer.android.com/jetpack/androidx/releases/emoji2#1.7.0) 1.7.0 | Under Apache License 2.0
- [Emoji2 Views Helper](https://developer.android.com/jetpack/androidx/releases/emoji2#1.7.0) 1.7.0 | Under Apache License 2.0
- [error-prone annotations](https://errorprone.info/error_prone_annotations) 2.15.0 | Under Apache License 2.0
- [ExifInterface](https://developer.android.com/jetpack/androidx/releases/exifinterface#1.4.2) 1.4.2 | Under Apache License 2.0
- [Experimental annotation](https://developer.android.com/jetpack/androidx/releases/annotation#1.4.1) 1.4.1 | Under Apache License 2.0
- [Graphics Shapes](https://developer.android.com/jetpack/androidx/releases/graphics#1.0.1) 1.0.1 | Under Apache License 2.0
- [Guava ListenableFuture only](https://github.com/google/guava/listenablefuture) 1.0 | Under Apache License 2.0
- [JetBrains Java Annotations](https://github.com/JetBrains/java-annotations) 23.0.0 | Under Apache License 2.0
- [Jetpack Compose Libraries BOM](https://developer.android.com/jetpack) 2026.12.00 | Under Apache License 2.0
- [JSpecify annotations](http://jspecify.org/) 1.0.0 | Under Apache License 2.0
- [Kotlin Libraries bill-of-materials](https://kotlinlang.org/) 1.8.22 | Under Apache License 2.0
- [Kotlin Stdlib](https://kotlinlang.org/) 2.5.0 | Under Apache License 2.0
- [Kotlin Stdlib Common](https://kotlinlang.org/) 2.5.0 | Under Apache License 2.0
- [Kotlin Stdlib Jdk7](https://kotlinlang.org/) 1.9.0 | Under Apache License 2.0
- [Kotlin Stdlib Jdk8](https://kotlinlang.org/) 1.9.0 | Under Apache License 2.0
- [kotlinx-coroutines-android](https://github.com/Kotlin/kotlinx.coroutines) 1.11.0 | Under Apache License 2.0
- [kotlinx-coroutines-bom](https://github.com/Kotlin/kotlinx.coroutines) 1.11.0 | Under Apache License 2.0
- [kotlinx-coroutines-core](https://github.com/Kotlin/kotlinx.coroutines) 1.11.0 | Under Apache License 2.0
- [kotlinx-serialization-bom](https://github.com/Kotlin/kotlinx.serialization) 1.13.0 | Under Apache License 2.0
- [kotlinx-serialization-core](https://github.com/Kotlin/kotlinx.serialization) 1.13.0 | Under Apache License 2.0
- [kotlinx-serialization-json](https://github.com/Kotlin/kotlinx.serialization) 1.13.0 | Under Apache License 2.0
- [Lifecycle Kotlin Extensions](https://developer.android.com/jetpack/androidx/releases/lifecycle#2.11.1) 2.11.1 | Under Apache License 2.0
- [Lifecycle LiveData](https://developer.android.com/jetpack/androidx/releases/lifecycle#2.11.1) 2.11.1 | Under Apache License 2.0
- [Lifecycle LiveData Core](https://developer.android.com/jetpack/androidx/releases/lifecycle#2.11.1) 2.11.1 | Under Apache License 2.0
- [Lifecycle Process](https://developer.android.com/jetpack/androidx/releases/lifecycle#2.11.1) 2.11.1 | Under Apache License 2.0
- [Lifecycle Runtime](https://developer.android.com/jetpack/androidx/releases/lifecycle#2.11.1) 2.11.1 | Under Apache License 2.0
- [Lifecycle Runtime](https://github.com/JetBrains/compose-jb) 2.9.6 | Under Apache License 2.0
- [Lifecycle Runtime Compose](https://developer.android.com/jetpack/androidx/releases/lifecycle#2.11.1) 2.11.1 | Under Apache License 2.0
- [Lifecycle Runtime Compose](https://github.com/JetBrains/compose-jb) 2.9.6 | Under Apache License 2.0
- [Lifecycle ViewModel](https://developer.android.com/jetpack/androidx/releases/lifecycle#2.11.1) 2.11.1 | Under Apache License 2.0
- [Lifecycle ViewModel Compose](https://developer.android.com/jetpack/androidx/releases/lifecycle#2.11.1) 2.11.1 | Under Apache License 2.0
- [Lifecycle ViewModel Kotlin Extensions](https://developer.android.com/jetpack/androidx/releases/lifecycle#2.11.1) 2.11.1 | Under Apache License 2.0
- [Lifecycle ViewModel with SavedState](https://developer.android.com/jetpack/androidx/releases/lifecycle#2.11.1) 2.11.1 | Under Apache License 2.0
- [Lifecycle-Common](https://developer.android.com/jetpack/androidx/releases/lifecycle#2.11.1) 2.11.1 | Under Apache License 2.0
- [Lifecycle-Common](https://github.com/JetBrains/compose-jb) 2.9.6 | Under Apache License 2.0
- [Lifecycle-Common for Java 8](https://developer.android.com/jetpack/androidx/releases/lifecycle#2.11.1) 2.11.1 | Under Apache License 2.0
- [LiveData Core Kotlin Extensions](https://developer.android.com/jetpack/androidx/releases/lifecycle#2.11.1) 2.11.1 | Under Apache License 2.0
- [Material Components for Android](https://github.com/material-components/material-components-android) 1.14.0 | Under Apache License 2.0
- [Moshi](https://github.com/square/moshi/) 1.13.0 | Under Apache License 2.0
- [Navigation Common](https://developer.android.com/jetpack/androidx/releases/navigation#2.10.2) 2.10.2 | Under Apache License 2.0
- [Navigation Event](https://developer.android.com/jetpack/androidx/releases/navigationevent#1.1.2) 1.1.2 | Under Apache License 2.0
- [Navigation Runtime](https://developer.android.com/jetpack/androidx/releases/navigation#2.10.2) 2.10.2 | Under Apache License 2.0
- [NavigationEvent Compose](https://developer.android.com/jetpack/androidx/releases/navigationevent#1.1.2) 1.1.2 | Under Apache License 2.0
- [okhttp](https://square.github.io/okhttp/) 4.12.0 | Under Apache License 2.0
- [okio](https://github.com/square/okio/) 3.17.0 | Under Apache License 2.0
- [Parcelize Runtime](https://kotlinlang.org/) 2.5.0 | Under Apache License 2.0
- [Preferences DataStore](https://developer.android.com/jetpack/androidx/releases/datastore#1.3.0) 1.3.0 | Under Apache License 2.0
- [Preferences DataStore Core](https://developer.android.com/jetpack/androidx/releases/datastore#1.3.0) 1.3.0 | Under Apache License 2.0
- [Preferences DataStore Proto](https://developer.android.com/jetpack/androidx/releases/datastore#1.3.0) 1.3.0 | Under Apache License 2.0
- [Preferences External Protobuf](https://developer.android.com/jetpack/androidx/releases/datastore#1.3.0) 1.3.0 | Under BSD 3-Clause "New" or "Revised" License
- [Profile Installer](https://developer.android.com/jetpack/androidx/releases/profileinstaller#1.4.1) 1.4.1 | Under Apache License 2.0
- [Reorderable](https://github.com/Calvin-LL/Reorderable) 3.1.0 | Under Apache License 2.0
- [Saved State](https://developer.android.com/jetpack/androidx/releases/savedstate#1.5.0) 1.5.0 | Under Apache License 2.0
- [Saved State](https://github.com/JetBrains/compose-jb) 1.3.6 | Under Apache License 2.0
- [Saved State Compose](https://developer.android.com/jetpack/androidx/releases/savedstate#1.5.0) 1.5.0 | Under Apache License 2.0
- [Saved State Compose](https://github.com/JetBrains/compose-jb) 1.3.6 | Under Apache License 2.0
- [SavedState Kotlin Extensions](https://developer.android.com/jetpack/androidx/releases/savedstate#1.5.0) 1.5.0 | Under Apache License 2.0
- [SubsamplingScaleImageView](https://github.com/davemorrissey/subsampling-scale-image-view) 3.10.0 | Under Apache License 2.0
- [Support AnimatedVectorDrawable](https://developer.android.com/jetpack/androidx) 1.1.0 | Under Apache License 2.0
- [Support CardView v7](http://developer.android.com/tools/extras/support-library.html) 1.0.0 | Under Apache License 2.0
- [Support Coordinator Layout](https://developer.android.com/jetpack/androidx) 1.1.0 | Under Apache License 2.0
- [Support Cursor Adapter](http://developer.android.com/tools/extras/support-library.html) 1.0.0 | Under Apache License 2.0
- [Support Drawer Layout](https://developer.android.com/jetpack/androidx) 1.1.1 | Under Apache License 2.0
- [Support fragment](https://developer.android.com/jetpack/androidx/releases/fragment#1.5.4) 1.5.4 | Under Apache License 2.0
- [Support Interpolators](http://developer.android.com/tools/extras/support-library.html) 1.0.0 | Under Apache License 2.0
- [Support loader](http://developer.android.com/tools/extras/support-library.html) 1.0.0 | Under Apache License 2.0
- [Support RecyclerView](https://developer.android.com/jetpack/androidx/releases/recyclerview#1.2.1) 1.2.1 | Under Apache License 2.0
- [Support VectorDrawable](https://developer.android.com/jetpack/androidx) 1.1.0 | Under Apache License 2.0
- [Support View Pager](http://developer.android.com/tools/extras/support-library.html) 1.0.0 | Under Apache License 2.0
- [Tracing](https://developer.android.com/jetpack/androidx/releases/tracing#2.0.5) 2.0.5 | Under Apache License 2.0
- [Tracing Kotlin Extensions](https://developer.android.com/jetpack/androidx/releases/tracing#2.0.5) 2.0.5 | Under Apache License 2.0
- [Tracing Perfetto Handshake](https://developer.android.com/jetpack/androidx/releases/tracing#1.0.0) 1.0.0 | Under Apache License 2.0
- [Transition](https://developer.android.com/jetpack/androidx/releases/transition#1.5.0) 1.5.0 | Under Apache License 2.0
- [VersionedParcelable](http://developer.android.com/tools/extras/support-library.html) 1.1.1 | Under Apache License 2.0
- [WindowManager](https://developer.android.com/jetpack/androidx/releases/window#1.5.0) 1.5.0 | Under Apache License 2.0
- [WindowManager Core](https://developer.android.com/jetpack/androidx/releases/window#1.5.0) 1.5.0 | Under Apache License 2.0
- [wire-runtime](https://github.com/square/wire/) 6.4.0 | Under Apache License 2.0

</details>
