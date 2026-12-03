# Hisnulmuslim

An Android app for **Hisn al-Muslim (حصن المسلم, Fortress of the Muslim)**, built with Kotlin, Jetpack Compose and Material 3, using the public JSON API at hisnmuslim.com.

## Features

- All 132 chapters with search, plus quick-access cards for **Morning & Evening** and **Before Sleep**
- Arabic text in a large Naskh face with adjustable size, plus the English instruction and translation
- **Tasbih counter** on every dhikr: tap the card or the ring to count, with haptic feedback, a progress bar per chapter and a reset
- Audio recitation for each dhikr and for each whole chapter
- Favorites, copy and share
- English or Arabic (the Arabic mode switches the whole interface to right-to-left)
- Works offline for any chapter you have opened once (responses are cached on the device)
- Light and dark themes in an emerald and gold Material 3 palette, edge-to-edge layout, adaptive and themed icon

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

**GitHub:** push this folder to a GitHub repository. The included workflow (`.github/workflows/build.yml`) builds the debug and release APKs and attaches them to the run as a downloadable artifact.

The release build is signed with the debug key so it installs directly. Set up your own signing key before publishing to Google Play.

## Project layout

```
app/src/main/java/com/hisnulmuslim/app/
├── MainActivity.kt          navigation and RTL switching
├── data/
│   ├── HisnApi.kt           HTTP + JSON parsing (org.json, no extra libraries)
│   ├── HisnRepository.kt    cache-first, offline-capable loading
│   ├── Prefs.kt             language, favorites, text size, translation toggle
│   ├── AudioController.kt   MediaPlayer wrapper
│   └── Models.kt
└── ui/
    ├── AppViewModel.kt
    ├── HomeScreen.kt        chapter list, search, featured cards, favorites
    ├── ChapterScreen.kt     dhikr cards, counter, audio, copy, share
    ├── SettingsSheet.kt
    ├── Common.kt / Labels.kt
    └── theme/Theme.kt
```
