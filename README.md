# Hisnulmuslim

An Android app for **Hisn al-Muslim (حصن المسلم, Fortress of the Muslim)**, built with Kotlin, Jetpack Compose and Material 3, using the public JSON API at hisnmuslim.com.

## Design

A dark-first, "instrument panel" look: an aurora gradient over a faint eight-pointed-star lattice, frosted-glass cards with gradient edge light, neon mint / cyan / gold accents and monospace read-outs. A light theme and an automatic mode are available in Settings.

### The dial

Every dhikr has a custom rotary counter, drawn on a Compose `Canvas` (`ui/Dial.kt`):

- an outer ring of ticks that light up one by one, with longer ticks every 3rd / 5th / 10th
- a glowing sweep arc with a bright knob riding its tip
- a glass centre showing the count, which becomes a gold check when the dhikr is complete
- an expanding pulse ring, a small press animation and haptic feedback on every count
- **tap** to count; in **Focus mode** you can also **spin the dial clockwise** to count

**Focus mode** (the expand icon on a card) shows one dhikr at a time with a large dial, moves on automatically when you finish, and keeps the screen awake.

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

The release build is signed with the debug key so it installs directly. Set up your own signing key before publishing to Google Play.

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
