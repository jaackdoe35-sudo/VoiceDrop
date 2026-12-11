# VoiceDrop — Current Architecture

**Checkpoint:** 2026-12-11  
**Implementation status:** Audio PiP source implemented; CI run #305 passed on commit 75edb33938533877d660b048343e41b26c93fc78.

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

## Media library

- Android Storage Access Framework picker accepts audio and video sources.
- Import copies into app-private `filesDir/library`; import/copy/metadata work is dispatched to IO.
- A known provider-reported size is compared with usable storage while reserving 16 MiB. Unknown sizes are streamed with a fixed 64 KiB buffer; partial imports are removed on errors.
- Metadata includes MIME type, media kind, duration when readable, file size, and import timestamp.

## Audio playback

- Media3 ExoPlayer; video tracks are disabled and no video surface is attached.
- Playback is owned by a MediaSessionService; Compose connects through MediaController.
- Media item metadata includes the greeting title for system media controls.
- The UI binds its MediaController only while the Activity is STARTED and releases it at STOP; a later START reconnects and restores the current playback state and track list.
- Stop, delete, and no-audio error paths clear the player timeline; replay after completion reloads the selected item.
- Audio focus is handled by ExoPlayer. Playback is configured to pause when a headset disconnects and audio would otherwise route to the speaker.
- ExoPlayer local wake mode is enabled so the CPU can remain awake during screen-off playback while the MediaSessionService is foregrounded.
- Local wake mode is enabled with WAKE_LOCK permission so playback can continue when the screen is off while the media foreground service is active.
- Play/pause/resume/stop and seek controls are exposed.

## Service lifecycle implementation and verification boundary

Implemented source policy:
- MediaController connects only while the Activity is STARTED and is released at STOP.
- MediaSessionService owns the ExoPlayer independently of the Compose Activity.
- ExoPlayer handles audio focus and pauses when an audio route becomes noisy (for example, headset disconnect).
- Local wake mode is enabled for screen-off playback while the media foreground service is active.
- The media session exposes an app-opening PendingIntent and standard playback commands.
- Media3's default task-removal policy retains ongoing foreground playback and stops inactive playback. The explicit Stop control stops and clears the player.

Automated source coverage includes controller connection/reconnection, active-playback state retention, transient audio-focus loss/gain, notification session activity/commands, Activity recreation, and task-removal cleanup policy. Media3's headset-disconnect pause policy is configured in source; because Android protects ACTION_AUDIO_BECOMING_NOISY, this behavior must be verified by physically disconnecting a headset on the target device rather than forging the broadcast from an app test. CI run #305 passed on commit 75edb33938533877d660b048343e41b26c93fc78; physical-device behaviour remains unverified. Screen-off, actual notification-shade interaction, OS process death/reboot, and Android 16/HyperOS background execution still require target-device acceptance.

## Android PiP audio mini-player

- The Activity declares Android PiP support and uses automatic entry on Android 12+ plus a leave-hint fallback on Android 8–11.
- The PiP window shows compact Compose audio controls and system Play/Pause actions.
- Actions connect to the existing MediaSessionService and control its player; no second player or video surface is created.
- This is Android system PiP, not a draw-over-apps overlay. Redmi/HyperOS entry and action behaviour still require physical-device verification.

## Permission policy

Manifest currently declares:
- FOREGROUND_SERVICE;
- FOREGROUND_SERVICE_MEDIA_PLAYBACK;
- WAKE_LOCK.

It must not request:
- RECORD_AUDIO;
- INTERNET;
- broad storage/media access;
- contacts, SMS, phone, accessibility, notification-listener, or WhatsApp-private-storage permissions.

WAKE_LOCK exists solely for ExoPlayer's local wake mode. Re-check the merged manifest after relevant changes. Overlay permission is not implemented and is not required for the core workflow.

## Quality and processing

No EQ, denoising, loudness normalization, or other speech-processing feature is implemented or claimed. Define repeatable A/B criteria and prepare synthetic speech fixtures before selecting or enabling processing. Assess intelligibility, peak/clipping, distortion, artifacts, and latency. WhatsApp's microphone capture and processing remain outside VoiceDrop's control.

## Build, privacy, and cost policy

- Repository: jaackdoe35-sudo/VoiceDrop.
- Standard GitHub-hosted Ubuntu runners only; $0 budget.
- Workflow artifacts target seven-day retention.
- Never commit private/customer audio, secrets, credentials, or signing keys.
- Debug APK only until release-signing design is separately approved.

## Verification checkpoint

Run #62 succeeded at commit `d6f738ba1af8558131ed19ec34a8f47db03fd607`, including JVM tests, API 36 emulator instrumentation, WAV playback decoding, track policy checks, and merged-manifest permission gate.

The implementation changes after Run #62, including the current media library, audio focus, wake mode, responsive layout and new instrumentation tests, have not yet been CI-verified. No Redmi installation, split-screen, WhatsApp Messenger/Business recording, or target-device codec matrix has been completed.
