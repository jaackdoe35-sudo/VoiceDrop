# VoiceDrop — Project State

**Checkpoint:** 2026-12-10 00:28 UTC  
**Repository:** https://github.com/jaackdoe35-sudo/VoiceDrop  
**Branch:** `main`  
**Latest repository commit:** `2fac6b791f211cc119fcaf628fe841b4ca36cb41` (test-plan documentation refresh)
**Latest feature commit:** `6b1db2964cee576ab2d24ee2630357c67f17e842`  
**Target:** Redmi Note 14 4G · Android 16 · HyperOS 3  
**Budget:** $0; standard GitHub-hosted runners only.

## Executive status

VoiceDrop is in active implementation. It is **not ready for user/device acceptance testing**. The latest successful full CI run is Run #62 at commit `d6f738ba1af8558131ed19ec34a8f47db03fd607`. Two subsequent feature commits add multi-audio-track selection and library search/category/favourite filtering; those later commits have not yet been verified by CI.

Do not treat a successful CI build as completion of the product phases. Continue implementing the planned phases and their automated coverage before requesting physical-device/WhatsApp acceptance testing.

## Verified implementation

- Native Kotlin/Jetpack Compose Android application shell.
- System document picker accepts audio and video MIME types.
- Imported files are copied to app-private `filesDir/library`; metadata is persisted locally in SharedPreferences JSON.
- Repository supports list/import/update/delete and SHA-256 calculation.
- Media type detector classifies common audio/video MIME types and extensions.
- Library UI supports search, category assignment/filtering, favourites/filtering, selection, deletion, and playback controls.
- Media3 ExoPlayer policy disables video tracks; no video surface is attached.
- Playback runs through a Media3 `MediaSessionService` and `MediaController`, decoupling player lifetime from the Compose screen.
- Audio-track selection UI has been added for multiple supported audio tracks.
- Manifest declares foreground media-playback service permissions; no microphone, internet, broad storage, contacts, SMS, or WhatsApp automation permissions are requested.
- CI workflow runs JVM unit tests, API 36 emulator instrumentation, merged-manifest permission gate, and uploads debug APKs/reports with seven-day retention.

## Latest commits

| Commit | Change | Verification |
|---|---|---|
| `c182a30` | Add standalone instrumentation diagnostics script | Followed by workflow fix |
| `eed4098` | Replace inline emulator shell block with script call | Run #61 failed at actual instrumentation test |
| `d6f738b` | Fix ExoPlayer test access on application/main thread | Run #62 SUCCESS |
| `aace884` | Add multiple audio-track selection UI | CI not yet run for this commit |
| `6b1db29` | Add library search, category filters, and favourites filter | Latest commit; CI not yet run for this commit |

## CI evidence

### Run #62 — latest successful CI evidence

- URL: https://github.com/jaackdoe35-sudo/VoiceDrop/actions/runs/48437991166
- Run ID: `48437991166`
- Commit: `d6f738ba1af8558131ed19ec34a8f47db03fd607`
- Conclusion: SUCCESS.
- JVM unit tests: PASS.
- API 36 emulator instrumentation: PASS.
- Audio-only PCM WAV decoding test: PASS.
- Audio-only track policy tests: PASS.
- Repository import/persistence/delete/integrity tests present in suite: PASS.
- Merged-manifest permission gate: PASS.
- Debug APK and verification artifacts uploaded.
- APK artifact ID: `16350278857`; expires 2026-12-17 00:17 UTC.
- Verification artifact ID: `16350078664`; expires 2026-12-17 00:17 UTC.

Run #62 predates commits `aace884` and `6b1db29`; it does not verify those later changes. Documentation commits after `6b1db29` update status/architecture/test planning only and do not add runtime code.

## Phase gates

Phase labels below distinguish source implementation from completed acceptance. A phase is not accepted merely because source code exists.

