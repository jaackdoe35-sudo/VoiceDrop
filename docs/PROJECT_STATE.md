# VoiceDrop — Project State

**Checkpoint:** 2026-12-10 04:00 UTC  
**Repository:** https://github.com/jaackdoe35-sudo/VoiceDrop  
**Active implementation branch:** `implementation-completion`  
**Checkpoint branch HEAD before this documentation update:** `8240bf0f2f471a04387610314a6b3ed8abe6e840`  
**Latest code commits:** `b65e1e0`, `df866a0`  
**Latest test/fixture commits:** `84037ad`, `a53765a`, `7c16080`, `c136557`  
**Target:** Redmi Note 14 4G · Android 16 · HyperOS 3  
**Budget:** $0; standard GitHub-hosted runners only.

## Executive status

VoiceDrop remains in active implementation. **It is not ready for acceptance testing or delivery.** The work stopped after the import/library, audio-only playback, MediaSessionService, and responsive split-screen source had been added, but before the current implementation batch was compiled or tested. The next gaps were multi-audio-track coverage, no-playable-audio handling, and playback lifecycle coverage.

This checkpoint continues those gaps with source fixes and synthetic emulator fixtures. Those tests have **not been executed**. Run #62 is still the latest successful CI baseline, but it predates the current implementation. No test has been run on the user's Redmi phone, and no physical-device or WhatsApp acceptance test is to start until implementation is complete.

## Current implementation

### Media import and library
- Android system document picker imports audio/video without broad storage access.
- Selected content is copied into app-private `filesDir/library`; copy/import work is dispatched to IO, uses a fixed buffer, and cleans partial files on failures.
- Known provider-reported sizes are checked against available storage with a 16 MiB reserve.
- Local JSON metadata includes MIME type, media kind, duration when extractable, file size, import timestamp, categories, and favourite state.
- SHA-256 calculation is available for imported source bytes.
- Search, recent/title/duration sorting, category and favourite filters, assignment, category creation/rename/deletion, and media deletion are implemented in source.
- Categories exist independently of media items; duplicate names are rejected case-insensitively; deleting a category returns its items to Uncategorized.

### Audio-only playback
- Media3 ExoPlayer disables video tracks; no video surface is attached.
- Media3 MediaSessionService owns playback; the Compose activity connects with MediaController.
- The UI presents supported logical audio groups and provides a selection menu when multiple groups exist.
- Play/pause/resume/stop/seek/volume/progress, title metadata, audio focus, headset-disconnect pause, and local wake mode are present in source.
- Media items now carry the library item ID as their media ID. On controller reconnection, the UI restores selected item and volume in addition to playback position, duration, and track options.
- Audio-track selection now clears previous audio overrides before adding the requested group, preventing stale competing overrides.
- No-audio READY state and player errors clear stale player state and report user-visible errors.
- Task removal now explicitly stops and clears playback before the service stops.

### User interface
- Search, sort, favourites/category filters, category management, file size and duration metadata, and compact-window spacing are implemented.
- Activity is resizable for split-screen; compact category assignment and library UI tests have source coverage.
- WhatsApp remains a manual workflow. There is no WhatsApp API/private-storage access, microphone recording, virtual microphone, or automated sending.

### Audio-quality scope
- `docs/AUDIO_QUALITY_PLAN.md` defines the A/B evidence gate.
- No EQ, denoising, loudness normalization, or other DSP is enabled. The app must not ship an unmeasured processing preset or claim that it removes room noise, echo, or WhatsApp microphone artifacts.
- The controlled quality comparison depends on real playback and WhatsApp captures; it remains pending until the app is feature-complete and physical-device acceptance is allowed.

## Recent work on this branch

| Commit | Change | Verification |
|---|---|---|
| `b65e1e0` | Restore selected media ID and volume on controller reconnect; reset playback error state; clear old audio overrides before track selection | Source changed; not compiled |
| `df866a0` | Stop and clear player when app task is removed | Source changed; not compiled |
| `84037ad` | Add tests for logical audio-group choices, override replacement, and no-audio rejection policy | Test source added; not run |
| `a53765a` | Add synthetic MP4 fixtures: dual audio tracks and video-only/no-audio | Fixture files committed; not decoded in CI |
| `7c16080` | Add instrumentation tests using dual-track and video-only fixtures | Test source added; not run |
| `c136557` | Add playback-service task-removal cleanup test | Test source added; not run |
| `8240bf0` | Correct and extend regression test plan rows/status | Documentation updated |

Fixture evidence:
- `app/src/androidTest/assets/media/multi_audio_tracks.mp4`: synthetic MP4 with two AAC audio streams (English/Spanish stream metadata), no video stream. SHA-256: `b18c0367fee8de241064917d0a212f237c91f8c571afc786149b80df217294aa`.
- `app/src/androidTest/assets/media/video_without_audio.mp4`: synthetic H.264 video stream with no audio stream. SHA-256: `63abb92031ef32e2a4ebe318c3f7591543caee9b9854dee376c354d3fda67e72`.
- These are test fixtures only, not evidence of runtime compatibility on the Redmi device.

## Phase gates

