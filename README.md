# VoiceDrop

**Android application:** offline audio player for prerecorded greetings  
**Repository:** https://github.com/jaackdoe35-sudo/VoiceDrop  
**Target device:** Redmi Note 14 4G · Android 16 · HyperOS 3  
**Budget:** $0 — standard GitHub-hosted runners only

> **Current status: implementation in progress. Not ready for device or WhatsApp acceptance.** Core media import, library, playback, media-session service, and responsive UI source exist. An optional speech-clarity preset has now been added to the playback pipeline. Several phases still need implementation completion and source-level coverage. The latest successful CI result is Run #62 at an older commit; it does not verify the current source.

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
- Optional experimental speech-clarity EQ, OFF by default. It applies a gentle 90 Hz high-pass, a 1.5 dB presence lift around 2.6 kHz, and a soft peak limiter to PCM playback. It does not denoise, remove room echo, or control WhatsApp's microphone. Unit-test source has been added, but no result is claimed.

## Phase gates

| Phase | Scope | Current status |
|---|---|---|
| 0 | Repository, documentation, cost controls | Documentation established; account-specific billing/quota remains UNKNOWN |
| 1 | Requirements and test traceability | COMPLETE |
| 2 | Android project foundation | Prior CI baseline passed; target Redmi install/launch not done |
| 3 | CI pipeline | Configured; latest source changes not yet covered by a successful run |
| 4 | Media-source architecture and detection | Implemented in source; target-device codec matrix remains deferred |
| 5 | Import and local library | Implemented in source, including incremental storage-budget enforcement; test source added, not run |
| 6 | Audio-only playback and controls | Implemented in source, including multi-track selection and no-audio handling; test source added, not run |
| 7 | Playback clarity | Experimental preset implemented in source, off by default; DSP test source added, not run; A/B benefit not established |
| 8 | Background playback lifecycle | Service, focus, noisy-route, wake mode and lifecycle-aware controller source implemented; lifecycle test source added, not run |
| 9 | Split-screen workflow | Compact/resizable UI and category/library controls implemented; UI test source added, not run; WhatsApp acceptance deferred |
| 10 | Reliability and format regression | Regression matrix and automated test source prepared; execution deferred until implementation is complete |
| 11 | Optional floating playback control | Not started; not required for core split-screen workflow |
| 12 | Final packaging and handover | CI artifact path exists; final package deferred until implementation and verification gates are complete |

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

Run #62 passed JVM tests, API 36 emulator instrumentation, WAV decoding, audio-only track policy checks, and the merged-manifest permission gate at commit `d6f738ba1af8558131ed19ec34a8f47db03fd607`. It predates the later library, service, responsive UI, and speech-clarity changes.

No claim is made that the current source has passed a build, emulator test, Redmi installation, split-screen test, or WhatsApp recording test. Do not start physical-device or WhatsApp acceptance until implementation phases are complete.
