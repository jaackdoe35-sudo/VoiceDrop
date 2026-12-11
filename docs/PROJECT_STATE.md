# VoiceDrop — Project State

**Checkpoint:** 2026-12-11  
**Repository:** https://github.com/jaackdoe35-sudo/VoiceDrop  
**Authoritative implementation branch:** `implementation-completion`  
**Target device:** Redmi Note 14 4G · Android 16 · HyperOS 3  
**Budget:** $0 · standard GitHub-hosted `ubuntu-latest` only  
**PR #1:** must remain OPEN and DRAFT on `phase7-speech-clarity`.

## Executive status

The agreed core application implementation is present on `implementation-completion`. This includes the offline import/library workflow, audio-only Media3 playback, audio-track selection, MediaSessionService, lifecycle policy, category/favourite/search/sort management, and compact split-screen UI.

The active branch contains **36 Android instrumentation test methods and 15 JVM unit test methods (51 total)**. They are source coverage, not passing results. The current branch has not yet been compiled or tested by Actions. The next verification step is a full CI run against this branch. After automated verification, the remaining work is target-device acceptance and manual WhatsApp Messenger/Business testing.

Do not repeat implementation work already present. Inspect the current source and tests before proposing or making additional changes.

## Branch and repository state

- `implementation-completion` is the only active implementation/integration branch.
- `main` remains the preserved baseline. Do not merge into it.
- `phase7-speech-clarity` is divergent historical work and remains PR #1's source. Do not wholesale merge it.
- PR #1 is OPEN and DRAFT. Do not merge, close, or mark it ready.
- Latest verified branch head before this checkpoint's documentation update: `529a8f8e12ffc6545cdbdec3c2bf2ea505e3736a` for the new headset-disconnect test; subsequent docs commits advance HEAD.
- Branch HEAD must be re-fetched before any further change.

## Implemented source

### Media import and library
- Android system document picker accepts audio and video.
- Selected media is copied into app-private storage; source bytes are preserved.
- Import uses IO dispatch, a fixed-size stream buffer, storage-reserve checks, partial-file cleanup, and a zero-length bulk-read fallback.
- Metadata includes MIME type, media kind, duration when available, file size, import timestamp, category, and favourite state.
- SHA-256 can be calculated for imported media.
- Library supports browsing, search, recent/title/duration sorting, category and favourite filters, category create/rename/delete/assignment, media deletion, missing-file recovery, and corrupt-index preservation.
- Deleting a category moves its items to Uncategorized. Duplicate category names are rejected case-insensitively.

### Playback
- AndroidX Media3 ExoPlayer plays audio only; video tracks are disabled and no video surface is attached.
- Audio tracks are enumerated and selectable when multiple logical groups exist.
- Play/pause/resume/stop/seek/volume/progress and selected-versus-current playback targeting are implemented.
- Unsupported, malformed, and no-audio sources have controlled error paths.
- Playback metadata is published through MediaSessionService and MediaController.

### Background and lifecycle
- MediaSessionService owns playback independently of the Activity.
- Audio focus is handled by ExoPlayer; headset-disconnect pause policy is enabled.
- Local wake mode is configured for screen-off playback while the media foreground service is active.
- Activity connects to MediaController while STARTED and releases it at STOP.
- Notification session activity opens VoiceDrop.
- Task removal stops playback, clears the timeline, releases the session, and stops the service.
- Controller reconnection restores the current session item and playback state.

### User interface
- Resizable Compose UI supports the primary split-screen workflow.
- Library search, sort, category/favourite filters, category management, missing-file state, and media metadata are implemented.
- Compact-height layout moves volume into a dialog and retains player actions.
- Floating overlay remains optional and is not required for core completion.

### Audio-quality scope
- The selected baseline is clean, unprocessed playback.
- No EQ, denoising, loudness normalization, or other DSP is enabled.
- Processing is deferred because no controlled A/B evidence establishes a benefit. This is an intentional scope decision, not a missing core implementation requirement.
- Do not claim VoiceDrop controls WhatsApp's microphone processing or removes room noise.

## Automated test source inventory

**Android instrumentation — 36 methods**
- App shell and Activity recreation: 2
- Compact layout: 2
- Library UI: 4
- Repository: 11
- Audio player: 5
- Audio-only track policy: 2
- Audio-track selection: 3
- Playback lifecycle integration: 3 (focus, session activity, controller reconnection)
- Playback service: 4

**JVM unit tests — 15 methods**
- Selected/current playback target: 2
- Storage policy: 3
- Stream copy: 2
- Media type detection: 8

The active branch also contains synthetic multi-audio and video-only MP4 fixtures. The player tests generate synthetic PCM WAV tones. These are decoder/control fixtures, not speech-quality samples.

## Phase status

