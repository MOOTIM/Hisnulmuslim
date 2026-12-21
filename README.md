# Hisnulmuslim

An Android app for **Hisn al-Muslim (حصن المسلم, Fortress of the Muslim)**, built with Kotlin, Jetpack Compose and Material 3, using the public JSON API at hisnmuslim.com.

## Design: "Liquid"

A light, living look in the spirit of 2026's Liquid Glass and Material 3 Expressive:

- a soft mint / violet / amber mesh gradient behind everything (a deep-navy version in dark mode)
- **solid cards for all reading text**, so Arabic and translations stay crisp and high-contrast
- **liquid-glass controls only** (back, play, settings, the floating tab bar): translucent fill, bright rim, top sheen
- one mint-to-violet gradient call to action per screen, placed low in thumb reach

### The orb dial

Each dhikr opens on its own page with a large glass orb counter (`ui/Dial.kt`, drawn on a Canvas):

- a glowing mint-to-violet progress ring with a soft halo, turning gold when complete
- a glass orb with a specular highlight and violet underglow
- a springy press, a ripple ring and haptic feedback on every count
- **tap** the orb, or **turn it clockwise**, to count
- **swipe** left/right between dhikr; when one is complete the page moves on by itself, and the screen stays awake

## Prayer, Qibla, reminders and tasbih

- **Prayer times** are calculated on the phone with the [Adhan](https://github.com/batoulapps/adhan-java) library: no server, works offline. The method is chosen automatically by country (Umm al-Qura in Saudi Arabia, Egyptian, Karachi, ISNA, and so on) and can be changed, with a Hanafi Asr option. The next prayer has a live countdown.
- **Location** comes from the phone's approximate location (no Google Play services needed), or from a built-in list of 70+ cities with search. A GPS fix is named after the nearest built-in city, so coordinates never leave the device.
- **Qibla compass** uses the rotation-vector sensor, corrected to true north. It vibrates and turns gold when you face the Qibla, and shows the bearing and distance to Makkah.
- **Hijri date** from Android's Umm al-Qura calendar, with a ±1 day adjustment for local moon sighting. It appears on Home with the next prayer.
- **Reminders:** a notification at each chosen prayer time, plus morning (after Fajr) and evening (after Asr) adhkar reminders that open that chapter. The app keeps one alarm set at a time and re-arms it after a reboot or a clock or time-zone change. Alarms are exact when the user allows it, otherwise within about 3 minutes.
- **Tasbih:** a free counter with seven common phrases, targets of 33, 99, 100 or 1000, and saved daily and all-time totals.

## Features

- All 132 chapters, search, favorites, and quick cards for Morning & Evening and Before Sleep (the card matching the time of day is marked NOW)
- Arabic in a large Naskh face with adjustable size, plus instruction and translation
- Per-chapter progress bar with one segment per dhikr
- Audio recitation for each dhikr and each chapter
- Copy and share
- English or Arabic (Arabic switches the whole interface to right-to-left)

## Speed

- **Instant reopen:** parsed chapters are kept in memory, and a tapped chapter starts loading before the screen transition begins, so cached chapters open already filled in
- **Offline by default:** after the list appears, the whole book is saved in the background (two requests at a time, stops quietly if there is no network). A header chip shows progress
- **Stale-while-revalidate:** cached text is shown immediately and refreshed silently when it is more than a week old
- Shorter network timeouts, no pointless http retry after an HTTP error, and regexes compiled once
- The dial animates inside draw and graphics-layer lambdas, so counting redraws only the dial and never recomposes the list
- A system splash screen shows instantly on launch; release builds are shrunk with R8 and ship with the AndroidX baseline profiles

## API

No API key is needed; the API is open.

| What | URL |
|---|---|
| Chapter index | `https://www.hisnmuslim.com/api/{en\|ar}/husn_{en\|ar}.json` |
| One chapter | `https://www.hisnmuslim.com/api/{en\|ar}/{id}.json` |

Audio files are served over plain `http`, so `res/xml/network_security_config.xml` allows cleartext for `hisnmuslim.com` only.

## Build

**Android Studio:** open the folder (Ladybug or newer), let Gradle sync, and press Run.

**Command line** (JDK 17 and the Android SDK installed):

```bash
./gradlew assembleDebug
# APK: app/build/outputs/apk/debug/app-debug.apk
```

**GitHub:** the workflow in `.github/workflows/build.yml` builds the debug and release APKs on every push and attaches them to the run as a downloadable artifact. If a build fails, the compiler errors are shown in the run's annotations.

Without an upload key, the release build is signed with the debug key so it installs directly for testing. Never upload that build to Google Play.

## Publishing

See [PUBLISHING.md](PUBLISHING.md) for the upload key, GitHub secrets and the Play Console checklist. The privacy policy is [PRIVACY.md](PRIVACY.md), and the store listing text (English and Arabic) is in `store/`.

## Project layout

```
app/src/main/java/com/hisnulmuslim/app/
├── MainActivity.kt          splash, theme + system bars, navigation, RTL switching
├── data/
│   ├── HisnApi.kt           HTTP + JSON parsing (org.json, no extra libraries)
│   ├── HisnRepository.kt    memory -> disk -> network, background refresh and prefetch
│   ├── Prefs.kt             language, theme, favorites, text size, translation toggle
│   ├── AudioController.kt   MediaPlayer wrapper
│   └── Models.kt
├── prayer/                PrayerEngine (Adhan), settings, cities, location, Hijri, tasbih store
├── reminders/             alarm scheduling, notifications, reboot/time-change receivers
└── ui/
    ├── AppViewModel.kt
    ├── Dial.kt              the custom rotary counter
    ├── Background.kt        aurora background, glass surface modifier
    ├── HomeScreen.kt        hero, search, portal cards, chapter list
    ├── ChapterScreen.kt     dhikr cards, progress, audio, copy, share
    ├── FocusScreen.kt       full-screen counting
    ├── SettingsSheet.kt
    ├── Common.kt / Labels.kt
    └── theme/Theme.kt       Material scheme plus extra "HUD" colours
```
