<div align="center">

[English](README.md) · <a href="README.fa.md"><img src="app/src/main/res/drawable-nodpi/flag_fa.png" width="22" alt=""> پارسی</a>

<img src="https://raw.githubusercontent.com/justVisiting992/HWA-Converter/main/app/src/main/res/mipmap-xxxhdpi/ic_launcher.png" width="128" alt="HWA Converter icon">

# Hardware Accelerated Converter

**The Android media converter that encodes on your phone's hardware first.**

Other converters encode on the CPU. Your phone has a dedicated media engine
for exactly this job. HWA Converter probes what that engine can really do,
then builds its presets from the answer.

![Made by Muse](https://img.shields.io/badge/MADE_BY-MUSE-FF4081?style=for-the-badge&labelColor=404040)

[![Release](https://img.shields.io/github/v/release/justVisiting992/HWA-Converter?style=for-the-badge&labelColor=404040)](https://github.com/justVisiting992/HWA-Converter/releases)
[![Downloads](https://img.shields.io/github/downloads/justVisiting992/HWA-Converter/total?style=for-the-badge&labelColor=404040)](https://github.com/justVisiting992/HWA-Converter/releases)
[![Stars](https://img.shields.io/github/stars/justVisiting992/HWA-Converter?style=for-the-badge&labelColor=404040)](https://github.com/justVisiting992/HWA-Converter)
[![License](https://img.shields.io/github/license/justVisiting992/HWA-Converter?style=for-the-badge&labelColor=404040)](https://github.com/justVisiting992/HWA-Converter/blob/main/LICENSE)

![Hardware first](https://img.shields.io/badge/HARDWARE--FIRST-MEDIACODEC-00C853?style=for-the-badge&labelColor=404040)
![Conversion](https://img.shields.io/badge/CONVERSION-100%25_ON--DEVICE-FF9800?style=for-the-badge&labelColor=404040)
![Engine](https://img.shields.io/badge/ENGINE-FFMPEG_8.1-00ACC1?style=for-the-badge&labelColor=404040)
![Languages](https://img.shields.io/badge/LANGUAGES-36-7B1FA2?style=for-the-badge&labelColor=404040)
![Kotlin](https://img.shields.io/badge/KOTLIN-100%25-7F52FF?style=for-the-badge&labelColor=404040)

</div>

## ⬇️ Download v1.7.6.2

<div align="center">

| | |
|:---:|:---:|
| <a href="https://github.com/justVisiting992/HWA-Converter/releases/download/v1.7.6.2/HWA-Converter-v1.7.6.2-arm64-v8a.apk"><img alt="APK ARMv8" src="https://img.shields.io/badge/APK-ARMv8-2EA043?style=for-the-badge&logo=android&logoColor=3DDC84&labelColor=404040"></a><br>Almost every modern phone | <a href="https://github.com/justVisiting992/HWA-Converter/releases/download/v1.7.6.2/HWA-Converter-v1.7.6.2-universal.apk"><img alt="APK Universal" src="https://img.shields.io/badge/APK-Universal-1F7A3D?style=for-the-badge&logo=android&logoColor=3DDC84&labelColor=404040"></a><br>Not sure? This one, just bigger |
| <a href="https://github.com/justVisiting992/HWA-Converter/releases/download/v1.7.6.2/HWA-Converter-v1.7.6.2-armeabi-v7a.apk"><img alt="APK ARMv7" src="https://img.shields.io/badge/APK-ARMv7-3FB950?style=for-the-badge&logo=android&logoColor=3DDC84&labelColor=404040"></a><br>Old 32-bit phones | <a href="https://github.com/justVisiting992/HWA-Converter/releases/download/v1.7.6.2/HWA-Converter-v1.7.6.2-x86_64.apk"><img alt="APK x64" src="https://img.shields.io/badge/APK-x64-57AB5A?style=for-the-badge&logo=android&logoColor=3DDC84&labelColor=404040"></a><br>Emulators and x86 Chromebooks |

**Android 7.0 (API 24)+** · [All releases](https://github.com/justVisiting992/HWA-Converter/releases)

Signing certificate SHA-256: `78f5474b0de10aced761d03c56994c2f4410d022cc979910b63d578f4f62a265`

</div>

> ARMv8 covers recent MediaTek, Qualcomm, Exynos and Tensor phones. ARMv7 is
> the same app on the older FFmpeg 6.0 engine, the last with a 32-bit build,
> so it has no VP9 or AV1 hardware presets. If Play Protect offers a scan,
> that is normal for a new app outside the Play Store: tap
> **Install without scanning**.

## 📸 Screenshots

<div align="center">

| Light | Dark |
|:---:|:---:|
| <img src="screenshots/convert-light.jpg" width="300" alt="Convert screen in light mode"> <img src="screenshots/queue-light.jpg" width="300" alt="A finished conversion in light mode"> | <img src="screenshots/convert-dark.jpg" width="300" alt="Convert screen in dark mode"> <img src="screenshots/queue-dark.jpg" width="300" alt="A finished conversion in dark mode"> |
| Pick a preset. Result: 1.2 GB in, 257.9 MB out. | The same screens, dark. |

<img src="screenshots/hardware-dark.jpg" width="270" alt="The hardware report in dark mode">
<img src="screenshots/themes-dark.jpg" width="270" alt="Color schemes in Look and Feel">
<img src="screenshots/icons-dark.jpg" width="270" alt="App icons in Look and Feel">

*Hardware report, color schemes and app icons.*

</div>

## ⚡ Why hardware-first?

Your chip's media engine encodes and decodes far faster and cooler than the
CPU. On a Dimensity 9400+, a 25-minute 1080p AV1 to HEVC conversion ran at
**8.3× realtime** with decode and encode both on the engine. The CPU mostly
watched. Most converters ignore that silicon and heat the phone instead.

| Step | What happens |
|---|---|
| 🔍 **Probe** | Lists every MediaCodec encoder and decoder: names, hardware or software, max resolution, bitrate range, profiles. MediaTek, Qualcomm, Exynos, Kirin and Tensor alike. |
| 🎯 **Offer only what's real** | A hardware preset appears only if your chip has that encoder. Nothing is faked. |
| 🚀 **Convert on the engine** | Hardware decode into hardware encode where allowed, bitrates sized to the input and capped by the encoder itself. |
| 🗣️ **Never fall back silently** | An unavailable path is explained in plain language. A hardware-decode job that fails early retries once on CPU decode, and says so. |

No vendor settings anywhere. The app detects the hardware and adapts alone.

## 🎛️ Presets

Seventeen presets, five families, plus a full advanced mode:

| Family | Presets |
|---|---|
| ⚡ **Hardware encode** | H.264 · H.265/HEVC · VP9 (WebM) · AV1 (WebM), each only when your engine has it |
| 🎓 **Software encode** | H.264 max quality (libx264, CRF 18) · H.265/HEVC max quality (libx265, CRF 22) · VP9 (WebM) · AV1 |
| 🎵 **Audio only** | AAC · MP3 · Opus · FLAC · WAV |
| 📦 **No re-encode** | Remux to MP4 · Remux to MKV · Trim. Stream copy, seconds fast, quality untouched |
| 🎨 **Create** | Animated GIF |

<details>
<summary><b>Advanced mode and effects</b></summary>

Container (MP4/MKV/WebM), video codec (copy, hardware, software, none),
audio codec, bitrate or CRF, frame rate cap, downscale from 2160p, encoder
speed and a hardware-decode toggle. Effects: rotate, mirror, frame padding,
motion blur, fades, volume, echo, noise reduction and reverse sound.
Combinations that cannot work are refused up front, with the reason written
out. Hardware encoding is for speed and everyday converts; software
max-quality is for archiving. Both are first-class.

</details>

## ✨ Features

| | |
|---|---|
| 🔍 **Hardware screen** | The full probe report: every encoder and decoder, its limits, and its engine vendor. |
| 🧵 **Background jobs** | Foreground service with live notification: progress, speed, ETA, output size, Cancel. |
| 📋 **A real queue** | Files wait for your **Start** tap. Jobs run one at a time, each card showing live progress, the exact ffmpeg command and the output estimate. |
| 🗂️ **Tidy output** | Results land in a **HWA Converter** folder under `Movies`, `Music` or `Pictures`. Failed jobs leave no half-written files. |
| 🪵 **Honest logs** | Each finished job keeps its full log in memory. Tap to save to `Download/HWA Converter`, or share from the card. |
| 🎨 **Make it yours** | Material You, seven fixed color schemes, light, dark or follow-the-phone, and **nine launcher icons**. |
| 🌍 **36 languages** | Major European languages, Brazilian Portuguese, Japanese, Korean, Simplified and Traditional Chinese, and Persian with full RTL and Vazirmatn. Phone language by default. |
| 🔄 **GitHub updates** | Daily release check with a floating card: Download & Install, or Download Later. On by default, switchable in About. |
| 🧭 **Guided first run** | A short tour of where things live, replayable from About. |
| 🖼️ **Thumbnails and facts** | A video frame plus duration, resolution, codec and size on every queue card. |

## 🔒 Privacy

One network use only: checking this repo's GitHub releases and downloading
an update you asked for. That is the whole `INTERNET` permission. The check
can be switched off in About and disables itself with no network. No
uploads, analytics, ads or accounts. Files convert on your phone and stay
there.

<details>
<summary><b>🛠️ Building from source</b></summary>

Kotlin + Jetpack Compose (Material 3), minSdk 24, targetSdk 35. Engine:
[FFmpegKit](https://github.com/ffmpegkit-maintained/ffmpeg) full-GPL 8.1.9
(FFmpeg 8.1.2: libx264, libx265, libvpx, libaom, LAME, Opus), fetched from
Maven Central by CI against a pinned SHA-256. Build with JDK 17:
`./gradlew assembleDebug`. GitHub Actions builds every push and attaches
split APKs to tagged releases.

</details>

## 📜 License and credits

GPL-3.0, see [LICENSE](https://github.com/justVisiting992/HWA-Converter/blob/main/LICENSE). Third-party license texts and notices are in [licenses/](https://github.com/justVisiting992/HWA-Converter/tree/main/licenses).
The GPL comes with the full-GPL FFmpeg build and is embraced, not tolerated:
an app built on free software stays free. Launcher icon artwork by the
maintainer. FFmpeg is a trademark of Fabrice Bellard; this project is not
affiliated with the FFmpeg project.
