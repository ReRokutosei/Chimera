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

<p align="center"><strong><a href="README.md">English</a> | 简体中文</strong></p>

## 项目概述

Chimera 是一款用于图片拼接、切图与打码遮盖的 Android 应用，使用 Kotlin 与 Jetpack Compose 开发，支持 Android 10 及以上版本。

图片解码、拼接、切图和保存全部在本地完成，应用不申请 `INTERNET` 网络权限，也不会上传任何图片。

> [!TIP]
> 如需桌面端请前往 [ChimeraWeb](https://github.com/ReRokutosei/ChimeraWeb)

## 界面预览

### 手机端

<div align="center">
  <img src="../fastlane/metadata/android/zh-CN/images/phoneScreenshots/phone_01.webp" alt="拼接模式" width="24%">
  <img src="../fastlane/metadata/android/zh-CN/images/phoneScreenshots/phone_02.webp" alt="切割模式" width="24%">
  <img src="../fastlane/metadata/android/zh-CN/images/phoneScreenshots/phone_07.webp" alt="打码编辑器" width="24%">
  <img src="../fastlane/metadata/android/zh-CN/images/phoneScreenshots/phone_03.webp" alt="设置" width="24%">
</div>

### 平板端

<div align="center">
  <img src="../fastlane/metadata/android/zh-CN/images/sevenInchScreenshots/cn_tab01.webp" alt="平板拼接工作台">
  <br>
  <img src="../fastlane/metadata/android/zh-CN/images/sevenInchScreenshots/cn_tab02.webp" alt="平板切割工作台">
  <br>
  <img src="../fastlane/metadata/android/zh-CN/images/sevenInchScreenshots/cn_tab04.webp" alt="平板打码编辑器">
  <br>
  <img src="../fastlane/metadata/android/zh-CN/images/sevenInchScreenshots/cn_tab03.webp" alt="平板设置">
</div>

## 功能

### 图片访问方式

<div align="center">
  <img src="../fastlane/metadata/android/zh-CN/images/phoneScreenshots/phone_05.webp" alt="Photo Picker" width="32%">
  <img src="../fastlane/metadata/android/zh-CN/images/phoneScreenshots/phone_04.webp" alt="SAF" width="32%">
  <img src="../fastlane/metadata/android/zh-CN/images/phoneScreenshots/phone_06.webp" alt="Embedded Picker" width="32%">
</div>

提供 3 种选择器：

- **系统照片选择器（Photo Picker）**：仅授予所选图片的访问权限，无需申请存储权限。
- **存储访问框架（SAF）**：通过系统文件选择器选取图片。
- **嵌入式选择器（Embedded Picker）**：基于 ImageToolbox 组件，支持按相册浏览与搜索，需要授予媒体读取权限（Android 14+ 若仅授予部分权限，则仅显示已授权的照片）。

### 拼接、切图与打码

- 直接纵向或横向拼接，支持自定义间距和填充颜色。
- 原始尺寸、最小对齐和最大对齐三种缩放模式。
- 叠加模式：保留后续每张图片指定比例的尾部区域，适合拼接字幕截图。
- 支持拖放调整图片顺序。
- 自定义行列切图（`1..20 × 1..20`），超过 20 片时提示确认，支持分页预览与单张/批量保存。
- 内置非破坏性**打码编辑器**（像素马赛克、高斯感模糊、自动边缘取色纯色遮盖、Low-Poly 三角剖分、高亮聚光压暗、撤销/重做，并支持直接通过系统分享或编辑打开单图）。

### 显示与输出

- 自适应手机与平板布局。
- 浅色、深色和跟随系统主题。
- Android 12+ 支持莫奈动态取色。
- 支持 JPEG、PNG 和 WebP 输出（其中质量设置仅适用于 JPEG 和 WebP）。
- 可选的多线程解码与缩放。

## 性能

### 多线程拼接

在固定合成数据集上的中位数耗时对比（Pixel 9 Pro AVD / Android 15 x86_64 / ART `speed`）：

| 场景 | 串行 | 多线程 | 耗时变化 |
| --- | ---: | ---: | ---: |
| 横向直接拼接（10 张 720×480，最小对齐） | 78.47 ms | 46.28 ms | **-41.0%** |
| 纵向直接拼接（50 张 320×180，最大对齐） | 83.53 ms | 51.45 ms | **-38.4%** |
| 纵向叠加拼接（10 张 720×480，最小对齐） | 54.99 ms | 32.47 ms | **-41.0%** |

### Baseline Profile

实体设备测试结果（每项 8 次中位数，不含首次启动协议倒计时）：

| 设备 | 冷启动（未预编译 → 启用） | 设置页流程（未预编译 → 启用） |
| --- | ---: | ---: |
| Xiaomi 25113PN0EC（Android 16） | 203.1 ms → 162.3 ms（**-20.0%**） | 2,079.6 ms → 2,032.3 ms（-2.3%） |
| Samsung SM-T733（Android 14） | 704.2 ms → 678.9 ms（**-3.6%**） | 3,913.7 ms → 3,782.8 ms（-3.3%） |

完整数据集、阶段计时与测试命令见[图片处理性能基线](Performance_Baseline.md)。

## 调试演示模式与示例图

Debug 构建内置独立的演示模式（位于 `app/src/debug/`，不进入 Release 安装包）：

```bash
# 拼接模式（默认 4 张示例图；附加 --ez demo_auto_run true 可直接进入拼接结果页）
adb shell am start -n com.rerokutosei.chimera.dev/com.rerokutosei.chimera.MainActivity --ez demo true --es demo_scene stitch --ei demo_count 4

# 切图 / 打码 / 设置
adb shell am start -n com.rerokutosei.chimera.dev/com.rerokutosei.chimera.MainActivity --ez demo true --es demo_scene split
adb shell am start -n com.rerokutosei.chimera.dev/com.rerokutosei.chimera.MainActivity --ez demo true --es demo_scene mosaic
adb shell am start -n com.rerokutosei.chimera.dev/com.rerokutosei.chimera.MainActivity --ez demo true --es demo_scene settings
```

调试演示模式与截图所用示例图取自米游社官方公开壁纸《崩坏：星穹铁道》（开拓者可在米游社 App 内前往【工具箱】-【游戏壁纸】获取原图）。相关壁纸仅存放在 `app/src/debug/assets/demo/`，不包含在 Release 安装包与 GPL-3.0 开源许可范围内。© 米哈游版权所有。

## 技术限制

### 输出尺寸

- JPEG：单边最大 65,535 像素。
- WebP：单边最大 16,383 像素。
- PNG：无格式尺寸上限，仅受 Android Bitmap 和可用内存限制。

切换输出格式不会降低解码与拼接阶段的内存占用。

### 内存

未压缩的 Bitmap 在内存中约占 2–4 字节/像素，加上源图、缩放中间图、预览图和输出画布，峰值内存远大于最终图片的文件大小。

如遇内存不足导致失败，建议减少图片数量或降低分辨率。“提高内存阈值”仅放宽应用内置的预检上限，允许尝试更大尺寸的输出，但会增加 OOM 崩溃的风险。

### Photo Picker 顺序

Android 系统照片选择器返回的图片顺序可能与勾选顺序不一致，该行为仍记录为 [BUG](https://issuetracker.google.com/issues/264215151)。推荐使用嵌入式选择器、SAF，或手动拖动排序。

## 构建与验证

[![FOSSA Status](https://app.fossa.com/api/projects/git%2Bgithub.com%2FReRokutosei%2FChimera.svg?type=shield)](https://app.fossa.com/projects/git%2Bgithub.com%2FReRokutosei%2FChimera?ref=badge_shield)

环境要求：

- JDK 21
- Android SDK Platform 37
- 仓库内的 Gradle Wrapper

```bash
git clone --depth 1 https://github.com/ReRokutosei/Chimera.git
cd Chimera
./gradlew :app:testBenchmarkUnitTest
./gradlew :app:detekt
./gradlew :app:lintDebug
./gradlew :app:assembleDebug
# 或直接编译并安装到已连接设备：
./gradlew :app:installDebug
```

构建产物遵循 AGP 标准目录：`app/build/outputs/apk/<buildType>/app-<buildType>.apk`。

未配置发布密钥库时，Release 构建会使用 debug 签名。用于正式分发时，请通过环境变量或用户级 Gradle 属性提供 `KEYSTORE_PATH`、`KEYSTORE_PASSWORD`、`KEY_ALIAS` 和 `KEY_PASSWORD`，然后运行 `./gradlew :app:assembleRelease`。

## 隐私、担保与许可证

- [隐私政策](PrivacyPolicy_CN.md)
- [免责声明](Disclaimer_CN.md)
- [GNU 通用公共许可证第三版](../LICENSE)

<p align="center">
  <a href="https://app.fossa.com/projects/git%2Bgithub.com%2FReRokutosei%2FChimera?ref=badge_large">
    <img src="https://app.fossa.com/api/projects/git%2Bgithub.com%2FReRokutosei%2FChimera.svg?type=large" alt="FOSSA Status" />
  </a>
</p>

## 致谢

- [ImageToolbox](https://github.com/T8RIN/ImageToolbox)：Embedded Picker、Fancy Slider 和 Image Reorder Carousel 组件源自该项目。
- 应用图标由 [Freepik](https://www.freepik.com/icon/animal_13228011) 设计。
- 部分示例截图与背景素材取自《ぼっち・ざ・ろっく！》，版权归原作者及版权方所有。

## 依赖库

<details>
<summary><strong>点击查看</strong></summary>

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
