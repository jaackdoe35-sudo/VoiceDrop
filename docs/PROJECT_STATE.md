# VoiceDrop — Project State

**Checkpoint:** 2026-12-11 (UTC)  
**Repository:** https://github.com/jaackdoe35-sudo/VoiceDrop  
**Authoritative implementation branch:** `implementation-completion`  
**Branch HEAD before this checkpoint update:** `6c5b7314870031776bc6222da719afeea399924a`  
**Branch policy:** `main` is the preserved baseline; `phase7-speech-clarity` is divergent historical work; PR #1 must remain OPEN and DRAFT. See README's authoritative branch instructions.  
**Selective consolidation:** MIME policy/tests `ed0c2a1` / `19af3c8`; manifest allowlist `8729f9e`; CI workflow `57d1e5f`; instrumentation timeout `5d34915`; service restart test `3431982`; branch/README/test-plan documentation updated.  
**Target:** Redmi Note 14 4G · Android 16 · HyperOS 3  
**Budget:** $0; standard GitHub-hosted runners only.

## Executive status

VoiceDrop remains in active implementation. **It is not ready for acceptance testing or delivery.** The active implementation branch now contains the source for private media import/library management, audio-only playback, multi-audio selection, MediaSession lifecycle, and compact split-screen controls. This continuation corrected several implementation defects and added regression-test source for zero-length stream reads, missing media recovery, selected-versus-current playback, malformed media, notification/session metadata, active-playback controller reconnection, transient audio-focus changes, Activity recreation, and compact-height volume access.

**None of the commits in this continuation have been compiled or tested.** The current branch has no recorded Actions run. Run #62 remains the last successful baseline on an older commit. The open draft PR uses a separate, divergent `phase7-speech-clarity` branch; its CI results do not verify this implementation branch. No physical-device or WhatsApp acceptance has been performed.

## Current implementation

### Media import and library
- Android system document picker imports audio/video without broad storage access.
- Selected content is copied into app-private `filesDir/library`; copy/import work is dispatched to IO, uses a fixed buffer, and cleans partial files on failures.
- Known provider-reported sizes are checked against available storage with a 16 MiB reserve; streaming copies also recheck the reserve as data arrives.
- A zero-byte bulk read is handled with a single-byte fallback so a non-conforming provider stream cannot stall the import loop.
- Library metadata is retained when an imported file is missing. The UI marks the item unavailable, disables playback, and still allows the user to remove the orphaned entry or re-import the source.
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
- The media session publishes an immutable app-opening PendingIntent for the system media notification.
- Task removal explicitly stops and clears playback, releases the media session to disconnect external controllers, and then stops the service. Backgrounding the app for split-screen remains distinct from task removal.
- Regression-test source now covers controller reconnection during active playback, notification command availability/app-opening intent, and transient audio-focus loss/gain. These tests have not run.

### User interface
- Search, sort, favourites/category filters, category management, file size and duration metadata, and compact-window spacing are implemented.
- In short-height windows, volume moves from the persistent player panel into a dialog so the selected item and playback actions retain space. Normal-height windows keep the inline volume slider.
- Activity is resizable for split-screen; compact player controls, volume access, missing-file warnings, and Activity recreation have test source. Tests remain NOT RUN.
- WhatsApp remains a manual workflow. There is no WhatsApp API/private-storage access, microphone recording, virtual microphone, or automated sending.

### Audio-quality scope
- `docs/AUDIO_QUALITY_PLAN.md` defines the A/B evidence gate.
- No EQ, denoising, loudness normalization, or other DSP is enabled. The app must not ship an unmeasured processing preset or claim that it removes room noise, echo, or WhatsApp microphone artifacts.
- The controlled quality comparison depends on real playback and WhatsApp captures; it remains pending until the app is feature-complete and physical-device acceptance is allowed.

## Branch consolidation

- `implementation-completion` is the sole integration destination. `main` and `phase7-speech-clarity` remain preserved and untouched.
- The branches diverged substantially; no wholesale merge was performed.
- Recovered stricter media MIME classification and tests, parsed merged-manifest permission allowlisting, explicit debug APK assembly, and bounded instrumentation execution from the phase branch.
- Deliberately did not recover the speech-clarity DSP/toggle because its A/B evidence gate is unmet; did not replace the implementation branch's newer MainActivity, storage policy, or overlapping tests.
- Full decision log: `docs/BRANCH_CONSOLIDATION.md`.
- PR #1 remains OPEN and DRAFT, based on `phase7-speech-clarity`.

## Recent work on this branch