| Phase | Scope | Current status |
|---|---|---|
| 0 | Repository, docs, cost controls | Repository and $0 policy documented; account-specific Actions billing/quota settings remain owner-side UNKNOWN |
| 1 | Requirements and test traceability | COMPLETE |
| 2 | Android foundation | Source and API 36 build/emulator baseline verified; Redmi install/launch not run |
| 3 | CI pipeline | Operational; Run #62 passed. Later feature commits await CI |
| 4 | Media-source architecture/type detection | IMPLEMENTED IN SOURCE; actual device codec matrix and multiple/no-audio media edge cases pending |
| 5 | Import and local library | IMPLEMENTED IN SOURCE; automated tests passed at Run #62; new library filter UI awaits CI |
| 6 | Audio-only playback and controls | CORE IMPLEMENTED; WAV decoding and video-track policy passed Run #62; multi-track selector awaits CI and dedicated coverage |
| 7 | Playback clarity/audio quality | NOT IMPLEMENTED beyond playback volume control; requires a repeatable measurement method before any EQ/processing is selected |
| 8 | Background playback lifecycle | MediaSessionService/MediaController implementation present; lifecycle, interruption, notification, and process-death coverage pending |
| 9 | Split-screen and WhatsApp workflow | NOT IMPLEMENTED/NOT ACCEPTED; app resizable, but narrow-layout polish and both WhatsApp variants' manual workflow remain pending |
| 10 | Format, quality, and reliability regression | NOT STARTED |
| 11 | Optional floating playback control | NOT STARTED; split-screen remains fallback |
| 12 | Final packaging and handover | NOT STARTED; debug artifact exists from earlier CI, but final package must follow completion of phases |

## Remaining implementation work (in sequence)

1. Run CI against latest `6b1db29`; correct compile/test failures before expanding further.
2. Add dedicated instrumentation coverage for multi-audio-track discovery/selection, no-audio video, player stop/resume, service binding/release, and background lifecycle.
3. Complete playback-service interruption handling, notification behavior, and service lifecycle policy; ensure there is no player ownership/release race between service and UI controller.
4. Complete import/library behavior: metadata duration, category creation/management, sorting, robust error states, and large-file handling.
5. Improve split-screen layout and complete accessible playback controls; verify responsive layout in automated UI tests.
6. Implement Phase 7 only after defining measurable A/B criteria and synthetic speech fixtures. Do not add speculative audio processing or claim quality improvement without evidence.
7. Evaluate optional overlay feasibility without making it a dependency of the core workflow.
8. Add the complete regression matrix and update this file after each phase.

Only after implementation and automated verification are stable should the physical Redmi/WhatsApp acceptance stage begin.

## VERIFIED / UNVERIFIED / UNKNOWN

### VERIFIED
- Public repository `jaackdoe35-sudo/VoiceDrop`, default branch `main`.
- Run #62 passed at commit `d6f738b`, including API 36 emulator instrumentation and manifest permission gate.
- Run #62 produced debug APK artifacts.
- Source currently contains import/library, audio-only playback, MediaSessionService, multi-track selector, search and category/favourite filters.
- Latest two UI feature commits are `aace884` and `6b1db29`.

### UNVERIFIED
- Compilation and tests for commits `aace884` and `6b1db29`.
- Multiple-audio-track selection actually switches playback correctly.
- Background service reliability across focus loss, screen lock, process recreation, and Android 16/HyperOS restrictions.
- Responsive split-screen behavior.
- Actual playback/capture with WhatsApp Messenger and WhatsApp Business.
- Target Redmi installation, codec compatibility, and recorded audio quality.
- Optional overlay feasibility.

### UNKNOWN
- Account-specific GitHub Actions quota/billing state.
- Which codecs the target device can decode reliably across actual user media.

## Cost, privacy, and scope constraints

- $0 budget; standard GitHub-hosted Ubuntu runners only.
- No paid services, larger runners, or paid overages.
- Offline runtime; no backend, analytics, ads, telemetry, or internet permission.
- No microphone permission, virtual microphone, WhatsApp API, private WhatsApp storage access, or automated sending.
- Never commit private/customer audio, credentials, tokens, or signing keys.
- CI artifacts target seven-day retention.

## Resume checkpoint

**Current phase:** implementation, Phases 4–9.  
**Last successful full CI checkpoint:** Run #62 at `d6f738b`.  
**Latest feature source:** `6b1db29` (not yet CI-verified). Latest repository commit is `2fac6b7`, a documentation-only status update.  
**Do not start physical-device testing yet.** First verify the latest commits, complete multi-track and service lifecycle coverage, and finish the remaining implementation phases.
