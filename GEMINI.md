# UNGKER (YoUNG KEeper for Recitation) - Development Guide

UNGKER is an open-source Android application designed to help teenagers manage excessive social media usage by integrating spiritual activities, specifically Quran recitation, as a prerequisite for app access.

## Project Overview

- **Core Mission:** Combat social media addiction through spiritual friction and discipline.
- **Main Technologies:** Kotlin, Jetpack Compose, Material 3, Accessibility Service, Foreground Service, SQLite.
- **Key Features:**
    - **App Blocking:** Monitors foreground apps and displays lock screens for restricted apps (social media/games).
    - **Spiritual Friction:** Users must complete Quran-related tasks (reading mushaf or verse games) to earn "credits" for social media access.
    - **Sholat Lock:** Automatically locks the device during prayer times to ensure focus on worship.
    - **Deep Friction:** Encourages mindfulness by asking for reasons before opening frequently used apps, with AI-powered responses.
    - **Gamification:** Features streaks, badges, and progress tracking for Quran reading.

## Architecture & Core Components

### 1. Accessibility Service (`UngkerAccessibilityService`)
The heart of the application. It monitors `TYPE_WINDOW_STATE_CHANGED` events to detect which app is in the foreground. It triggers the various lock screens based on:
- **Daily Credit:** If `remaining_credit` is 0.
- **Prayer Window:** If the current time is within a prayer time window.
- **Deep Friction:** If the app is frequently used and requires a "reason" to open.

### 2. Foreground Service (`UngkerService`)
Ensures the app remains active in the background and handles persistent notifications and potentially long-running monitoring tasks.

### 3. Localization (`LocaleManager`)
**CRITICAL:** UNGKER uses a custom localization system.
- **Usage:** Never hardcode strings or use standard `strings.xml` for UI text. Use `LocaleManager.L("key")` for simple strings or `LocaleManager.LF("key", args...)` for formatted strings.
- **Configuration:** Supported languages are English (`en`) and Indonesian (`id`).
- **Storage:** Keys and translations are mapped in `LocaleManager.kt`.

### 4. Credit System (`CreditUtils`)
Manages the "time currency" of the app.
- **Credits:** Added when a user completes a Quran session (`addCredit`).
- **Statistics:** Tracks total verses read and daily focus time.
- **Reset:** Daily resets are handled via `checkDailyReset`.

### 5. Prayer Time Logic (`Prayerutils`)
Calculates prayer times based on location (GPS or manual city selection) using Kemenag RI methods.

## Development Conventions

- **UI Framework:** Strictly use **Jetpack Compose** with Material 3 components.
- **Theme:** Follow colors and typography defined in `ui/theme/`.
- **Preferences:** All user settings and state are stored in `SharedPreferences` under the name `"UNGKER_PREF"`.
- **Permissions:** The app relies on several sensitive permissions:
    - `BIND_ACCESSIBILITY_SERVICE`: To detect apps.
    - `SYSTEM_ALERT_WINDOW`: To show lock screens over other apps.
    - `PACKAGE_USAGE_STATS`: For usage tracking.
    - `ACCESS_FINE_LOCATION`: For accurate prayer times.

## Building and Running

- **Assemble Debug:** `./gradlew assembleDebug`
- **Install on Device:** `./gradlew installDebug`
- **Custom APK Build:** `./gradlew copyApkToRoot` (Builds debug and copies the APK to the root directory as `UNGKER.apk`).
- **Testing:**
    - Unit Tests: `./gradlew test`
    - Instrumentation Tests: `./gradlew connectedAndroidTest`

## Key Files Summary

- `MainActivity.kt`: Entry point, handles navigation and onboarding.
- `UngkerAccessibilityService.kt`: Core blocking logic.
- `LocaleManager.kt`: Custom localization engine (Update this for new UI text).
- `CreditUtils.kt`: Usage credit management.
- `Mushaf.kt`: Quran reading screen and logic.
- `Quizzes.kt`: Verse puzzle logic.
- `Prayerutils.kt`: Prayer time calculations.
- `DeepFrictionActivity.kt`: AI-friction interaction screen.