| Commit | Change | Verification |
|---|---|---|
| `abc22c8` / `9e0473c` / `93da467` | Preserve missing-file metadata and align selected-item controls with the actual current MediaSession item | Source committed; no compile/test |
| `99cbc17` / `c3e6e56` / `b3e2a2d` | Route imports through a reserve-aware copy helper that handles zero-length bulk reads | Source and JVM test committed; not run |
| `c22dac9` / `0fc9518` / `edd0c53` | Add repository/UI missing-file recovery and selected/current playback regression coverage | Test source committed; not run |
| `88a5e2e` / `27a88a7` | Add a notification app-opening intent, release the session during task removal, and add session/focus lifecycle tests | Source and instrumentation tests committed; not run |
| `0c6edb3` / `a58b4e1` | Compress short-height layout and move compact-mode volume into a dialog | Source and Compose test committed; not run |
| `b8f6e78` / `ea869f5` | Add malformed-media playback-error and Activity-recreation tests | Test source committed; not run |
| `ed0c2a1` / `19af3c8` | Recover strict MIME classification and conflicting MIME/extension tests from the phase branch | Source/test committed; not run |
| `8729f9e` / `57d1e5f` / `5d34915` | Add merged-manifest permission allowlist, explicit APK assembly, and bounded instrumentation execution | CI source committed; not run |
| `3431982` / `0ff800a` | Add service-stop/fresh-session regression coverage and update test plan | Test source committed; not run |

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
| 4 | Media-source detection/compatibility | MIME/extension classification, dual-audio and video-only fixtures, plus malformed-media test source exist; unsupported codecs and actual device decoder matrix remain unresolved; tests not run |
| 5 | Import and local library | Private copy, storage reserve, metadata/SHA-256, categories, filters, favourites, deletion, missing-file recovery, and zero-read fallback implemented in source; tests not run |
| 6 | Audio-only playback and controls | Core controls, selected/current targeting, audio-track selection, video-track disablement, no-audio rejection, and malformed-media test source exist; not compiled/tested |
| 7 | Playback clarity/audio quality | NO DSP enabled by design; controlled A/B evidence gate remains mandatory before processing is introduced |
| 8 | Background playback lifecycle | MediaSessionService, notification app intent, focus/noisy-route policy, controller lifecycle binding, active-playback reconnect, task-removal session release, and test source are present; noisy-route, screen-off, and full process-death evidence remain |
| 9 | Split-screen workflow | Resizable compact UI, short-height volume dialog, and Compose coverage are present; tests and WhatsApp acceptance are NOT RUN |
| 10 | Format, quality, reliability regression | Negative-path, import, library, playback, lifecycle, and compact-UI test sources expanded; current branch has not been compiled or tested |
| 11 | Optional floating playback control | NOT STARTED; remains optional and must not block split-screen core workflow |
| 12 | Packaging and handover | NOT STARTED; final APK/package waits for source completion, automated verification, and later device acceptance |

## CI and test boundary

- Latest successful CI known at this checkpoint: Run #62, [workflow run 48437991166](https://github.com/jaackdoe35-sudo/VoiceDrop/actions/runs/48437991166).
- Run #62 tested commit `d6f738ba1af8558131ed19ec34a8f47db03fd607`, an older source revision.
- That run passed JVM tests, API 36 emulator instrumentation, WAV decoding, audio-only track policy, and merged-manifest permission checks at its commit.
- Runs #110 and #112 were cancelled before jobs were created; they executed no test steps.
- The `implementation-completion` branch has no recorded Actions run as of this checkpoint. Its latest source, tests, manifest allowlist, and workflow changes remain **NOT COMPILED / NOT RUN**.
- PR #1 remains **OPEN and DRAFT** on the separate `phase7-speech-clarity` branch. Its latest inspected failure (run #48651881671) occurred in emulator instrumentation on that other branch; it is not evidence of a failure or pass on `implementation-completion`.
- The workflow's automatic push trigger currently targets `main`; current branch verification must be arranged only after source implementation is complete, using a manual workflow dispatch or a controlled PR route. Do not merge merely to trigger CI.
- Standard GitHub-hosted `ubuntu-latest` only; seven-day artifact retention; no paid overages or services.

## Next implementation work

1. Finish remaining lifecycle cases: verify headset/noisy-route interruption, screen-off playback, notification interaction from the actual system shade, and service/task cleanup. Audio-focus and active-controller reconnection test source is now present but NOT RUN.
2. Complete error/format coverage: add truncated-container and unsupported-codec fixtures where deterministic; retain the distinction between file-extension classification and actual decoder support.
3. Finish narrow/short-window edge cases: verify player and list reachability at smaller split-screen sizes, category-dialog behavior, long filenames, empty/filter-result states, and library refresh after delete/rename.
4. Verify Activity stop/start and controller binding under repeated background/foreground transitions. Activity recreation test source has been added, but full OS process-death behavior remains unverified.
5. Keep Phase 7 processing disabled until repeatable A/B recordings can demonstrate an improvement. The implementation must not add DSP or claim audio-quality gains without that evidence.
6. Keep Phase 11 overlay optional. Standard media controls and split-screen remain the required workflow.
7. Once source implementation and test coverage are complete, run CI on the current branch, record raw failures, fix them, and repeat until the current commit is green. Only after that should target-device and WhatsApp acceptance begin.

## VERIFIED / UNVERIFIED / UNKNOWN

### VERIFIED from repository state
- Repository `jaackdoe35-sudo/VoiceDrop` is public; the documented active branch is `implementation-completion`.
- The consolidation branch head before this checkpoint update was `0ff800ab57950edebed08b6200960cb8a593b940`; this documentation commit advances it again.
- Selective changes from `phase7-speech-clarity` are present on `implementation-completion`; no wholesale branch merge or PR merge occurred.
- The recovered MIME and CI changes are committed source/workflow changes, not executed test evidence.
- Branch `implementation-completion` has no recorded Actions run. Run #62 passed only at older commit `d6f738b`.
- PR #1 is still open and draft, with head `phase7-speech-clarity`; it has not been merged or marked ready for review.
- The dual-audio and video-only assets remain synthetic fixtures with the hashes recorded above.

### UNVERIFIED
- Current branch compilation and all newly added tests, including the new zero-read, missing-file, audio-focus, MediaSession, Activity-recreation, malformed-media, and compact-layout coverage.
- Multi-track decoding/selection behavior on Android emulator and Redmi decoder.
- Video-only error behavior through the full app UI.
- Large-file import behavior when provider size is absent or under-reported.
- Real media duration extraction and actual codec support.
- Audio-focus and MediaSession integration behavior (test source exists but is NOT RUN); headset/noisy-route handling, screen-off playback, OS process death, and service cleanup on Android 16/HyperOS.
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
**Exact next action:** finish remaining lifecycle/format/compact-UI implementation gaps, then run the first full CI verification on this branch. Do not start phone testing before that stage is complete.