| Phase | Scope | Status |
|---|---|---|
| 0 | Repository and cost controls | PARTIAL — public repository and $0 runner policy documented; account-level artifact/storage billing controls remain UNKNOWN |
| 1 | Requirements and traceability | COMPLETE |
| 2 | Android foundation | IMPLEMENTED; prior CI baseline exists; current branch CI and Redmi install pending |
| 3 | CI/APK pipeline | CONFIGURED; active-branch run pending |
| 4 | Media detection and compatibility | IMPLEMENTED IN SOURCE; actual Redmi codec matrix pending |
| 5 | Import and local library | IMPLEMENTED IN SOURCE |
| 6 | Audio-only playback and controls | IMPLEMENTED IN SOURCE |
| 7 | Audio clarity processing | CLOSED WITH NO DSP — unprocessed playback retained until evidence justifies processing |
| 8 | Background playback lifecycle | IMPLEMENTED IN SOURCE; target-device acceptance pending |
| 9 | Split-screen workflow | IMPLEMENTED IN SOURCE; Messenger/Business acceptance pending |
| 10 | Regression coverage | TEST SOURCE PRESENT; active-branch CI execution pending |
| 11 | Floating playback control | OPTIONAL / DEFERRED; does not block core workflow |
| 12 | Packaging and handover | PENDING CI verification and target-device acceptance |

## Current CI boundary

- No Actions run is currently recorded for `implementation-completion`.
- Run #62 passed at older commit `d6f738ba1af8558131ed19ec34a8f47db03fd607`; it is baseline evidence only.
- Run #166 passed at `a764cbd756bca4830205fe7e85f489b71a76d0f6` on `phase7-speech-clarity`; it does not verify the active branch.
- The workflow includes JVM tests, debug APK assembly, API 36 emulator instrumentation, merged-manifest permission allowlisting, and seven-day artifact retention.
- The workflow must trigger on pushes to `implementation-completion` so active-branch verification does not require a merge into `main`.
- Use only standard public-repository GitHub-hosted runners. GitHub documents standard runners for public repositories as free; artifact storage is separately limited by plan. Do not use larger runners or paid services.

## Remaining acceptance work

1. Run CI on the current `implementation-completion` HEAD. Capture the run ID, SHA, job results, test counts, manifest report, and APK artifact. Fix failures and rerun until green.
2. Install the resulting debug APK on the Redmi Note 14 4G. Verify launch, permissions, import, library persistence, playback, track selection, and error behavior.
3. Verify headset disconnect, screen-off playback, media notification interaction, repeated background/foreground transitions, task removal, reboot, and process recreation on Android 16/HyperOS 3.
4. Record actual codec/container compatibility on the target device. Do not infer decoder support from filename or MIME classification.
5. Test split-screen manually with WhatsApp Messenger and WhatsApp Business separately, using synthetic greetings and the user's manual record/review/send workflow. Test both audio-file and video-audio playback.
6. Record source/capture quality observations and any whoosh, clipping, echo, dropouts, timing changes, or volume issues. Do not add DSP without controlled evidence.
7. Publish the verified debug APK artifact and complete the installation/troubleshooting handover.

These device and WhatsApp steps require the user's physical device and manual interaction. They must not be marked PASS based only on emulator tests or source inspection.

## VERIFIED / UNVERIFIED / UNKNOWN

### VERIFIED from live repository inspection
- Active branch exists and is named `implementation-completion`.
- Core source described above is present on the active branch.
- 36 Android instrumentation test methods and 15 JVM unit test methods are present.
- CI workflow uses standard `ubuntu-latest`, includes JVM tests, APK assembly, API 36 instrumentation, and a merged-manifest permission allowlist.
- PR #1 is OPEN and DRAFT on `phase7-speech-clarity`.
- No Actions runs are recorded for `implementation-completion` at this checkpoint.

### UNVERIFIED
- Compilation and execution of the current active-branch source/tests.
- Current-branch debug APK artifact.
- Redmi install/launch, device codec compatibility, screen-off playback, noisy-route response, notification interaction, reboot/process-death behavior.
- Split-screen and WhatsApp Messenger/Business capture and quality.

### UNKNOWN
- Account-specific artifact/storage usage and billing controls.
- Exact codec support of the target device's installed decoders.
- Whether HyperOS supports a reliable floating overlay (optional).

## Constraints

- $0 budget; standard public-repository GitHub-hosted runners only.
- Offline runtime; no backend, analytics, ads, telemetry, or INTERNET permission.
- No RECORD_AUDIO, WhatsApp API/private storage, virtual microphone, or automated sending.
- No broad storage/media permissions; import uses the system picker.
- Never commit secrets, credentials, signing keys, private/customer audio, or personal data.
- Do not merge PR #1, merge into `main`, rewrite history, or delete branches.

## Resume checkpoint

**Current implementation state:** core Phases 2–10 source implementation is present; optional Phase 11 remains deferred.  
**Next action:** enable the active-branch push trigger, run CI on the current branch, and fix actual failures.  
**After CI:** proceed to Redmi and WhatsApp manual acceptance, then final APK handover.
