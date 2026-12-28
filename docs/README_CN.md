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

## 概述

Chimera 是一款面向 Android 10 及以上系统的离线图片处理应用，使用 Kotlin 与 Jetpack Compose 构建，集成了长图拼接、网格切图与非破坏性打码三项功能。

应用不申请网络权限，全部解码、渲染与保存操作均在本地完成。

> [!TIP]
> 桌面端浏览器版本请前往 [ChimeraWeb](https://github.com/ReRokutosei/ChimeraWeb)。

## 界面预览

<div align="center">
  <img src="../fastlane/metadata/android/zh-CN/images/phoneScreenshots/phone_01.webp" alt="拼接模式" width="24%">
  <img src="../fastlane/metadata/android/zh-CN/images/phoneScreenshots/phone_02.webp" alt="切割模式" width="24%">
  <img src="../fastlane/metadata/android/zh-CN/images/phoneScreenshots/phone_07.webp" alt="打码编辑器" width="24%">
  <img src="../fastlane/metadata/android/zh-CN/images/phoneScreenshots/phone_03.webp" alt="设置" width="24%">
</div>

<details>
<summary><strong>平板端预览</strong></summary>

<div align="center">
  <img src="../fastlane/metadata/android/zh-CN/images/sevenInchScreenshots/cn_tab01.webp" alt="平板拼接工作台">
  <br>
  <img src="../fastlane/metadata/android/zh-CN/images/sevenInchScreenshots/cn_tab02.webp" alt="平板切割工作台">
  <br>
  <img src="../fastlane/metadata/android/zh-CN/images/sevenInchScreenshots/cn_tab04.webp" alt="平板打码编辑器">
  <br>
  <img src="../fastlane/metadata/android/zh-CN/images/sevenInchScreenshots/cn_tab03.webp" alt="平板设置">
</div>

</details>

## 功能

### 图片选择

<div align="center">
  <img src="../fastlane/metadata/android/zh-CN/images/phoneScreenshots/phone_05.webp" alt="系统照片选择器" width="32%">
  <img src="../fastlane/metadata/android/zh-CN/images/phoneScreenshots/phone_04.webp" alt="存储访问框架" width="32%">
  <img src="../fastlane/metadata/android/zh-CN/images/phoneScreenshots/phone_06.webp" alt="嵌入式选择器" width="32%">
</div>

应用提供三种选图方式，可在设置中随时切换。

- **系统照片选择器**：仅授予所选图片的读取权限，无需申请存储权限。
- **存储访问框架**：调用系统文件选择器选取本地图片。
- **嵌入式选择器**：支持按相册浏览与名称搜索，需授予媒体读取权限；在 Android 14 及以上系统中若仅授予部分访问权限，列表将只展示已授权图片。

### 拼接、切图、打码

- 支持纵向与横向直接拼接，可自定义间距与填充色，并提供原始尺寸、最小对齐与最大对齐三种缩放模式。
- 支持叠加拼接模式，按设定比例保留后续每张图片的尾部区域，适合制作视频字幕长图。
- 支持拖拽调整已选图片的排列顺序。
- 支持 1 到 20 行列的自由网格切图，并支持分页预览与单张或批量保存。
- 内置非破坏性打码编辑器，提供像素马赛克、高斯模糊、自动边缘取色纯色遮盖、低多边形三角剖分、高亮聚光压暗与分区橡皮擦，支持撤销、重做，以及从系统分享或编辑菜单直接打开单图。

### 显示、输出

- 自适应手机与平板布局。
- 支持浅色、深色和跟随系统主题。
- Android 12+ 支持莫奈动态取色。
- 支持导出 JPEG、PNG 和 WebP 格式，JPEG 与 WebP 可调节压缩质量。
- 支持开启多线程解码、缩放以提升批量处理速度。

<details>
<summary><strong>性能与技术限制</strong></summary>

### 多线程拼接

以下为 Pixel 9 Pro 虚拟设备在 Android 15 x86_64 与 ART `speed` 编译模式下的固定数据集耗时中位数。

| 场景 | 串行 | 多线程 | 耗时变化 |
| --- | ---: | ---: | ---: |
| 横向直接拼接，10 张 720×480 最小对齐 | 78.47 ms | 46.28 ms | **-41.0%** |
| 纵向直接拼接，50 张 320×180 最大对齐 | 83.53 ms | 51.45 ms | **-38.4%** |
| 纵向叠加拼接，10 张 720×480 最小对齐 | 54.99 ms | 32.47 ms | **-41.0%** |

### Baseline Profile

以下为实体设备每项 8 次测试的中位数。

| 设备 | 系统版本 | 冷启动对比 | 设置页流程对比 |
| --- | --- | ---: | ---: |
| Xiaomi | Android 16 | 203.1 ms → 162.3 ms，**-20.0%** | 2,079.6 ms → 2,032.3 ms，-2.3% |
| Samsung | Android 14 | 704.2 ms → 678.9 ms，**-3.6%** | 3,913.7 ms → 3,782.8 ms，-3.3% |

完整数据集请参阅 [Performance Baseline](Performance_Baseline.md)。

### 输出尺寸上限

- JPEG：单边最大 65,535 像素。
- WebP：单边最大 16,383 像素。
- PNG：无格式上限，但会受到安卓系统位图规范和可用内存制约。

另外，切换输出格式不会减少解码与拼接阶段的内存占用。

### 内存

未压缩位图在内存中约占每像素 2 到 4 字节，叠加原图、缩放副本、预览图与输出画布后，峰值占用远高于最终文件体积。若因内存不足失败，建议减少图片数量或降低输入分辨率。开启提高内存阈值选项仅放宽应用内置预检上限，同时会增加崩溃风险。

### 照片选择器排序问题

Android 系统照片选择器返回的图片顺序可能与勾选顺序不一致，该行为仍记录为 [BUG](https://issuetracker.google.com/issues/264215151)。推荐使用嵌入式选择器、SAF，或手动拖动排序。

</details>

## 从源码构建

[![FOSSA Status](https://app.fossa.com/api/projects/git%2Bgithub.com%2FReRokutosei%2FChimera.svg?type=shield)](https://app.fossa.com/projects/git%2Bgithub.com%2FReRokutosei%2FChimera?ref=badge_shield)

构建需要 JDK 21、Android SDK Platform 37、Gradle Wrapper。

```bash
git clone --depth 1 https://github.com/ReRokutosei/Chimera.git
cd Chimera
./gradlew :app:testBenchmarkUnitTest
./gradlew :app:detekt
./gradlew :app:lintDebug
./gradlew :app:assembleDebug
```

未配置发布密钥时，Release 构建默认回退至调试签名。

## 许可证与版权声明

- [隐私政策](PrivacyPolicy_CN.md)
- [免责声明](Disclaimer_CN.md)
- [GNU 通用公共许可证第三版](../LICENSE)

第三方组件与素材声明如下。完整的开源依赖许可清单已内置于应用内的开源许可页面。

- **开源组件**：Embedded Picker、Fancy Slider 和 Image Reorder Carousel 源自 [ImageToolbox](https://github.com/T8RIN/ImageToolbox)。
- **应用图标**：由 [Freepik](https://www.freepik.com/icon/animal_13228011) 设计。
- **应用内装饰素材**：开发者头像与设置页底部装饰背景取自《ぼっち・ざ・ろっく！》，版权归原作者及版权方所有。
- **截图示例壁纸**：取自《崩坏：星穹铁道》官方公开壁纸，可前往米游社 App「工具箱」中的「游戏壁纸」获取原图。仅存放于调试目录，不包含在正式安装包与 GPLv3 开源许可范围内。© 米哈游版权所有。

<p align="center">
  <a href="https://app.fossa.com/projects/git%2Bgithub.com%2FReRokutosei%2FChimera?ref=badge_large">
    <img src="https://app.fossa.com/api/projects/git%2Bgithub.com%2FReRokutosei%2FChimera.svg?type=large" alt="FOSSA Status" />
  </a>
</p>
