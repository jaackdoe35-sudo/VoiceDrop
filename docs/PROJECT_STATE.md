# VoiceDrop — Project State

**Checkpoint:** 2026-12-10 02:25 UTC  
**Repository:** https://github.com/jaackdoe35-sudo/VoiceDrop  
**Active implementation branch:** `implementation-completion` (branched from current `main`)  
**Latest implementation commit:** `7aa692c6229805f71725c8a4fe1628b4e45fdfd4`  
**Latest test-source commit:** `2a37332e3ac04028da2734c8807f5f6b5bfe1a86`  
**Target:** Redmi Note 14 4G · Android 16 · HyperOS 3  
**Budget:** $0; standard GitHub-hosted runners only.

## Executive status

VoiceDrop remains in active implementation. **It is not ready for device or WhatsApp acceptance testing.** Run #62 is the latest successful full CI run, but it predates the current implementation batch.

Commits to `main` automatically created workflow runs #110 and #112. Both were cancelled before any jobs were created; no test steps ran. Further implementation is isolated on `implementation-completion`, which does not trigger the main-only push workflow. The current implementation and newly added tests have not been compiled or executed.

Do not move to physical-device testing until the remaining implementation phases and automated coverage are complete.

## Implemented source at this checkpoint

### Media import and library
- System document picker for audio and video.
- Copies selected media into app-private `filesDir/library`; imports run on IO rather than the Compose main thread.
- Checks known provider-reported file size against free space while reserving 16 MiB.
- Copies using a 64 KiB buffer and removes partial files on import errors.
- Stores MIME type, media kind, duration where Android's metadata retriever can read it, file size, and import timestamp.
- Local JSON metadata persistence; SHA-256 calculation.
- Search, recent/title/duration sorting, favourites, category filtering, assignment, category rename and deletion.
- Categories are stored independently of media items; they can be created before importing a greeting. Assignment normalizes case against existing names; rename rejects duplicates; deleting a category moves its items to Uncategorized.

### Playback
- Media3 ExoPlayer with video tracks disabled and no video surface.
- Multiple audio-track selection UI.
- Playback runs through MediaSessionService and MediaController.
- Audio focus handling enabled; playback pauses when a headset disconnects and audio is rerouted to the device speaker.
- Local wake mode and WAKE_LOCK permission support playback while the screen is off, together with the media playback foreground service.
- Media item titles are attached to session metadata for Android media controls/notification.
- Play, pause, resume, stop, seek, and volume controls.
- Stop/delete/no-audio paths clear stale media items and progress; replay after completion reloads the selected greeting.
- MediaController connection is bound to Activity STARTED/STOPPED lifecycle; callbacks are marshalled onto the main thread and reconnect restores current playback state.

### UI
- Search, category/favourite filters, sorting, category management.
- Media duration and file size displayed in the library.
- Narrow-window spacing adjustments and category assignment dialog for compact split-screen dimensions.
- Activity remains resizable.

### Quality planning
- `docs/AUDIO_QUALITY_PLAN.md` defines a measured A/B evidence gate for any EQ or normalization.
- No EQ, denoising, loudness normalization, or other DSP is enabled or claimed.

## Recent implementation and test commits

| Commit | Change | Verification |
|---|---|---|
| `13ed51e` / `cbe9ec0` | Add and persist media duration, size, and import timestamp | Not run |
| `d837736` / `250f9f9` / `05521fe` | Category management, sorting, storage checks, buffered IO import | Not run |
| `55d0b1a` / `a95d78f` / `d3a29bb` | Audio focus, noisy-route pause, screen-off wake mode and permission | Not run |
| `b686f09` | Attach greeting title to Android media metadata | Not run |
| `5c29568` / `1bafabb` | Repository metadata, category lifecycle, and WAV duration tests | Not run |
| `9da66dc` | Player pause/resume/stop instrumentation test | Not run |
| `4b22e07` / `7f410f3` | MediaController service connection and reconnect tests | Not run |
| `4481e7d` / `8711d5a` / `eafcfce` | Compact split-screen layout and category assignment dialog | Not run |
| `8405f60` / `fd685eb` / `73b2b46` | Player clear/reset/replay lifecycle fixes | Not run |
| `b61dd8d` / `8c207f9` / `4e188c3` | Activity lifecycle binding, teardown order, main-thread callbacks | Not run |
| `6530d8c` / `1d540ed` | Expanded media extension detection and unit coverage | Not run |
| `946510f` / `3165cf0` | Library search and category management UI test | Not run |

Latest implementation code commit: `7aa692c`. Latest test-source commit: `2a37332`. No build or test has been run for these commits.

## CI baseline — older code only

