<div align="center">

# Math Fun!

**A native Android arithmetic practice app featuring procedural math drills, progressive speed challenges, and a PACT-aligned adaptive UI for phones and tablets.**

[![Platform](https://img.shields.io/badge/Platform-Android-3DDC84?style=flat-square&logo=android&logoColor=white)](https://developer.android.com/)
[![Language](https://img.shields.io/badge/Language-Java%2011-ED8B00?style=flat-square&logo=openjdk&logoColor=white)](https://openjdk.org/)
[![Min SDK](https://img.shields.io/badge/minSdk-24%20(Android%207.0)-0F9D58?style=flat-square)](https://apilevels.com/)
[![Target SDK](https://img.shields.io/badge/targetSdk-34%20(Android%2014)-1A73E8?style=flat-square)](https://apilevels.com/)
[![UI](https://img.shields.io/badge/UI-Material%203%20%2B%20ConstraintLayout-6750A4?style=flat-square&logo=materialdesign&logoColor=white)](https://m3.material.io/)

</div>

---

## Overview

**Math Fun!** (`my.edu.utar.individualasm`) is a lightweight, offline-first native Android learning game built in Java for early learners and quick mental-math practice. Every round is generated procedurally on-device—no static question banks or network calls required—combining visual counting, English number-word matching, and arithmetic pattern recognition into fast, replayable sessions.

Following a complete UI/UX overhaul grounded in the **PACT** (People, Activities, Contexts, Technologies) framework, the interface adapts seamlessly across handheld phones (portrait and landscape) and tablets (`sw600dp+`) with accessible touch targets, high-contrast Material 3 styling, and modern backward-compatible Android APIs.

---

## Key Features

- **Three Procedurally Generated Math Modes**
  - **Counting Fun**: Renders an animated, staggered fade-in `GridLayout` (up to 5 columns) using 40 emojis across 4 categories (animals, fruits, sports, and nature). Correct answers trigger a celebratory emoji bounce animation.
  - **Number Words (0–99)**: Displays a hero numeral and generates 4 unique English number-word choices—including compound hyphenated words (`twenty-one` through `ninety-nine`)—with smart layout switching so long words stay readable on phones.
  - **Missing Numbers**: Generates a 5-term arithmetic sequence with one randomly masked position (`?`) and 4 unique numeric choices.
- **Two Difficulty Levels**
  - **Easy (`0–10`)**: Counting `1–5` emojis, number words `0–10`, and step-of-1 sequences starting from `0–4`.
  - **Hard (`0–99`)**: Counting `5–19` emojis, number words `0–99`, and sequences with step `1–5` starting from `0–49`.
- **Progressive Speed Challenge (`30s` → `10s`)**
  - Each question runs on a smooth `16ms` (~60 fps) `CountDownTimer` synced to a color-graded progress bar and numeric readout (turning urgent red at `≤ 8s`).
  - Every **10 consecutive correct answers**, the per-question timer drops by `5s` down to a `10s` floor, accompanied by an animated **Speed Up** banner.
  - Round completion presents a summary modal with total score, accuracy percentage badge, and tiered emoji feedback (`🌟`, `😊`, `🙂`, `🌱`).
- **Lifecycle-Safe Pause & Resume Flow**
  - Pause via the HUD button, system Back gesture/button (`OnBackPressedDispatcher`), or automatically on app backgrounding (`onPause()`).
  - Preserves remaining time and pending question transitions cleanly, stops active audio, disables input underneath a scrimmed modal overlay, and offers **Keep Playing**, **Start Over**, and **Back to Home** actions.
- **Audiovisual & Haptic Feedback**
  - Dual `MediaPlayer` audio cues (`res/raw/correct_answer.mp3` and `wrong_answer.mp3`) with instant seek-to-start replay and safe lifecycle release in `onDestroy()`.
  - Wrong-answer button shake animation paired with API-level-guarded waveform haptics (`VibratorManager` on Android 12+ / API 31+, `Vibrator` + `VibrationEffect` on API 26–30, and safe fallback on API 24–25).

---

## UI/UX & PACT Design Rationale

The visual and layout refactoring applies a warm **"Tactile Classroom"** aesthetic (`#FFFBF2` canvas, Material 3 Light surfaces, color-coded mode accents) structured around the **PACT** usability framework:

| Dimension | Design Consideration | Implementation in Math Fun! |
| :--- | :--- | :--- |
| **People** | Early learners and casual players need fast visual scanning, forgiving hit targets, and encouraging feedback. | Consistent high-contrast Material 3 Light palette (preserved even when system dark mode is enabled via `values-night/themes.xml`), playful `casual` headers with legible `sans-serif-medium` numerals, `≥ 48dp` HUD buttons, `58dp`–`74dp` answer targets, and non-punitive feedback. |
| **Activities** | Short, focused recall drills requiring immediate visual separation between prompt, timer, and choices. | One-tap mode launch from a segmented difficulty home screen; dedicated top HUD (pause, mode/difficulty badge, streak pill, score pill), centered question stage, and immediate green/red visual + audio/haptic confirmation. |
| **Contexts** | Used one-handed on phones, rotated in landscape, or placed tabletop on shared classroom/home tablets. | Edge-to-edge immersive mode (`WindowInsetsControllerCompat` with transient swipe bars) reduces accidental system-bar taps; automatic pause on `onPause()` prevents unfair timeouts during interruptions. |
| **Technologies** | Broad Android device diversity (API 24–34, varied aspect ratios, and `sw600dp+` displays). | Qualified XML layouts (`layout/`, `layout-land/`, `layout-sw600dp/`), scaled dimension & boolean resources (`values/`, `values-land/`, `values-sw600dp/`), and Jetpack compatibility wrappers. |

### Adaptive Layout Architecture

| Resource Qualifier | Target Form Factor | Home Screen (`activity_main.xml`) | Gameplay Screen (`activity_game.xml`) | Dimension & Grid Scaling |
| :--- | :--- | :--- | :--- | :--- |
| `layout/` & `values/` | **Phone (Portrait)** | Scrollable header, full-width segmented difficulty card, and 3 vertically stacked mode cards. | Top HUD + timer bar, centered question stage, and bottom thumb-reachable answer deck. | `58dp` answer buttons, `34sp` emojis; `2×2` grid for numeric answers and `1×4` full-width stack for Number Words. |
| `layout-land/` & `values-land/` | **Phone (Landscape)** | Two-pane `44% / 56%` split: brand + difficulty on the left, scrollable mode cards on the right. | Compact top HUD with inline timer bar; `52% / 48%` side-by-side question stage and answer deck. | Compact heights (`52dp` buttons, `26sp` emojis) with `2×2` answer grids to eliminate vertical crowding. |
| `layout-sw600dp/` & `values-sw600dp/` | **Tablet (`≥ 600dp`)** | Centered hero header, width-capped difficulty card (`max 540dp`), and balanced 3-column mode grid (`max 960dp`). | Centered card (`max 1120dp`) with spacious HUD and `54% / 46%` split question stage and answer deck. | `isTablet = true`; `74dp` buttons, `80sp` hero numerals, `44sp` emojis, `440dp` modals, and `2×2` grids in all modes. |

---

## Screenshots & Preview

> Drop your captured emulator/device screenshots into `docs/screenshots/` using the filenames below (or update the paths) to populate the gallery.

### Phone Layouts

| Home (Portrait) | Gameplay — Counting Fun | Gameplay (Landscape) |
| :---: | :---: | :---: |
| ![Phone Home Portrait](docs/screenshots/phone-home-portrait.png) | ![Phone Gameplay Counting](docs/screenshots/phone-game-counting.png) | ![Phone Gameplay Landscape](docs/screenshots/phone-game-landscape.png) |
| *Segmented difficulty toggle & stacked mode cards* | *Thumb-reachable 2×2 answer deck & animated emoji grid* | *Two-pane split with inline HUD timer* |

### Tablet (`sw600dp`) Layouts

| Tablet Home (`sw600dp`) | Tablet Gameplay (`sw600dp`) | Pause / Round Complete Modal |
| :---: | :---: | :---: |
| ![Tablet Home](docs/screenshots/tablet-home.png) | ![Tablet Gameplay](docs/screenshots/tablet-game.png) | ![Game Over Modal](docs/screenshots/tablet-modal.png) |
| *3-column mode grid & width-capped difficulty selector* | *54% / 46% split stage & 74dp answer targets* | *Constrained modal card with score & accuracy badge* |

---

## Tech Stack & Architecture

### Core Stack

| Category | Technology / Version |
| :--- | :--- |
| **Language** | Java 11 (`sourceCompatibility` / `targetCompatibility`) |
| **Android SDK** | `minSdk 24` · `compileSdk 34` · `targetSdk 34` |
| **Build System** | Android Gradle Plugin `8.7.2` · Gradle Wrapper `9.7.1` · Version Catalog (`gradle/libs.versions.toml`) |
| **UI & Material** | `com.google.android.material:material:1.11.0`, `androidx.constraintlayout:constraintlayout:2.1.4`, `androidx.cardview:cardview:1.0.0` |
| **AndroidX Core** | `androidx.appcompat:appcompat:1.6.1`, `androidx.activity:activity:1.8.2` |
| **Testing** | JUnit `4.13.2`, AndroidX Test Ext JUnit `1.1.5`, Espresso Core `3.5.1` |

### Backward-Compatible Platform APIs

- **Immersive System Bars**: Uses `WindowCompat.setDecorFitsSystemWindows()` and `WindowInsetsControllerCompat` (`BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE`) across API 24–34 without deprecated `systemUiVisibility` flags.
- **Predictive-Ready Back Navigation**: Uses `OnBackPressedDispatcher` + `OnBackPressedCallback` in `GameActivity` instead of deprecated `onBackPressed()` overrides.
- **Version-Guarded Haptics**: Branches cleanly on `Build.VERSION.SDK_INT` between `VibratorManager` (API 31+) and `Vibrator` + `VibrationEffect.createWaveform()` (API 26–30), requiring only `android.permission.VIBRATE`.

### Project Structure

```text
Math-Fun/
├── app/
│   ├── build.gradle                              # App module config (Java 11, minSdk 24, targetSdk 34)
│   └── src/main/
│       ├── AndroidManifest.xml                   # Activities (MainActivity, GameActivity) & VIBRATE permission
│       ├── java/my/edu/utar/individualasm/
│       │   ├── MainActivity.java                 # Home launcher, difficulty selector & mode routing
│       │   └── GameActivity.java                 # Procedural generators, timer, streaks, audio, haptics & pause flow
│       └── res/
│           ├── color/                            # Difficulty selector text color state lists
│           ├── drawable/                         # Mode badges, pill HUDs, vector icons, timer & button states
│           ├── layout/                           # Phone portrait screens, answer item, pause & game-over modals
│           ├── layout-land/                      # Phone landscape two-pane home & gameplay layouts
│           ├── layout-sw600dp/                   # Tablet 3-column home & 54/46 split gameplay layouts
│           ├── raw/                              # correct_answer.mp3 & wrong_answer.mp3 audio cues
│           ├── values/                           # Base colors, strings, dimens, Material 3 themes & isTablet=false
│           ├── values-land/                      # Landscape-tuned dimensions
│           ├── values-night/                     # Consistent bright classroom theme override
│           └── values-sw600dp/                   # Tablet-scaled dimensions & isTablet=true
├── gradle/
│   └── libs.versions.toml                        # Centralized dependency & plugin version catalog
├── build.gradle
└── settings.gradle
```

---

## Getting Started

### Prerequisites

- **Android Studio** (Ladybug or newer recommended for AGP `8.7.2`)
- **JDK 11+** (bundled with Android Studio)
- **Android SDK Platform 34** and an emulator or physical device running **Android 7.0 (API 24)+**

### Build & Run

1. **Clone the repository**
   ```bash
   git clone https://github.com/AMOLEDArekkusu/Math-Fun.git
   cd Math-Fun
   ```

2. **Open in Android Studio**
   - Select **File → Open** and choose the `Math-Fun` directory.
   - Wait for Gradle sync to finish resolving dependencies from `gradle/libs.versions.toml`.
   - Select a Phone or Tablet AVD (or connected device) and click **Run** (`Shift + F10`).

3. **Or build from the command line**
   ```bash
   # Windows
   .\gradlew.bat assembleDebug

   # macOS / Linux
   ./gradlew assembleDebug
   ```
   To install directly onto a connected device or running emulator:
   ```bash
   ./gradlew installDebug
   ```

---

## Author & License

**Author:** [AMOLEDArekkusu](https://github.com/AMOLEDArekkusu)

> *Math Fun!* originally began as an individual university mobile application assignment (Universiti Tunku Abdul Rahman — `my.edu.utar.individualasm`) and was subsequently refactored with a Material 3 UI overhaul, PACT-aligned phone/tablet responsiveness, and modern backward-compatible Android APIs for portfolio readiness.

**License:** No license file is currently included in this repository. All rights reserved unless a license is added later.
