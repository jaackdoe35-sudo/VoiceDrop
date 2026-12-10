# VoiceDrop

**Android application:** offline audio player for prerecorded greetings  
**Repository:** https://github.com/jaackdoe35-sudo/VoiceDrop  
**Target device:** Redmi Note 14 4G · Android 16 · HyperOS 3  
**Budget:** $0 — standard GitHub-hosted runners only

> **Current status: implementation in progress. Not ready for device or WhatsApp acceptance.** Core media import, library, audio-only playback, media-session service, responsive UI, and optional speech-clarity processing are implemented in source. Current branch CI Run #166 passed on `a764cbd756bca4830205fe7e85f489b71a76d0f6`: JVM unit tests, 30 API 36 emulator instrumentation tests, debug APK assembly, and the merged-manifest permission gate. Physical-device, codec-matrix, lifecycle-interruption, WhatsApp, and audio A/B acceptance remain outstanding.

## Purpose and operating model

VoiceDrop imports local audio and video. Audio files play normally; video files are used only as audio sources, with video tracks disabled and no video surface. WhatsApp independently records sound through its own microphone and controls.

Intended workflow:
1. Open a chat in WhatsApp Messenger or WhatsApp Business.
2. Put WhatsApp and VoiceDrop into Android split-screen.
3. Start and lock WhatsApp's voice-note recording manually.
4. Play the selected greeting in VoiceDrop.
5. Stop, review, and send the recording manually in WhatsApp.

VoiceDrop does not record microphone audio, send messages, automate WhatsApp, or access WhatsApp's private data. The user's earlier same-phone playback observation is a manual baseline only; it is not an app acceptance result.

## Implemented source

- System document picker for audio/video; media copied into app-private storage.
- Local media metadata: MIME type, kind, duration where readable, file size, and import timestamp. Generated UUID-based private filenames are validated; corrupt saved metadata is surfaced without silently replacing the index.
- Search, sorting, favourites, category assignment, filtering, rename and delete. Initial library loading and UI-triggered mutations/refreshes run off the main UI thread.
- Large-file storage checks and partial-import cleanup.
- SHA-256 calculation for stored media.
- Media3 ExoPlayer; video tracks disabled; multiple audio tracks can be selected.
- Play, pause, resume, stop, seek, volume, playback progress and error states. The bottom player targets the selected greeting and identifies a different item that is still playing.
- MediaSessionService and MediaController; notification tap opens VoiceDrop; task removal stops playback; audio focus, noisy-route pause, screen-off playback support, and lifecycle-aware controller binding.
- Compact-window layout changes and a category-management dialog for narrow split-screen windows.
- Optional experimental speech-clarity EQ, OFF by default. It applies a gentle 90 Hz high-pass, a 1.5 dB presence lift around 2.6 kHz, and a soft peak limiter to PCM playback. It does not denoise, remove room echo, or control WhatsApp's microphone. Unit-DSP test source has been added; its unit tests are included in the current passing CI run. No audible benefit is claimed.

## Phase gates

| Phase | Scope | Current status |
|---|---|---|
| 0 | Repository, documentation, cost controls | Documentation established; account-specific billing/quota remains UNKNOWN |
| 1 | Requirements and test traceability | COMPLETE |
| 2 | Android project foundation | Current debug APK assembles in Run #166; target Redmi install/launch deferred |
| 3 | CI pipeline | PASS in Run #166 on `a764cbd`; standard Ubuntu runner and seven-day artifacts |
| 4 | Media-source architecture and detection | Implemented in source; target-device codec matrix remains deferred |
| 5 | Import and local library | Implemented in source, including incremental storage-budget enforcement; automated repository/emulator coverage passes in Run #166; target-device cases deferred |
| 6 | Audio-only playback and controls | Implemented in source; audio decode, malformed media, video-only rejection, multi-track selection, and track policy tests pass in Run #166 |
| 7 | Playback clarity | Experimental preset implemented in source, off by default; DSP unit tests pass in Run #166; A/B benefit not established |
| 8 | Background playback lifecycle | Service, focus, noisy-route, wake mode and lifecycle-aware controller source implemented; service connection/reconnection and playback tests pass in Run #166; focus/notification/process lifecycle acceptance remains |
| 9 | Split-screen workflow | Compact/resizable UI and category/library controls implemented; compact UI and library UI tests pass in Run #166; target split-screen and WhatsApp acceptance deferred |
| 10 | Reliability and format regression | 30 API 36 instrumentation tests and JVM tests pass in Run #166; full device format/lifecycle/quality regression remains deferred |
| 11 | Optional floating playback control | Not started; not required for core split-screen workflow |
| 12 | Final packaging and handover | debug APK artifact produced by Run #166; final handover waits for remaining implementation and device acceptance |

A phase is not complete merely because source code exists. The phase map is tracked in [docs/PROJECT_STATE.md](docs/PROJECT_STATE.md). Requirements are in [docs/REQUIREMENTS.md](docs/REQUIREMENTS.md), and planned evidence is in [docs/TEST_PLAN.md](docs/TEST_PLAN.md).

## Speech-clarity preset

The experimental preset is deliberately optional and defaults to OFF. Its processing is in the PCM playback path; it does not modify imported files. The EQ is a heuristic starting point, not a verified improvement. Keep it off if it makes a recording harsher, quieter, distorted, or less intelligible. The device A/B comparison remains a later acceptance activity after implementation phases are complete.

## Privacy and permissions

- Offline runtime; no backend, account, analytics, ads, telemetry, or INTERNET permission.
- No RECORD_AUDIO, broad storage, contacts, SMS, accessibility, or WhatsApp-private-storage permission.
- FOREGROUND_SERVICE, FOREGROUND_SERVICE_MEDIA_PLAYBACK, and WAKE_LOCK are used for the media playback service and screen-off playback.
- No virtual microphone, root, Shizuku, ADB requirement, or WhatsApp automation.
- Never commit private/customer audio, credentials, tokens, or signing keys.

## Build

The project uses Kotlin, Jetpack Compose, AndroidX Media3, JDK 17, Gradle wrapper, compileSdk 37.1, targetSdk 36 and minSdk 26.

CI uses standard GitHub-hosted Ubuntu runners. Artifacts target seven-day retention. Do not enable paid runners, paid overages, or paid services. Account-specific Actions quota and billing controls must be checked by the repository owner.

## Verification boundary

**Current verified run:** [Run #166](https://github.com/jaackdoe35-sudo/VoiceDrop/actions/runs/48532544207), commit `a764cbd756bca4830205fe7e85f489b71a76d0f6`. JVM tests passed; 30 API 36 emulator instrumentation tests passed with 0 failures; debug APK assembled; merged-manifest permission allowlist passed. The debug APK and verification artifacts were uploaded with seven-day retention.

This is automated CI evidence, not target-device evidence. Redmi installation, device codec compatibility, focus/interruption behavior, split-screen, WhatsApp Messenger/Business recording, and the speech-clarity A/B comparison remain NOT RUN. Do not start physical-device or WhatsApp acceptance until implementation phases are complete.
