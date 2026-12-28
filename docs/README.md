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

Chimera is an offline image utility for Android 10 and later, built with Kotlin and Jetpack Compose for long-image stitching, grid splitting, and non-destructive redaction.

The app requests no network permissions. All decoding, rendering, and saving happen locally on your device.

> [!TIP]
> For desktop browsers, visit [ChimeraWeb](https://github.com/ReRokutosei/ChimeraWeb).

## UI Preview

<div align="center">
  <img src="../fastlane/metadata/android/en-US/images/phoneScreenshots/phone_01.webp" alt="Stitch mode" width="24%">
  <img src="../fastlane/metadata/android/en-US/images/phoneScreenshots/phone_02.webp" alt="Split mode" width="24%">
  <img src="../fastlane/metadata/android/en-US/images/phoneScreenshots/phone_07.webp" alt="Mosaic editor" width="24%">
  <img src="../fastlane/metadata/android/en-US/images/phoneScreenshots/phone_03.webp" alt="Settings" width="24%">
</div>

<details>
<summary><strong>Tablet Preview</strong></summary>

<div align="center">
  <img src="../fastlane/metadata/android/en-US/images/sevenInchScreenshots/en_tab01.webp" alt="Tablet Stitch">
  <br>
  <img src="../fastlane/metadata/android/en-US/images/sevenInchScreenshots/en_tab02.webp" alt="Tablet Split">
  <br>
  <img src="../fastlane/metadata/android/en-US/images/sevenInchScreenshots/en_tab04.webp" alt="Tablet Mosaic">
  <br>
  <img src="../fastlane/metadata/android/en-US/images/sevenInchScreenshots/en_tab03.webp" alt="Tablet Settings">
</div>

</details>

## Features

### Image Selection

<div align="center">
  <img src="../fastlane/metadata/android/en-US/images/phoneScreenshots/phone_05.webp" alt="System Photo Picker" width="32%">
  <img src="../fastlane/metadata/android/en-US/images/phoneScreenshots/phone_04.webp" alt="Storage Access Framework" width="32%">
  <img src="../fastlane/metadata/android/en-US/images/phoneScreenshots/phone_06.webp" alt="Embedded Picker" width="32%">
</div>

Three pickers are available and can be switched at any time in Settings.

- **System Photo Picker**: Grants access only to selected images without storage permissions.
- **Storage Access Framework**: Picks local images through the system file picker.
- **Embedded Picker**: Supports album browsing and name search with media read permission. On Android 14 and later, partial access limits the list to authorized items.

### Stitching, Splitting, Redaction

- Direct vertical and horizontal stitching with custom spacing, fill color, and original, minimum-alignment, or maximum-alignment scaling.
- Overlay stitching that keeps a chosen bottom strip from each subsequent image for video subtitle captures.
- Drag-and-drop reordering of selected images.
- Freeform grid splitting from 1 to 20 rows and columns, with paged preview and single or batch export.
- Non-destructive mosaic editor supporting pixelation, Gaussian blur, solid fill with automatic border sampling, low-poly triangulation, spotlight dimming, dual-target eraser, undo, redo, and direct entry from system share or edit menus.

### Display, Output

- Adaptive layouts for phones and tablets.
- Light, dark, and system themes.
- Material You dynamic color on Android 12+.
- Export to JPEG, PNG, and WebP, with adjustable quality for JPEG and WebP.
- Optional multithreaded decoding and scaling for faster batch processing.

<details>
<summary><strong>Performance and Technical Limits</strong></summary>

### Multithreaded Stitching

Median timings on fixed synthetic datasets using a Pixel 9 Pro AVD on Android 15 x86_64 with ART `speed` compilation.

| Scenario | Sequential | Multithreaded | Change |
| --- | ---: | ---: | ---: |
| Horizontal direct, 10 × 720×480 min align | 78.47 ms | 46.28 ms | **-41.0%** |
| Vertical direct, 50 × 320×180 max align | 83.53 ms | 51.45 ms | **-38.4%** |
| Vertical overlay, 10 × 720×480 min align | 54.99 ms | 32.47 ms | **-41.0%** |

### Baseline Profile

Physical device medians across 8 runs per case.

| Device | OS | Cold Startup | Settings Flow |
| --- | --- | ---: | ---: |
| Xiaomi | Android 16 | 203.1 ms → 162.3 ms, **-20.0%** | 2,079.6 ms → 2,032.3 ms, -2.3% |
| Samsung | Android 14 | 704.2 ms → 678.9 ms, **-3.6%** | 3,913.7 ms → 3,782.8 ms, -3.3% |

See [Performance Baseline](Performance_Baseline.md) for the full datasets.

### Output Dimension Limits

- JPEG: up to 65,535 pixels per side.
- WebP: up to 16,383 pixels per side.
- PNG: no format cap, bounded only by Android bitmap limits and available RAM.

Changing the output format does not reduce memory usage during decoding or stitching.

### Memory

Uncompressed bitmaps take roughly 2 to 4 bytes per pixel in RAM across source images, scaled copies, previews, and the output canvas, far exceeding the final file size. If stitching fails due to low memory, reduce the image count or input resolution. Enabling the high memory limit relaxes the built-in preflight check while increasing crash risk.

### Photo Picker Ordering

The Android Photo Picker may return images out of selection order, which remains tracked as a [BUG](https://issuetracker.google.com/issues/264215151). Use the Embedded Picker, SAF, or drag to reorder when sequence matters.

</details>

## Building from Source

[![FOSSA Status](https://app.fossa.com/api/projects/git%2Bgithub.com%2FReRokutosei%2FChimera.svg?type=shield)](https://app.fossa.com/projects/git%2Bgithub.com%2FReRokutosei%2FChimera?ref=badge_shield)

Building requires JDK 21, Android SDK Platform 37, and Gradle Wrapper.

```bash
git clone --depth 1 https://github.com/ReRokutosei/Chimera.git
cd Chimera
./gradlew :app:testBenchmarkUnitTest
./gradlew :app:detekt
./gradlew :app:lintDebug
./gradlew :app:assembleDebug
```

When no release keystore is configured, release builds fall back to debug signing.

## License and Attributions

- [Privacy Policy](PrivacyPolicy_EN.md)
- [Disclaimer](Disclaimer_EN.md)
- [GNU General Public License v3.0](../LICENSE)

Full third-party dependency licenses are listed in the in-app Open Source Licenses screen.

- **Open Source Components**: Embedded Picker, Fancy Slider, and Image Reorder Carousel are adapted from [ImageToolbox](https://github.com/T8RIN/ImageToolbox).
- **Application Icon**: Designed by [Freepik](https://www.freepik.com/icon/animal_13228011).
- **In-App Artwork**: The developer avatar and settings footer background are from *Bocchi the Rock!* and remain the property of their respective copyright holders.
- **Screenshot Wallpapers**: Official *Honkai: Star Rail* wallpapers available in the MiYouShe app under Toolbox and Game Wallpapers. They reside strictly under the debug directory and are excluded from release builds and the GPLv3 license. © miHoYo. All rights reserved.

<p align="center">
  <a href="https://app.fossa.com/projects/git%2Bgithub.com%2FReRokutosei%2FChimera?ref=badge_large">
    <img src="https://app.fossa.com/api/projects/git%2Bgithub.com%2FReRokutosei%2FChimera.svg?type=large" alt="FOSSA Status" />
  </a>
</p>
