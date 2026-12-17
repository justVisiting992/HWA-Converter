<div dir="rtl">

<div align="center">

[English](README.md) · <a href="README.fa.md"><img src="app/src/main/res/drawable-nodpi/flag_fa.png" width="22" alt=""> پارسی</a>

<img src="https://raw.githubusercontent.com/justVisiting992/HWA-Converter/main/app/src/main/res/mipmap-xxxhdpi/ic_launcher.png" width="128" alt="آیکن HWA Converter">

# Hardware Accelerated Converter

**مبدل رسانه‌ای اندروید که اول از همه روی سخت‌افزار گوشی شما انکود می‌کند.**

مبدل‌های دیگر روی پردازنده انکود می‌کنند، ولی گوشی شما یک موتور رسانه‌ای
اختصاصی برای همین کار دارد. HWA Converter اول می‌پرسد آن موتور واقعاً چه
کارهایی بلد است، بعد پریست‌هایش را بر همان اساس می‌سازد.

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

## ⬇️ دانلود نسخهٔ v1.7.6.2

<div align="center">

| | |
|:---:|:---:|
| <a href="https://github.com/justVisiting992/HWA-Converter/releases/download/v1.7.6.2/HWA-Converter-v1.7.6.2-arm64-v8a.apk"><img alt="APK ARMv8" src="https://img.shields.io/badge/APK-ARMv8-2EA043?style=for-the-badge&logo=android&logoColor=3DDC84&labelColor=404040"></a><br>تقریباً همهٔ گوشی‌های تازه | <a href="https://github.com/justVisiting992/HWA-Converter/releases/download/v1.7.6.2/HWA-Converter-v1.7.6.2-universal.apk"><img alt="APK Universal" src="https://img.shields.io/badge/APK-Universal-1F7A3D?style=for-the-badge&logo=android&logoColor=3DDC84&labelColor=404040"></a><br>مطمئن نیستید؟ همین، فقط بزرگ‌تر است |
| <a href="https://github.com/justVisiting992/HWA-Converter/releases/download/v1.7.6.2/HWA-Converter-v1.7.6.2-armeabi-v7a.apk"><img alt="APK ARMv7" src="https://img.shields.io/badge/APK-ARMv7-3FB950?style=for-the-badge&logo=android&logoColor=3DDC84&labelColor=404040"></a><br>گوشی‌های قدیمی ۳۲ بیتی | <a href="https://github.com/justVisiting992/HWA-Converter/releases/download/v1.7.6.2/HWA-Converter-v1.7.6.2-x86_64.apk"><img alt="APK x64" src="https://img.shields.io/badge/APK-x64-57AB5A?style=for-the-badge&logo=android&logoColor=3DDC84&labelColor=404040"></a><br>امولاتور و کروم‌بوک x86 |

