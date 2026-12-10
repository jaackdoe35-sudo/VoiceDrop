# VoiceDrop — Current Architecture

**Checkpoint:** 2026-12-10  
**Implementation status:** Active; not ready for device acceptance.

## Application boundaries

VoiceDrop is an offline Android audio player. WhatsApp independently records microphone audio using its own controls. The user manually starts/stops, reviews, and sends voice notes. No WhatsApp API, private-storage access, UI automation, virtual microphone, or automatic audio transmission is in scope.

## Foundation

| Area | Selected implementation |
|---|---|
| Language | Kotlin |
| UI | Jetpack Compose + Material 3 |
| Build | Android Gradle Plugin 9.4.1; Gradle 9.8.1; JDK 17 |
| SDK | compileSdk 37.1; targetSdk 36; minSdk 26 |
| App ID | com.jaackdoe.voicedrop |
| Playback | AndroidX Media3 ExoPlayer + MediaSessionService |
| Local data | App-private media files + SharedPreferences JSON metadata |
| Runtime network | None requested |

## Implemented source architecture

- Android Storage Access Framework document picker accepts audio and video sources.
- Selected bytes are copied into app-private `filesDir/library`; metadata remains local.
- Repository supports import, listing, update, delete, and SHA-256 calculation.
- Media type detection uses MIME type and extension as classification hints only. It does not guarantee codec support.
- Media3 ExoPlayer is configured with video tracks disabled. No video surface is attached.
- `VoiceDropPlaybackService` owns the player and a MediaSession; the Compose UI connects through a MediaController.
- UI includes search, category assignment/filtering, favourites, import, deletion, play/pause/resume/stop, seeking, and volume.
- Multi-audio-track selection UI has been added; this newest code still requires CI and dedicated selection tests.
- Activity is marked resizable for split-screen use.

## Playback and service lifecycle

The playback service is declared as a media-playback foreground service and requests the corresponding Android foreground-service permissions. This is an implementation baseline, not proof that lifecycle handling is complete.

Outstanding implementation work:
- Exercise MediaController binding and service teardown paths, including failure and recreation.
- Define behavior for audio focus, interruptions, screen lock, notification controls, and process death.
- Verify player ownership and release behavior under all service/activity lifecycle transitions.
- Add automated tests for pause/resume/stop, service binding, and playback state synchronization.

## Permission policy

Current manifest includes foreground media playback service permissions only. It must not request:
- RECORD_AUDIO;
- INTERNET;
- broad storage/media access;
- contacts, SMS, phone, accessibility, notification-listener, or WhatsApp-private-storage permissions.

Re-check the merged manifest after every relevant change. Overlay permission is not implemented and is not required for the core workflow.

## Quality and processing

No EQ, denoising, loudness normalization, or other signal processing is currently claimed as implemented. Any such feature must be justified by repeatable synthetic speech A/B measurements of intelligibility, peak/clipping, distortion, artifacts, and latency. WhatsApp's microphone capture and processing remain outside VoiceDrop's control.

## Build, privacy, and cost policy

- Repository: jaackdoe35-sudo/VoiceDrop.
- Standard GitHub-hosted Ubuntu runners only; $0 budget.
- Workflow artifacts target seven-day retention.
- Never commit private/customer audio, secrets, credentials, or signing keys.
- Debug APK only until release-signing design is separately approved.

## Verification checkpoint

Run #62 succeeded at commit `d6f738ba1af8558131ed19ec34a8f47db03fd607`, including JVM tests, API 36 emulator instrumentation, WAV playback decoding, track policy checks, and merged-manifest permission gate.

Subsequent source commits `aace884` (multi-track UI) and `6b1db29` (library filtering) have not yet been CI-verified. Do not treat Run #62 as verification of these later commits.

No physical Redmi installation, split-screen test, WhatsApp Messenger/Business recording test, or device codec matrix has been completed. These are acceptance stages after implementation is complete, not current next steps.