| Phase | Scope | Current status |
|---|---|---|
| 0 | Repository, docs, cost controls | Repository and docs established; account billing/quota controls remain owner-side UNKNOWN |
| 1 | Requirements and test traceability | COMPLETE |
| 2 | Android foundation | Earlier CI baseline passed; target Redmi installation/launch not run |
| 3 | GitHub Actions APK pipeline | Configured for standard Ubuntu runners; current feature branch has not been through CI |
| 4 | Media-source detection/compatibility | MIME/extension classification and source-level coverage exist; real decoder matrix, corrupt containers, and unsupported codecs still pending |
| 5 | Import and local library | Import, app-private copy, metadata, SHA-256, categories, favourites, search, sorting, and delete source implemented; current revision tests not run |
| 6 | Audio-only playback and controls | Core player, audio-only video policy, multi-track UI, no-audio/error handling, and selection-policy test source added; not compiled/tested |
| 7 | Playback clarity/audio quality | NOT IMPLEMENTED by design; no DSP enabled until controlled A/B evidence supports it |
| 8 | Background playback lifecycle | Service, focus/noisy-route handling, wake mode, Activity lifecycle binding, reconnect state restoration, and task-removal cleanup implemented in source; current tests not run |
| 9 | Split-screen workflow | Resizable/compact UI and UI test source exist; current UI tests not run; WhatsApp acceptance deferred |
| 10 | Format, quality, reliability regression | Test plan and fixtures expanded; current regression suite has not run and lifecycle/format/error coverage remains incomplete |
| 11 | Optional floating playback control | NOT STARTED; remains optional and must not block split-screen core workflow |
| 12 | Packaging and handover | NOT STARTED; final APK/package waits for source completion, automated verification, and later device acceptance |

## CI and test boundary

- Latest successful CI known at this checkpoint: Run #62, [workflow run 48437991166](https://github.com/jaackdoe35-sudo/VoiceDrop/actions/runs/48437991166).
- Run #62 tested commit `d6f738ba1af8558131ed19ec34a8f47db03fd607`, an older source revision.
- That run passed JVM tests, API 36 emulator instrumentation, WAV decoding, audio-only track policy, and merged-manifest permission checks at its commit.
- Runs #110 and #112 were cancelled before jobs were created; they executed no test steps.
- The current branch's latest source and tests remain **NOT COMPILED / NOT RUN**.
- The workflow's automatic push trigger currently targets `main`; current branch verification must be arranged only after source implementation is complete, using the existing PR or manual workflow route. Do not merge merely to trigger CI.
- Standard GitHub-hosted `ubuntu-latest` only; seven-day artifact retention; no paid overages or services.

## Next implementation work

1. Finish lifecycle coverage: Activity stop/start reconnect, audio-focus loss/gain and interruptions, headset/noisy-route changes, media notification controls, screen-off playback behavior, task removal, and process recreation.
2. Complete error and format cases: corrupt/truncated media, unsupported codec, unreadable metadata, no audio track, multiple audio groups, and source-file integrity after import/delete.
3. Finish library/compact-layout edge cases: state refresh after category create/rename/delete, search/filter interactions, player state after delete, small-height and narrow-width layouts, and empty states.
4. Review service/player ownership, release ordering, stale controller callbacks, and state restoration for notification-driven playback.
5. Keep Phase 7 disabled until a repeatable A/B comparison can be run with synthetic speech and WhatsApp captures. Do not add DSP speculatively.
6. Keep Phase 11 overlay optional. Split-screen and standard media controls remain the required workflow.
7. Once implementation and automated coverage are complete, run CI on the current branch, capture raw failures, fix them, and repeat until the current commit is green. Only after this should target-device and WhatsApp acceptance begin.

## VERIFIED / UNVERIFIED / UNKNOWN

### VERIFIED from repository state
- Repository `jaackdoe35-sudo/VoiceDrop` is public; active branch is `implementation-completion`.
- This checkpoint's branch HEAD before the state-document update was `8240bf0f2f471a04387610314a6b3ed8abe6e840`.
- Source changes and test fixtures listed above were committed to the active branch.
- Run #62 passed at the older commit `d6f738b` only.
- The two committed test assets were generated as synthetic fixtures and have the hashes recorded above.

### UNVERIFIED
- Current branch compilation and all newly added tests.
- Multi-track decoding/selection behavior on Android emulator and Redmi decoder.
- Video-only error behavior through the full app UI.
- Large-file import behavior when provider size is absent or under-reported.
- Real media duration extraction and actual codec support.
- Audio-focus loss/gain, headset route behavior, notification controls, screen-off playback, process recreation, and service cleanup on Android 16/HyperOS.
- Narrow split-screen and library UI behavior.
- VoiceDrop playback being acoustically captured by WhatsApp Messenger and WhatsApp Business, and the quality of those recordings.

### UNKNOWN
- GitHub Actions account-specific quota, storage allowance, and billing controls.
- Exact audio/video codec support on the target Redmi's installed Android decoders.
- Floating overlay stability/allowance on HyperOS.

## Constraints that remain in force

- $0 budget; standard GitHub-hosted runners only.
- Offline runtime; no backend, analytics, ads, telemetry, or `INTERNET` permission.
- No `RECORD_AUDIO`, WhatsApp API/private storage, virtual microphone, or automated sending.
- No broad storage/media permissions; import uses Android's system picker.
- Never commit private/customer audio, secrets, credentials, tokens, or signing keys.
- Do not test on the user's phone or perform WhatsApp acceptance until implementation is complete and the user’s stated readiness condition is met.

## Resume checkpoint

**Current phase:** implementation of Phases 4–10.  
**Active branch:** `implementation-completion`.  
**Last CI-verified source:** old Run #62 commit `d6f738b`.  
**Current branch:** not compiled; all current tests are NOT RUN.  
**Exact next action:** add the remaining lifecycle/error/regression coverage and complete responsive library edge cases. Do not start phone testing.