**اندروید ۷٫۰ (API 24) به بالا** · [همهٔ انتشارها](https://github.com/justVisiting992/HWA-Converter/releases)

اثر انگشت گواهی امضا (SHA-256): `78f5474b0de10aced761d03c56994c2f4410d022cc979910b63d578f4f62a265`

</div>

> نسخهٔ ARMv8 گوشی‌های تازهٔ مدیاتک، کوالکام، اگزینوس و تنسور را پوشش
> می‌دهد. نسخهٔ ARMv7 همان برنامه است روی موتور قدیمی‌تر FFmpeg 6.0، آخرین
> نسخه‌ای که بیلد ۳۲ بیتی داشت، پس پریست سخت‌افزاری VP9 و AV1 ندارد. اگر
> Google Play Protect پیشنهاد اسکن داد، برای برنامهٔ تازهٔ بیرون از
> پلی‌استور عادی است: روی «نصب بدون اسکن» بزنید.

## 📸 تصاویری از برنامه

<div align="center">

| روشن | تیره |
|:---:|:---:|
| <img src="screenshots/convert-light.jpg" width="300" alt="صفحهٔ تبدیل در حالت روشن"> <img src="screenshots/queue-light.jpg" width="300" alt="یک تبدیل تمام‌شده در حالت روشن"> | <img src="screenshots/convert-dark.jpg" width="300" alt="صفحهٔ تبدیل در حالت تیره"> <img src="screenshots/queue-dark.jpg" width="300" alt="یک تبدیل تمام‌شده در حالت تیره"> |
| یک پریست انتخاب کنید. نتیجه: ورودی ۱٫۲ گیگابایت، خروجی ۲۵۷٫۹ مگابایت. | همان صفحه‌ها، در حالت تیره. |

<img src="screenshots/hardware-dark.jpg" width="270" alt="گزارش سخت‌افزار در حالت تیره">
<img src="screenshots/themes-dark.jpg" width="270" alt="طرح‌های رنگی در بخش ظاهر و حس">
<img src="screenshots/icons-dark.jpg" width="270" alt="آیکن‌های برنامه در بخش ظاهر و حس">

*گزارش سخت‌افزار، طرح‌های رنگی و آیکن‌های برنامه.*

</div>

## ⚡ چرا سخت‌افزار اول؟

موتور رسانه‌ای تراشهٔ شما خیلی سریع‌تر و خنک‌تر از پردازنده انکود و دیکود
می‌کند. روی Dimensity 9400+ یک تبدیل ۲۵ دقیقه‌ای 1080p از AV1 به HEVC با
سرعت **۸٫۳ برابر زمان واقعی** انجام شد، با دیکود و انکود هر دو روی موتور.
پردازنده بیشتر وقت فقط تماشا می‌کرد. بیشتر مبدل‌ها این سخت‌افزار را نادیده
می‌گیرند و به جایش گوشی را داغ می‌کنند.

| گام | چه اتفاقی می‌افتد |
|---|---|
| 🔍 **کاوش** | همهٔ انکودرها و دیکودرهای MediaCodec فهرست می‌شوند: نام، سخت‌افزاری یا نرم‌افزاری بودن، بیشترین وضوح، بازهٔ بیت‌ریت و پروفایل‌ها. مدیاتک، کوالکام، اگزینوس، کیرین و تنسور همه به یک روش. |
| 🎯 **فقط آنچه واقعی است** | پریست سخت‌افزاری فقط وقتی می‌آید که تراشه‌تان آن انکودر را داشته باشد. هیچ چیز ساختگی نیست. |
| 🚀 **تبدیل روی موتور** | هرجا دستگاه اجازه بدهد، دیکود سخت‌افزاری به انکود سخت‌افزاری وصل می‌شود. بیت‌ریت متناسب با ورودی است و سقفش را خود انکودر تعیین می‌کند. |
| 🗣️ **بدون عقب‌نشینی ساکت** | مسیر در دسترس‌نبوده با زبان ساده توضیح داده می‌شود. کاری که دیکود سخت‌افزاری‌اش زود شکست بخورد، یک بار با دیکود پردازنده دوباره تلاش می‌کند و می‌گوید که کرده است. |

هیچ تنظیمی برای سازنده‌های مختلف در کار نیست. برنامه خودش سخت‌افزار را
پیدا می‌کند و خودش را با آن وفق می‌دهد.

## 🎛️ پریست‌ها

هفده پریست در پنج خانواده، به‌علاوهٔ یک حالت پیشرفتهٔ کامل:

| خانواده | پریست‌ها |
|---|---|
| ⚡ **انکود سخت‌افزاری** | H.264 · H.265/HEVC · ‏VP9 (WebM) · ‏AV1 (WebM)، هرکدام فقط وقتی موتور شما آن را داشته باشد |
| 🎓 **انکود نرم‌افزاری** | H.264 با بیشترین کیفیت (libx264، ‏CRF 18) · ‏H.265/HEVC با بیشترین کیفیت (libx265، ‏CRF 22) · ‏VP9 (WebM) · ‏AV1 |
| 🎵 **فقط صدا** | AAC · MP3 · Opus · FLAC · WAV |
| 📦 **بدون انکود دوباره** | عوض کردن ظرف فایل به MP4 · عوض کردن ظرف فایل به MKV · برش. کپی مستقیم استریم، چند ثانیه‌ای، کیفیت دست‌نخورده |
| 🎨 **ساختن** | GIF متحرک |

<details>
<summary><b>حالت پیشرفته و جلوه‌ها</b></summary>

ظرف (MP4/MKV/WebM)، کدک ویدیو (کپی، سخت‌افزاری، نرم‌افزاری یا هیچ‌کدام)،
کدک صدا، بیت‌ریت یا CRF، سقف نرخ فریم، کوچک کردن وضوح از 2160p به پایین،
سرعت رمزگذار و کلید دیکود سخت‌افزاری. جلوه‌ها: چرخش، آینه‌ای، قاب‌بندی،
تاری حرکت، محو شدن، بلندی صدا، پژواک، کاهش نویز و صدای معکوس. ترکیب‌هایی
که کار نمی‌کنند از همان اول رد می‌شوند و دلیلشان نوشته می‌شود. انکود
سخت‌افزاری برای سرعت و تبدیل‌های روزمره است، حالت نرم‌افزاری با بیشترین
کیفیت برای آرشیو. هر دو جای اصلی خودشان را دارند.

</details>

## ✨ امکانات

| | |
|---|---|
| 🔍 **صفحهٔ سخت‌افزار** | گزارش کامل کاوش: همهٔ انکودرها و دیکودرها، محدودیت هرکدام و سازندهٔ موتور. |
| 🧵 **کار در پس‌زمینه** | سرویس پیش‌زمینه با اعلان زنده: پیشرفت، سرعت، زمان باقی‌مانده، حجم خروجی و دکمهٔ لغو. |
| 📋 **صف واقعی** | فایل‌ها منتظر زدن **شروع** می‌مانند. کارها یکی‌یکی اجرا می‌شوند و هر کارت پیشرفت زنده، دستور دقیق ffmpeg و برآورد حجم خروجی را نشان می‌دهد. |
| 🗂️ **خروجی مرتب** | نتیجه در پوشهٔ **HWA Converter** داخل `Movies`، `Music` یا `Pictures` می‌نشیند. کار ناموفق فایل نیمه‌کاره نمی‌گذارد. |
| 🪵 **لاگ صادقانه** | هر کار تمام‌شده لاگ کاملش را در حافظه نگه می‌دارد. رویش بزنید تا در `Download/HWA Converter` ذخیره شود، یا از روی کارت به اشتراکش بگذارید. |
| 🎨 **مال خودتانش کنید** | Material You، هفت طرح رنگی ثابت، روشن یا تیره یا دنبال کردن گوشی، و **نه آیکن لانچر**. |
| 🌍 **۳۶ زبان** | زبان‌های اصلی اروپا، پرتغالی برزیلی، ژاپنی، کره‌ای، چینی ساده و سنتی، و پارسی با راست‌به‌چپ کامل و قلم وزیرمتن. پیش‌فرض، زبان گوشی شماست. |
| 🔄 **به‌روزرسانی از گیت‌هاب** | چک روزانهٔ انتشارها با یک کارت شناور: دانلود و نصب، یا دانلود برای بعد. پیش‌فرض روشن است و در بخش درباره خاموش می‌شود. |
| 🧭 **شروع اول راهنمادار** | تور کوتاهی که نشان می‌دهد هر چیز کجاست و از بخش درباره دوباره اجرا می‌شود. |
| 🖼️ **تصویر و مشخصات** | یک فریم از ویدیو، با مدت، وضوح، کدک و حجم، روی هر کارت صف. |

## 🔒 حریم خصوصی

تنها استفاده از شبکه، به‌روزرسانی است: چک کردن انتشارهای گیت‌هاب همین
مخزن و دانلود نسخه‌ای که خودتان خواسته‌اید. مجوز `INTERNET` فقط برای
همین است. چک خودکار در بخش درباره خاموش می‌شود و بدون شبکه خودش غیرفعال
می‌شود. نه آپلود، نه آمارگیری، نه تبلیغ، نه حساب. فایل‌ها روی گوشی خودتان
تبدیل می‌شوند و همان‌جا می‌مانند.

<details>
<summary><b>🛠️ ساختن از سورس</b></summary>

ساخته‌شده با Kotlin + Jetpack Compose (Material 3)، با minSdk 24 و
targetSdk 35. موتور:
[FFmpegKit](https://github.com/ffmpegkit-maintained/ffmpeg) نسخهٔ full-GPL
8.1.9 (یعنی FFmpeg 8.1.2 با libx264، libx265، libvpx، libaom، LAME و
Opus) که CI آن را از Maven Central با یک SHA-256 ثابت می‌گیرد. با JDK 17
دستور `./gradlew assembleDebug` را بزنید. GitHub Actions با هر پوش بیلد
می‌گیرد و به انتشارهای تگ‌دار APK جدا برای هر معماری پیوست می‌کند.

</details>

## 📜 مجوز و اعتبارها

مجوز برنامه GPL-3.0 است، ببینید:
[LICENSE](https://github.com/justVisiting992/HWA-Converter/blob/main/LICENSE).
این GPL با بیلد full-GPL برنامهٔ FFmpeg می‌آید و با آغوش باز پذیرفته شده،
نه از سر اجبار: برنامه‌ای که روی نرم‌افزار آزاد ساخته شده، آزاد می‌ماند.
هنر آیکن‌های لانچر کار نگهدارندهٔ پروژه است. FFmpeg نشان تجاری Fabrice
Bellard است و این پروژه وابسته به پروژهٔ FFmpeg نیست.

</div>