Run #62:
- URL: https://github.com/jaackdoe35-sudo/VoiceDrop/actions/runs/48437991166
- Commit: `d6f738ba1af8558131ed19ec34a8f47db03fd607`
- Conclusion: SUCCESS.
- JVM unit tests, API 36 emulator instrumentation, WAV decoding, audio-only track policy, and merged-manifest permission gate passed at that commit.
- APK and verification artifacts were uploaded with seven-day retention.

**Important:** Run #62 predates the current implementation. It is not evidence that the current source compiles or passes.

## Phase gates

| Phase | Scope | Current status |
|---|---|---|
| 0 | Repository, docs, cost controls | Documented; account billing/quota is owner-side UNKNOWN |
| 1 | Requirements and test traceability | COMPLETE |
| 2 | Android foundation | Prior API 36 CI baseline passed; Redmi install/launch not run |
| 3 | CI pipeline | Operational on earlier code; current branch batch awaits CI |
| 4 | Media-source architecture/type detection | Core source and broader extension classification exist; real format/codec matrix and edge cases remain |
| 5 | Import and local library | Metadata, buffered IO import, category CRUD, sorting and search source implemented; current code/tests not run |
| 6 | Audio-only playback and controls | Core source, multi-track UI, session metadata, audio focus and player-state fixes implemented; current code/tests not run |
| 7 | Playback clarity/audio quality | NOT IMPLEMENTED; evaluation plan exists, no DSP enabled |
| 8 | Background playback lifecycle | MediaSessionService, focus, noisy-route, wake mode, Activity lifecycle binding and controller tests added; current tests not run |
| 9 | Split-screen and WhatsApp workflow | Responsive source changes and compact UI test added; manual WhatsApp acceptance remains incomplete |
| 10 | Format, quality, reliability regression | Test plan expanded; full regression suite not started |
| 11 | Optional floating playback control | NOT STARTED; optional, split-screen remains primary |
| 12 | Final packaging and handover | NOT STARTED |

## Next implementation work

1. Add multi-audio-track selection and no-audio-media test coverage.
2. Add explicit lifecycle coverage for Activity stop/start, service notification, audio-focus interruption, screen-off playback and process recreation.
3. Complete supported-format and error-handling matrix without equating extension detection with codec support.
4. Finish split-screen layout and library UI edge cases.
5. Prepare synthetic speech fixtures and execute the documented quality comparison before implementing any DSP.
6. Decide whether the optional overlay is worth implementing; it must not become a dependency for the core workflow.
7. Keep updating phase gates and evidence as implementation proceeds.

Only after implementation and automated checks are complete should device/WhatsApp acceptance testing begin.

## VERIFIED / UNVERIFIED / UNKNOWN

### VERIFIED from repository state
- Active implementation branch is `implementation-completion`; latest implementation commit is `4e188c3`.
- Latest test-source commit is `1bafabb`.
- Source contains the import, library, category, sorting, media metadata, playback-service, audio-focus, wake-mode, lifecycle-binding, and responsive-layout changes listed above.
- Test source exists for repository metadata/category lifecycle, WAV duration, player controls, service connection/reconnection, compact layout, library search/category UI, and media type classification.
- Run #62 passed at the older commit `d6f738b`.
- Workflow runs #110 and #112 were cancelled before jobs were created; no test steps ran.

### UNVERIFIED
- Compilation and all tests on the current branch.
- Actual import of large media from Android document providers and behavior when provider size metadata is absent or inaccurate.
- Duration extraction reliability for real user media.
- Multi-track selection correctness.
- Audio focus, noisy-route pause, notification controls, screen-off playback and process-death behavior on Android 16/HyperOS.
- Narrow split-screen UI layout and compact category assignment.
- WhatsApp Messenger and WhatsApp Business recording compatibility and captured audio quality.
- Target-device decoder compatibility.

### UNKNOWN
- GitHub Actions account-specific billing/quota state.
- Exact codec support across the target phone's installed Android decoders.

## Privacy and cost constraints
- $0 budget; standard GitHub-hosted Ubuntu runners only.
- No backend, analytics, ads, telemetry, or INTERNET permission.
- No RECORD_AUDIO, WhatsApp API/private storage, virtual microphone, or automatic sending.
- WAKE_LOCK is declared only to support ExoPlayer local wake mode during foreground media playback.
- Never commit private/customer audio, secrets, credentials, tokens, or signing keys.
- CI artifacts target seven-day retention.

## Resume checkpoint

**Current work:** implementation, Phases 4–10.  
**Active branch:** `implementation-completion`.  
**Latest implementation commit:** `7aa692c` (not CI-verified).  
**Latest test-source commit:** `2a37332` (not run).  
**Latest successful CI:** Run #62 at `d6f738b` (older source).  
**Do not begin physical-device or WhatsApp acceptance testing.**
