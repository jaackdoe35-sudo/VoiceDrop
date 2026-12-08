# VoiceDrop — Architecture Baseline

**Status:** Phase 2 foundation  
**Date:** 2026-12-08

## Application boundaries

VoiceDrop is an offline Android audio player. WhatsApp separately records the microphone using its own controls. The user manually starts/stops, reviews and sends any voice note. No WhatsApp API, private-storage access, UI automation, virtual microphone, or audio transmission is in scope.

## Selected foundation

| Area | Baseline |
|---|---|
| Language | Kotlin 2.5.0 |
| UI | Jetpack Compose + Material 3 |
| Android Gradle Plugin | 9.4.1 |
| Gradle Wrapper | 9.8.1 |
| Build JDK | 17 |
| compileSdk | 37.1 |
| targetSdk | 36 |
| minSdk | 26 |
| App ID | com.jaackdoe.voicedrop |
| Compose BOM | 2026.12.00 |
| Activity Compose | 1.13.0 |
| Runtime network | Not requested; no INTERNET permission in manifest |

AGP 9.4 supports API 37 and requires at least Gradle 9.6.0 and JDK 17. The selected Kotlin Gradle Plugin version is within its published AGP compatibility range. Gradle distribution checksum verification is required before builds.

References:
- https://kotlinlang.org/docs/gradle-configure-project.html
- https://developer.android.com/build/releases/agp-9-4-0-release-notes
- https://developer.android.com/build/releases/about-agp
- https://developer.android.com/develop/ui/compose/setup-compose-dependencies-and-compiler
- https://developer.android.com/jetpack/androidx/releases/test
- https://gradle.org/release-checksums/

## Planned feature architecture

- Import through Android Storage Access Framework.
- Copy selected audio to app-private storage; do not request broad storage access.
- Persist greeting title, display name, category, favourite, private file reference, media type, duration, and timestamps locally.
- Evaluate stable AndroidX Media3 for playback.
- Add foreground media playback service only if lifecycle tests show it is needed.
- Keep activity resizable for Android split-screen.
- Floating overlay is optional; require explicit user opt-in and retain split-screen fallback.
- Deleting a library item removes its app-private copy and metadata.

## Permission policy

The current manifest intentionally requests no permissions:
- No RECORD_AUDIO.
- No INTERNET.
- No contacts, SMS, phone, accessibility, notification-listener, or broad storage permissions.

Any future playback-service or overlay permission requires a separate justification and test. Inspect the merged manifest after Gradle build and before release.

## Build and release policy

- Public repository: jaackdoe35-sudo/VoiceDrop.
- Standard GitHub-hosted Ubuntu runners only; no larger runners or paid services.
- Workflow artifacts retained no more than 7 days.
- Never commit private/customer audio, secrets, credentials, or signing keys.
- Debug APK until release-signing design is separately approved.

## Current status

Implemented in source: native Android project, Compose shell, minimal manifest, wrapper files, initial UI smoke test. Build, test execution, merged-manifest inspection, APK installation and device testing remain pending.
