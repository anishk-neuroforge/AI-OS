# Verification record

Checked on 2 December 2026.

| Check | Result |
| --- | --- |
| Domain unit tests | **Passed: 4 tests**, run with JUnit 4.13.2 on Java 17 |
| Kotlin language compatibility for tested domain code | Compiled with Kotlin language/API level 1.9 using the available Kotlin 2.0.20 command-line compiler |
| All Kotlin sources and Kotlin Gradle scripts | Parsed with the Kotlin compiler PSI parser: **18 files, zero syntax errors** |
| Android manifest and resource XML | **7 files parsed successfully** |
| Gradle wrapper | Real 43,583-byte JAR included with both wrapper scripts |
| Wrapper JAR integrity | SHA-256 matches Gradle's published 8.11.1 checksum |
| Gradle distribution | Pinned to 8.11.1 with official SHA-256 verification |
| Unfinished-code placeholders | None found |
| Manifest, SDK, source-structure checks | `tools/verify-source.ps1` included and run |
| Android APK compilation | **Blocked before app compilation**: build repositories could not be reached in the restricted execution environment; AGP 8.5.2 could not be resolved |
| Android lint and Gradle test task | Not run because Android Gradle plugin resolution was blocked |
| Emulator/device smoke test | Included, not run; no usable emulator or connected test device was available |
| Runtime layout, gestures, IME, permission behavior | Source-reviewed; requires confirmation on an Android device |

## What the tests cover

Battery calculations include missing readings, zero scale, empty/full batteries, non-100 scales, and overflow-sized vendor values. Search tests cover accents, case, extra spaces, package names, and multiple terms. Other tests check greeting boundaries and time-dependent suggestion priorities. The instrumentation smoke test covers home visibility, typed search, clearing input, and opening/closing the drawer.

## Build status

No APK is included in this delivery because the Android build could not complete here. Successful source parsing and domain tests do not verify Android imports, Compose compilation, or device behavior. The included GitHub Actions workflow performs `assembleDebug`, `testDebugUnitTest`, and `lintDebug` on a standard runner with repository access. Run that workflow before treating this as an installable or fully verified release.

The local build first encountered a restricted loopback connection to its Gradle daemon. A direct Java 17 Gradle invocation ran in-process and reached project configuration; it then stopped at dependency resolution for `com.android.application:8.5.2`. The project keeps the standard wrapper and build configuration for normal Android Studio and CI use.

## Device acceptance checks

Before a release, check gesture and three-button navigation, landscape, a small display, increased font scale, keyboard open/close, repeated Home presses, denied and revoked calendar access, notification-listener enable/disable, a device without a voice assistant or clock handler, unavailable ChatGPT/browser fallbacks, package install/removal, and a paused managed profile. Test at least Android 8, 10, and 14 and the intended phone's Android version/OEM skin.

## References used for implementation

- Android Compose/Kotlin compatibility: https://developer.android.com/jetpack/androidx/releases/compose-kotlin
- LauncherApps: https://developer.android.com/reference/android/content/pm/LauncherApps
- Calendar recurrence: https://developer.android.com/reference/android/provider/CalendarContract.Instances
- Official wrapper and distribution checksums: https://gradle.org/release-checksums/
