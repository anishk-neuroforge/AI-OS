# AI OS

A native Android home launcher built from scratch with Kotlin, Jetpack Compose Material 3, and Coroutines. The visual system uses an airy mesh background, white glass cards, diffused shadows, and a luminous animated assistant sphere.

## Build

Use **JDK 17**, Android SDK **34**, and Build Tools **34.0.0**. The project pins Kotlin 1.9.24, Compose compiler 1.5.14, Compose BOM 2024.06.00, Android Gradle Plugin 8.5.2, and Gradle 8.11.1. Minimum Android version: 8.0 / API 26. Compile and target SDK: 34.

Open this directory in Android Studio and let it install the required SDK components. Or configure `ANDROID_HOME` and run:

```powershell
.\gradlew.bat assembleDebug testDebugUnitTest lintDebug
```

On macOS/Linux:

```sh
chmod +x gradlew
./gradlew assembleDebug testDebugUnitTest lintDebug
```

The first build needs Internet access to download the pinned dependencies. The complete wrapper is included: `gradlew`, `gradlew.bat`, `gradle-wrapper.jar`, and `gradle-wrapper.properties`. The distribution has SHA-256 verification enabled.

APK output: `app/build/outputs/apk/debug/app-debug.apk`.

## GitHub APK builder

Upload the **contents of this directory**, including `.github`, to the root of a GitHub repository. The workflow runs on push, pull request, or **Actions → Build Android APK → Run workflow**. It installs Java 17 and Android 34, validates the wrapper, assembles the APK, runs unit tests and Android lint, and uploads the APK under **AI-OS-debug-apk**. Download that artifact, extract it, and install `app-debug.apk` on your phone.

Device tests can be run separately with an emulator or connected phone:

```sh
./gradlew connectedDebugAndroidTest
```

## Use

- Open AI OS, tap the top-right app drawer button, then **Set as home**. You can also choose AI OS under Android Settings → Default apps → Home app.
- Tap **Grant** on the calendar card to allow calendar access. If Android has stopped showing permission prompts, the button opens app settings.
- Tap the live context card and enable **AI OS live context** to display the latest active notification title and its app. Notification data stays in memory and is never uploaded or written to disk.
- Search in the bottom pill to get instant app launch chips. The keyboard Search action opens the first matching app, or forwards text to the system assistant when there is no match.
- Tap the orb for the installed voice assistant. Hold it for ChatGPT. If ChatGPT is absent, the browser opens `https://chatgpt.com`.
- Open the drawer through the top-right button, the **All Apps** chip, or an upward swipe on the home background/header or outer margins. Swipe through the body of the page to scroll on smaller screens.
- Long press any app icon for Android App Info. Managed-profile apps retain their correct profile identity and have a small work badge.
- **Edit** opens your clock's alarms; **+ Alarm** opens alarm creation. The alarm card reads Android's actual next alarm.
- Press Home to close the drawer, clear search, dismiss the keyboard, and return to the top of the home page.

Assistant functionality is provided by apps installed on your device. AI OS does not include an embedded LLM or claim to generate AI responses itself. Handling typed assistant text depends on the installed assistant.

## Structure

| Location | Purpose |
| --- | --- |
| `MainActivity.kt` | Home intent handling and transparent edge-to-edge system bars |
| `ui/NeuralHome.kt` | Responsive home layout, background gestures, pinned search dock |
| `ui/ThinkingOrb.kt` | Filled multi-layer sphere, breathing animation, 400 ms pulse, gestures |
| `ui/Components.kt`, `ui/Theme.kt` | Shared glass cards, pills, app tiles, typography, color system |
| `ui/ContextCards.kt` | Battery arc, clock, calendar, notifications, alarms |
| `ui/AppDrawer.kt` | Full app sheet, search, stable four-column grid |
| `data/LauncherRepository.kt` | IO-based app and calendar loading; alarm and role state |
| `data/LauncherViewModel.kt` | Lifecycle-aware flows, battery receiver, package callbacks, system updates |
| `data/LauncherNotificationListener.kt` | In-memory latest active notification context |
| `platform/LauncherActions.kt` | Exception-protected external intents and fallback chains |
| `domain/LauncherLogic.kt` | Pure search, suggestions, greeting, and battery calculations |

## Behavior and limits

The background is painted before any insets, covering the entire physical screen. The dock applies IME and navigation-bar insets; content padding follows the dock's measured height so cards can be scrolled clear of it. Android can reserve navigation affordances on some older versions and OEM skins, so final appearance should be verified on the target phone.

Apps and scaled icons load on `Dispatchers.IO`. LauncherApps package callbacks refresh installed apps. Battery state uses the sticky battery broadcast. The clock updates each second while subscribed and respects the system's 12/24-hour setting and timezone. Calendar, notification access, default-home state, and next alarm refresh when returning home and every minute while the activity is resumed. Calendar and next-alarm changes also request a refresh.

Calendar reads include future rows from `CalendarContract.Events` and recurring occurrences expanded through `CalendarContract.Instances` for the next 30 days. Declined, canceled, and hidden-calendar events are excluded. A recurring series whose original start is in the past and whose next occurrence is more than 30 days away is outside that expansion window.

Calendar and notification access are optional. No microphone permission is needed by the launcher because voice recognition is delegated to the selected assistant. There are no analytics, remote APIs, or Internet permission in the launcher. Web access occurs through the browser fallback.

## Verification

See `VERIFICATION.md` for the checks actually completed in the creation environment and the remaining Android build/device checks. An emulator smoke test and four domain unit tests are included. A source review or passing unit tests cannot establish that an Android app is bug-free on every device.
