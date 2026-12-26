<p align="center">
  <img src="docs/readme/icon.svg" width="76" height="76" alt="" />
</p>

<h1 align="center">Shollu for Android</h1>

<p align="center">
  <strong>Prayer times, Qibla and sunnah reminders that work without internet.</strong><br />
  Free, open source, no account. The interface is in Indonesian.
</p>

<p align="center">
  <a href="https://github.com/katsugtgz/shollu-android/releases/latest"><strong>Download the APK</strong></a>
  &nbsp;·&nbsp;
  <a href="#what-it-does">What it does</a>
  &nbsp;·&nbsp;
  <a href="#build-it">Build it</a>
  &nbsp;·&nbsp;
  <a href="docs/architecture.md">Architecture</a>
</p>

<p align="center">
  <picture>
    <source media="(prefers-reduced-motion: reduce)" srcset="docs/readme/hero-still.png" />
    <img src="docs/readme/hero.webp" width="100%" alt="The sun crosses the sky past Subuh, Dzuhur, Ashar and Maghrib behind the Shollu home screen, then the Qibla compass locks and turns green, then reminders and three colour themes" />
  </picture>
</p>

<p align="center">
  <sub>Real screens from the app, set to Jakarta. <a href="docs/readme/hero.mp4">Watch in 1080p</a></sub>
</p>

<table width="100%">
<tr>
<td width="25%" valign="top"><strong>Build</strong><br /><br /><a href="https://github.com/katsugtgz/shollu-android/actions/workflows/android-build.yml"><img src="https://github.com/katsugtgz/shollu-android/actions/workflows/android-build.yml/badge.svg?branch=main" alt="Build status" /></a></td>
<td width="25%" valign="top"><strong>Latest release</strong><br /><br /><a href="https://github.com/katsugtgz/shollu-android/releases/latest"><img src="https://img.shields.io/github/v/release/katsugtgz/shollu-android?style=flat-square&color=0D6A53&label=APK" alt="Latest release" /></a></td>
<td width="25%" valign="top"><strong>Runs on</strong><br /><br /><img src="https://img.shields.io/badge/Android-8.0%2B-0D6A53?style=flat-square" alt="Android 8.0 or newer" /></td>
<td width="25%" valign="top"><strong>License</strong><br /><br /><a href="LICENSE"><img src="https://img.shields.io/badge/License-MIT-D4AF37?style=flat-square" alt="MIT" /></a></td>
</tr>
</table>

## What it does

<table width="100%">
<tr>
<td width="50%" valign="top">
<picture><source media="(prefers-reduced-motion: reduce)" srcset="docs/readme/home-still.png" /><img src="docs/readme/home.webp" width="100%" alt="Home screen counting down to Maghrib, then scrolling through the day's prayer times" /></picture>
<br /><strong>Counts down to the next prayer</strong><br />
On the home screen, in the notification shade and in a home-screen widget.
</td>
<td width="50%" valign="top">
<picture><source media="(prefers-reduced-motion: reduce)" srcset="docs/readme/qibla-still.png" /><img src="docs/readme/qibla.webp" width="100%" alt="Qibla compass turning until the needle lines up with the Kaaba and turns green" /></picture>
<br /><strong>Points to the Qibla</strong><br />
Turn the phone until the needle goes green. It also shows the bearing and the distance to the Kaaba.
</td>
</tr>
<tr>
<td width="50%" valign="top">
<picture><source media="(prefers-reduced-motion: reduce)" srcset="docs/readme/reminders-still.png" /><img src="docs/readme/reminders.webp" width="100%" alt="Switching the Tahajjud reminder off and on, then opening the form for a custom reminder" /></picture>
<br /><strong>Reminds you of sunnah acts</strong><br />
Monday and Thursday fasts, Ayyamul Bidh, Tahajjud, Dhuha, Al-Kahfi, or anything you add.
</td>
<td width="50%" valign="top">
<picture><source media="(prefers-reduced-motion: reduce)" srcset="docs/readme/calendar-still.png" /><img src="docs/readme/calendar.webp" width="100%" alt="Monthly prayer table, Gregorian to Hijri converter, and the list of upcoming Islamic days" /></picture>
<br /><strong>Keeps a Hijri calendar</strong><br />
Monthly prayer table to share, a date converter, and the days left until Ramadhan and Eid.
</td>
</tr>
</table>

- **Works offline.** Times are calculated on the phone from the sun's position. 63 cities are built in, and GPS covers the rest.
- **Follows your authority.** Ten calculation methods, with Kemenag RI as the default, and standard or Hanafi Asr.
- **Silent by design.** Prayer alerts are a strong vibration, not a sound.
- **Four themes.** Emerald, navy and gold, AMOLED black, or your wallpaper's colours.

## Install

1. Download the APK from the [latest release](https://github.com/katsugtgz/shollu-android/releases/latest).
2. Open it on the phone and allow installs from that app if Android asks.
3. Pick a city. The alarms are set from then on.

New versions install over the old one.

## Build it

You need JDK 17 and Android SDK 37.

```bash
git clone https://github.com/katsugtgz/shollu-android.git
cd shollu-android
./gradlew test            # JVM tests
./gradlew assembleDebug   # debug APK
```

Written in Kotlin with Jetpack Compose. See [docs/architecture.md](docs/architecture.md) for the layers and alarm handling, and [CONTRIBUTING.md](CONTRIBUTING.md) before opening a pull request.

## Credit

Shollu began as a Windows program by **Ebta Setiawan (Ebsoft)**. This is an independent Android version made as a tribute to it.

[MIT License](LICENSE)
