# VoiceDrop

**Project:** Native Android application  
**Repository:** https://github.com/jaackdoe35-sudo/VoiceDrop  
**Target device:** Redmi Note 14 4G · Android 16 · HyperOS 3  
**Build route:** GitHub Actions on standard GitHub-hosted Ubuntu runners  
**Budget:** $0. Do not enable paid builders, APIs, larger runners, or paid services.

## AUTHORITATIVE IMPLEMENTATION BRANCH — READ BEFORE CONTRIBUTING

**The only active implementation/integration branch is `implementation-completion`.**

All agents and contributors must follow these rules:

1. **Start from `implementation-completion` for all VoiceDrop work.** Continue directly on this branch, or create a short-lived feature branch from it and merge that work back into `implementation-completion`.
2. **Do not develop new work on `main`.** It is the preserved baseline branch, not the active implementation branch.
3. **Do not treat `phase7-speech-clarity` as the current project state.** It is a separate, divergent historical development branch. Inspect it only to recover a clearly needed change after comparing the files; do not merge it wholesale.
4. **Do not merge or close PR #1, and do not mark it ready for review.** PR #1 belongs to `phase7-speech-clarity` and must remain OPEN and DRAFT unless the owner explicitly changes that instruction.
5. Before editing, inspect the latest `implementation-completion` HEAD, working tree/repository status, open PRs, and Actions runs. Read `docs/PROJECT_STATE.md`, `docs/BRANCH_CONSOLIDATION.md`, and `docs/TEST_PLAN.md` first. Do not assume an earlier agent's checkpoint is still current.
6. Keep all implementation phases sequential. **Do not run CI, emulator tests, or device acceptance while implementation phases are still incomplete.** Test-source files may be prepared, but test results must remain NOT RUN until the implementation gate is reached.
7. Do not rewrite history, force-push, delete branches, merge into `main`, change the app's agreed scope, or introduce paid services without explicit owner approval.
8. Preserve the project's constraints: offline runtime, $0 budget, standard GitHub-hosted runners, no microphone recording, no WhatsApp API/private-storage access, no automated sending, and no unverified DSP.

**Branch map:** `implementation-completion` = active work; `main` = preserved baseline; `phase7-speech-clarity` = divergent historical branch / PR #1 source. The branch consolidation rationale is in [docs/BRANCH_CONSOLIDATION.md](docs/BRANCH_CONSOLIDATION.md).

> **Status — 2026-12-11: Core implementation and source-level regression coverage are present on `implementation-completion`; current-branch CI is the next gate.** The active branch contains the complete agreed offline library/player/split-screen implementation and expanded test sources (36 Android instrumentation methods + 15 JVM unit methods). These tests are not yet executed on this branch. Run #166 belongs to the separate historical PR branch and is not evidence for this branch. No physical-device or WhatsApp acceptance has been performed. PR #1 remains OPEN and DRAFT. See [branch consolidation record](docs/BRANCH_CONSOLIDATION.md).

## 1. Purpose

VoiceDrop is an offline Android media player for prerecorded customer greetings. It imports audio files and video files from local device storage, but plays **audio only**: when a video is selected, VoiceDrop plays its audio track and never displays the video. The user manually starts and stops a WhatsApp voice-note recording; WhatsApp records the sound through the phone microphone. The user reviews and sends the voice note manually. Imported media remains on the device; there is no server upload.

Workflow:
1. Open the customer chat in WhatsApp Messenger or WhatsApp Business.
2. Start and lock WhatsApp's voice-note recording using WhatsApp's own controls.
3. Put WhatsApp and VoiceDrop into Android split-screen (the primary workflow).
4. Select and play the greeting in VoiceDrop.
5. Return to WhatsApp, stop the recording, review it, and send it manually.

The user reported a manual same-phone playback test that produced a usable voice note, with a slight whoosh in some parts. This is user-reported evidence for the manual setup only. It does not verify VoiceDrop playback, app lifecycle behavior, audio quality, or compatibility after software updates.

## 2. Confirmed requirements

- Name: **VoiceDrop**; clean, minimal interface.
- Multiple greetings organized into categories, with favourites.
- Import local audio and video through Android's system file picker. Video is an audio source only: play its audio track without rendering video frames.
- Support common audio formats and video containers/codecs where the device's Android decoders support them; detect files with no usable audio track and show clear errors for unsupported, corrupt, or silent media.
- Provide playback volume controls and investigate safe speech-clarity improvements. Do not promise to clean up WhatsApp microphone capture or remove room noise; validate any playback processing with recorded tests before enabling it.
- Play, pause, resume, stop, seek where supported, and volume controls.
- Split-screen is the default workflow.
- Provide a floating playback control if reliable on target HyperOS.
- Support both WhatsApp Messenger and WhatsApp Business through the user's manual workflow.
- Keep audio and metadata local; no account, backend, or runtime internet connection.
- Build and APK delivery must be manageable from the user's Android phone using GitHub's website and Actions.

### Explicit non-goals

- No WhatsApp API, unofficial WhatsApp client/library, or WhatsApp internal access.
- No auto-replies, automated sending, recipient selection, or message automation.
- VoiceDrop does not record microphone audio and must not request `RECORD_AUDIO`.
- No backend, analytics, ads, telemetry, subscriptions, or paid app-builder.
- No root, Shizuku, virtual microphone injection, or ADB requirement for normal use.
- No guarantee that every codec/container works on every device.

## 3. Device baseline

Details supplied from device screenshots during planning. Recheck if device or app versions change.

| Item | Baseline |
|---|---|
| Device | Redmi Note 14 4G |
| Model | 24117RN76G |
| Android | 16 |
| Software | HyperOS 3.0.302.0.WOGMIXM.C08 |
| SoC | MediaTek Helio G99-Ultra |
| RAM | 8 GB physical + 8 GB extended |
| Storage | 256 GB; 51.4 GB free at screenshot time |
| WhatsApp Messenger | 2.26.47.82 (2026-12-05) |
| WhatsApp Business | 2.26.47.79 (2026-12-04) |

These are dated baseline details, not claims that versions remain current.

## 4. Technical direction

- Native Android app using Kotlin and Jetpack Compose.
- Use Android Storage Access Framework for user-selected files; avoid broad storage access.
- Copy imported files to app-private storage; persist categories, favourites, and metadata locally. Choose Room or a simpler store during architecture review.
- Use AndroidX Media3 (or a justified equivalent) to inspect media tracks and play audio from both audio files and video containers. Do not attach a video surface or render video frames; verify audio-track selection and behavior for video files with multiple/no audio tracks.
- Preserve the imported source by default; do not transcode or recompress media merely to play it. Check codec/container support against the actual Android decoder capabilities.
- Treat playback clarity and WhatsApp voice-note capture quality as separate measurements. VoiceDrop can control the sound it plays, but WhatsApp records acoustically through the phone microphone; speaker output, room noise, microphone position, WhatsApp processing, and device behavior affect the resulting note.
- Evaluate output level, clipping/distortion, speech intelligibility, and optional EQ/loudness processing using repeatable A/B recordings. Only ship processing that improves measured intelligibility without introducing clipping, artifacts, or disruptive latency. Keep effects optional or omit them if results are not consistently better.
- ExoPlayer audio-focus handling and headset-disconnect pause are configured. Verify that WhatsApp voice-note recording does not cause an unwanted focus interruption on the target device.
- Media3 MediaSessionService is implemented in source; lifecycle, notification, interruption, and process-recreation behavior still require coverage.
- Make the activity resizable and split-screen-friendly. Android/system controls windowing; the app cannot force every OEM behavior.
- Floating overlay is optional. Request “display over other apps” permission only after the user explicitly enables it. If unstable or blocked on HyperOS, document the blocker and retain split-screen.
- Runtime should remain offline.

## 5. $0 build and billing policy

- Use standard GitHub-hosted Ubuntu runners only.
- GitHub documents included Actions minutes for private repositories and free standard runners for public repositories. Private usage beyond the included allowance may be billed. Confirm this account's current quota and billing controls before repeated builds.
- The owner explicitly chose to make this repository public. Treat all source, commit history, workflow logs, and downloadable artifacts as public; never commit secrets, personal/customer data, or private audio.
- Do not enable paid overages, larger runners, paid builders, or paid services. Stop if a workflow could incur a charge.
- Minimize runs; use Gradle caching, concurrency cancellation, job timeouts, and short-lived APK artifacts (target retention: 7 days).
- Never commit signing keys, passwords, tokens, customer data, or private audio. Debug APKs do not need release signing secrets.

Billing references to recheck before modifying workflow/account settings:
- https://docs.github.com/en/actions/concepts/billing-and-usage
- https://docs.github.com/en/billing/concepts/product-billing/github-actions
- https://docs.github.com/en/billing/concepts/budgets-and-alerts

## 6. Phased development plan

Phases are sequential. A phase is not complete merely because code exists. Record commit SHA, Actions run URL/ID and conclusion, test results, and device evidence as relevant. Mark each criterion **PASS**, **FAIL**, **BLOCKED**, or **NOT RUN**.

### Phase 0 — Repository, documentation, and cost controls
**Tasks:** Create dedicated repository; confirm public visibility by owner approval; commit this README first; verify Actions permissions and current included minutes/billing controls; establish branch and commit conventions.

**Acceptance:** Repository exists and is public; README and cost guardrails are documented; Actions permissions are reviewed; no paid service or paid overage is enabled. Owner-side billing/quota confirmation is still required before repeated builds.

**Status:** PARTIAL — repository is public and GitHub documents standard GitHub-hosted runners as free for public repositories. Workflow is restricted to `ubuntu-latest`; artifact retention is seven days. Account-specific artifact/storage billing and repository Actions policy are not exposed by the repository connector and remain UNKNOWN. The public runner compute path is compatible with the $0 requirement. See GitHub's [Actions billing guidance](https://docs.github.com/en/billing/concepts/product-billing/github-actions).

### Phase 1 — Requirements and baseline evidence
**Tasks:** Convert product requirements into uniquely identified testable requirements; record the manual playback test as user-reported evidence; define audio samples and record Android/WhatsApp versions.

**Acceptance:** Requirements trace to tests; both WhatsApp apps are included; manual baseline is distinguished from app test results; unknowns and risks are listed.

**Documents:** `docs/REQUIREMENTS.md`; `docs/TEST_PLAN.md`.

**Status:** COMPLETE — stable requirements IDs are mapped to planned tests; both WhatsApp variants are covered; manual baseline is separated from app verification.

### Phase 2 — Android project foundation
**Tasks:** Create Kotlin/Compose project; select application ID and versioning; configure Gradle wrapper, JDK, Android SDK and plugin versions; add theme/navigation and basic app shell.

**Acceptance:** Clean Gradle build passes in Actions; debug APK assembles; app installs and launches on Redmi; no unnecessary permissions.

**Status:** CI VERIFIED; DEVICE CHECK PENDING — Kotlin/Compose project builds, unit tests pass, API 36 emulator instrumentation passes (1 test, 0 failures), manifest audit passes, and APK artifacts are uploaded in [Run #10](https://github.com/jaackdoe35-sudo/VoiceDrop/actions/runs/48143207156). Installation and launch on the target Redmi Note 14 remain pending.

### Phase 3 — GitHub Actions APK pipeline
**Tasks:** Add `.github/workflows/android-ci.yml`; use standard Ubuntu runner; set up JDK/Android SDK; validate wrapper; run checks and assemble debug APK; upload artifact with short retention. Support manual dispatch and controlled push/PR triggers.

**Acceptance:** Workflow succeeds; APK artifact is downloadable; run URL, SHA, logs and expiry recorded; no paid runner/service used.

**Status:** PIPELINE CONFIGURED; ACTIVE-BRANCH CI PENDING — workflow includes JVM tests, debug APK assembly, API 36 emulator instrumentation, merged-manifest permission allowlisting, and seven-day artifacts. The workflow now triggers on pushes to `implementation-completion`, so active-branch verification runs without merging to `main`.

### Phase 4 — Media-source architecture and compatibility
**Tasks:** Confirm the supported import/playback design for audio files and video containers; document how Media3 identifies audio tracks; define handling for videos with multiple audio tracks, no audio track, unsupported codecs, corrupt files, and unusually large files. Build a device-oriented sample compatibility matrix before committing to broad format claims.

**Acceptance:** Architecture explicitly guarantees audio-only playback from video; no video surface or frame rendering is used; supported formats are tied to tested device decoders; failure cases have defined user-facing behavior.

**Status:** IMPLEMENTED IN SOURCE; DEVICE MATRIX PENDING — audio-only policy, strict MIME classification, dual-audio and video-only fixtures, and malformed-media failure handling are present. Actual supported codecs remain device-specific and will be recorded during Redmi acceptance.

### Phase 5 — Audio/video import and local library
**Tasks:** Extend the system file picker to accept audio and video. Copy user-selected media into app-private storage; retain source bytes without lossy conversion; store metadata, categories, and favourites. Clearly distinguish audio and video items in the library. Reject or explain items that cannot provide a playable audio track.

**Acceptance:** Audio and video import work through Android's picker without broad storage permission; items survive app restart; source integrity is preserved; library metadata persists; unsupported, corrupt, oversized, and no-audio-track files fail safely with actionable messages.

**Status:** IMPLEMENTED IN SOURCE; AUTOMATED VERIFICATION PENDING — system picker, app-private copy, metadata/SHA-256, categories, favourites, search, sorting, delete, missing-file recovery, and storage-reserve-aware streaming copy are present. Repository and UI regression tests are included in the active test suite.

### Phase 6 — Audio-only playback engine and controls
**Tasks:** Implement playback for audio files and audio tracks inside video containers. Ensure video is never rendered. Add play, pause, resume, stop, seek where supported, volume, playback progress, and clear player-error states. Handle track selection where the media contains more than one audio track.

**Acceptance:** Tested audio files and video files play sound with no visible video; controls match actual playback state; seeking and duration are correct where supported; unsupported or silent video files do not crash the app; VoiceDrop never captures microphone audio.

**Status:** IMPLEMENTED IN SOURCE; AUTOMATED VERIFICATION PENDING — Media3 audio-only playback, current-versus-selected item targeting, track selection, session metadata, audio focus, and no-audio/malformed-file error paths are present. Dual-audio, video-only, malformed-media, and selected-playback regression tests are included.

### Phase 7 — Playback clarity and sound-quality improvements
**Tasks:** Establish a baseline using representative speech samples and repeatable WhatsApp recordings. Measure source level, peak/clipping behavior, speech intelligibility, distortion/artifacts, and perceived loudness. Evaluate playback gain, optional equalization or loudness processing only where supported and beneficial. Preserve original source media and avoid unnecessary transcoding. Compare processed and unprocessed playback under the same device, speaker-volume, room, and microphone-position conditions.

**Acceptance:** A documented A/B test shows whether each proposed enhancement helps. Any shipped enhancement has a safe default, can be disabled where appropriate, and does not create clipping, distortion, or disruptive latency. If processing does not reliably improve results, retain clean playback and document the limitation instead of adding harmful effects. Do not claim that VoiceDrop can directly improve WhatsApp's microphone, noise cancellation, or post-recording processing.

**Status:** IMPLEMENTATION DECISION COMPLETE — clean, unprocessed playback is the selected baseline. No DSP is shipped because there is no controlled evidence that processing improves WhatsApp captures. Optional EQ/normalization is deferred, not a blocker for the agreed player. Any future processing requires the documented A/B gate.

### Phase 8 — Background playback lifecycle
**Tasks:** Determine whether audio continues reliably when VoiceDrop loses focus or moves behind WhatsApp; add a media-playback foreground service only if lifecycle tests demonstrate it is required. Handle interruptions and lifecycle transitions for both audio-file and video-audio playback.

**Acceptance:** No unexplained playback stop, stuck playback, duplicate playback, or service leak; notification and foreground-service permissions are correct; background behavior is tested and documented on the target Redmi.

**Status:** IMPLEMENTED IN SOURCE; DEVICE ACCEPTANCE PENDING — MediaSessionService, app-opening notification intent, audio focus, headset-disconnect pause policy, screen-off wake mode, task-removal cleanup, Activity controller binding, and controller reconnection are implemented. Instrumentation coverage includes focus transitions. Headset-disconnect pause is configured in Media3 and requires a physical headset-disconnect test because Android protects the noisy-route broadcast. Screen-off, actual notification shade interaction, and OS process-death recovery require target-device acceptance.

### Phase 9 — Split-screen WhatsApp workflow
**Tasks:** Make the library and player usable in narrow split-screen layouts; document HyperOS split-screen launch; test WhatsApp Messenger and WhatsApp Business separately while their own voice-note recorder is active. Test both audio-file and video-audio sources.

**Acceptance:** Both apps remain operable; audio from VoiceDrop is captured as a newly recorded voice note (not forwarded); speech is intelligible; video remains undisplayed; whoosh, echo, clipping, delay, volume variation, and interruptions are recorded across repeat trials.

**Status:** IMPLEMENTED IN SOURCE; DEVICE ACCEPTANCE PENDING — resizable split-screen layout, compact-height volume dialog, selected-item playback controls, missing-file state, and library management are implemented. Compose tests cover 360x540 dp reachability. Messenger and Business recording workflows require manual acceptance.

### Phase 10 — Audio quality, format, and reliability regression
**Tasks:** Run the full test matrix across representative audio/video formats, different speech samples, short and long files, videos with multiple/no audio tracks, repeated playback cycles, focus changes, notifications, screen lock/unlock where relevant, and both WhatsApp variants. Re-run controlled quality comparisons after any playback-processing change.

**Acceptance:** Results are recorded per test; no unexplained crashes, playback leaks, stuck services, source corruption, or data loss; supported-format claims match actual results; output meets the user's agreed intelligibility threshold or limitations are clearly documented.

**Status:** REGRESSION COVERAGE IMPLEMENTED; ACTIVE-BRANCH EXECUTION PENDING — 36 Android instrumentation test methods and 15 JVM unit test methods cover core import, library, playback, track selection, malformed media, lifecycle, audio focus, headset-disconnect policy configuration, and compact UI paths. CI must verify the active branch. Device codec matrix, screen-off behavior, full process-death recovery, and WhatsApp quality remain manual acceptance.

### Phase 11 — Floating playback control (optional)
**Tasks:** Evaluate overlay or a supported equivalent; request overlay permission only when the user explicitly enables the feature; retain split-screen as the primary workflow. Ensure the control operates identically for audio files and video-audio playback.

**Acceptance:** If built, controls work above WhatsApp on target HyperOS and dismiss cleanly; permission denial is handled. If unreliable or blocked, mark BLOCKED and document why rather than compromising core playback.

**Status:** NOT STARTED — optional; split-screen and system media controls remain the primary approach.

### Phase 12 — Packaging and final handover
**Tasks:** Publish the final debug APK artifact; consider signed release only after agreeing safe key management; document installation, audio/video import, audio-only video playback, library management, playback-quality settings, split-screen, optional overlay, permissions, troubleshooting, and local-data deletion.

**Acceptance:** APK artifact is verified; installation and audio-only workflows are tested on the Redmi; both WhatsApp variants have separate results; the successful Actions run and final commit are linked; known compatibility and quality limitations are explicit.

**Status:** PENDING VERIFICATION AND DEVICE ACCEPTANCE — final debug APK is produced by CI after the active branch passes. Target-device installation, both WhatsApp variants, and the final handover report remain outstanding.

## 7. Test matrix

| Test ID | Test | Expected result | Evidence | Status |
|---|---|---|---|---|
| IMP-01 | Import supported audio | Appears in local library | Screenshot/log | NOT RUN |
| IMP-02 | Import supported video with audio | Appears in library and is identified as an audio-only playback source | Screenshot/log | NOT RUN |
| IMP-03 | Import unsupported/corrupt media | Clear error; app remains stable | Screenshot/log | NOT RUN |
| IMP-04 | Import video with no audio track | Clear explanation; no silent/blank playback | Screenshot/log | NOT RUN |
| IMP-05 | Verify imported source integrity | Stored source matches imported bytes | SHA-256 comparison | NOT RUN |
| LIB-01 | Create category and assign media | Persists after restart | Screenshot/log | NOT RUN |
| LIB-02 | Favourite/unfavourite media | State persists | Screenshot/log | NOT RUN |
| PLAY-01 | Play/pause/resume/stop/seek | Controls match playback | Screen recording/log | NOT RUN |
| PLAY-02 | Play a video source | Audio plays; no video frame is rendered | Screen recording | NOT RUN |
| PLAY-03 | Video with multiple audio tracks | Intended/default track is selected or selection is exposed clearly | Test media + logs | NOT RUN |
| PLAY-04 | Unsupported codec/container | Actionable error; no crash | Screenshot/log | NOT RUN |
| QUAL-01 | Compare unprocessed and processed playback | Any enabled processing measurably improves clarity without clipping/artifacts | Controlled A/B recordings | NOT RUN |
| QUAL-02 | Compare resulting WhatsApp voice notes | Intelligibility, whoosh, echo, clipping, and level are documented | Original samples + recordings | NOT RUN |
| LIFE-01 | Switch VoiceDrop/WhatsApp and background playback | Playback lifecycle behaves as designed | Screen recording/log | NOT RUN |
| WA-01 | Messenger recording + audio-file playback | Greeting captured as a new voice note | Audio comparison | NOT RUN |
| WA-02 | Business recording + audio-file playback | Greeting captured as a new voice note | Audio comparison | NOT RUN |
| WA-03 | Messenger and Business + video-audio playback | Video's audio is captured as a new voice note; no video shown | Audio comparison/screen recording | NOT RUN |
| WA-04 | Send and inspect voice note | Sent as a new voice note, not forwarded | Recipient screenshot | NOT RUN |
| SPLIT-01 | Split-screen recording/playback | Both apps usable in narrow layout | Screen recording | NOT RUN |
| FLOAT-01 | Optional floating control | Usable above WhatsApp after permission | Screen recording | NOT RUN |
| REG-01 | Repeated audio/video playback and recording cycles | No crash, stuck playback, source mutation, or data loss | Logs/report | NOT RUN |

## 8. Permissions and privacy review

Review the final merged manifest; do not assume permissions based on design alone.

- No `RECORD_AUDIO`: WhatsApp records the microphone.
- Video import uses the system file picker; do not request camera or broad media-library permissions solely for import.
- No contacts, SMS, phone, accessibility, notification-listener, or WhatsApp private-storage access.
- Use system file picker instead of broad storage access.
- Foreground media playback may require service and notification permissions depending on final design.
- `SYSTEM_ALERT_WINDOW` is relevant only if optional overlay is implemented.
- No network permission unless a future requirement is explicitly approved.

## 9. Target repository structure

```text
VoiceDrop/
├── README.md
├── app/src/main/ (manifest, Kotlin source, resources)
├── app/src/test/
├── app/src/androidTest/
├── gradle/
├── .github/workflows/android-ci.yml
├── docs/TEST_PLAN.md
├── docs/TEST_RESULTS.md
├── docs/ARCHITECTURE.md
├── docs/PROJECT_STATE.md
├── build.gradle.kts
├── settings.gradle.kts
└── gradlew
```

Keep `docs/PROJECT_STATE.md` current. At each checkpoint record: current phase; last completed phase; branch; latest commit SHA; latest Actions run URL/ID and conclusion; APK artifact link/expiry; tests passed/failed/not run; blockers; exact next action.

## 10. Execution and evidence rules

1. Follow phase order; do not skip failed acceptance criteria.
2. Inspect repository state before changes; never overwrite unrelated work.
3. Use small descriptive commits; never force-push or delete branches without approval.
4. Run relevant checks after meaningful changes; Actions is the APK build authority.
5. Capture raw failure logs before fixing failures.
6. Separate verified results, user-reported results, assumptions, and unknowns.
7. Never claim an APK was installed, tested, or shared unless evidence supports it.
8. Do not incur costs. Stop before any action that could trigger paid usage.
9. Do not expand scope without approval.
10. Update this README and `docs/PROJECT_STATE.md` after meaningful milestones.

## 11. Current verified / unverified / unknown state

### VERIFIED
- User selected GitHub Actions as build route.
- User selected VoiceDrop, categories/favourites, clean/minimal UI, common audio formats, split-screen default, and floating playback control if feasible.
- User reported a manual same-phone playback-to-WhatsApp-recording test that produced a usable voice note with slight whoosh in some parts.
- Dedicated repository `jaackdoe35-sudo/VoiceDrop` exists, is public (verified 2026-12-08 after owner authorization), and connected GitHub account has admin/push access.
- Phase 1 requirements-to-test traceability review is complete.
- Phase 2 Kotlin/Compose source compiled and assembled in Run #10; unit tests passed; API 36 emulator instrumentation passed (1 test, 0 failures); merged manifest was inspected; debug APK artifacts uploaded. Target-device install and launch remain unverified.
- Repository has default branch `main` and an initial commit.
- The active implementation work is on `implementation-completion`; PR #1 is separately OPEN and DRAFT on `phase7-speech-clarity`. The draft PR has not been merged or marked ready.
- The latest recorded CI success (Run #62) is on an older source commit; `implementation-completion` currently has no recorded Actions run.

### UNVERIFIED
- Target Redmi Note 14 installation and launch.
- Actual account Actions minutes, artifact storage quota, and billing/spending controls.
- VoiceDrop app playback during WhatsApp recording.
- Output quality from app rather than manual test method.
- Split-screen behavior with both WhatsApp variants on HyperOS 3.
- Floating overlay compatibility.
- Support for every requested audio codec/container.

### UNKNOWN / PENDING
- Whether all common audio formats are supported by device.
- Whether HyperOS permits a reliable always-on-top overlay.

## 12. Resume instructions for a new chat

1. Read this entire README first.
2. Read `docs/PROJECT_STATE.md` if present; use it as latest checkpoint only after verifying its commit/run evidence.
3. Verify live repository branch, latest commit, Actions runs, and artifacts. Do not rely only on written status.
4. Report VERIFIED, UNVERIFIED, and BLOCKED items from live evidence.
5. Continue from exact next action in `docs/PROJECT_STATE.md`; do not repeat completed phases or skip failed criteria.
6. Preserve $0 budget, offline runtime, manual WhatsApp workflow, and no-microphone-permission scope.
7. Update state documentation after each meaningful phase.

**Immediate next action:** Run the complete CI workflow against `implementation-completion`, fix any build/test failures, and repeat until green. Then perform the target Redmi installation, screen-off/headset/notification/process-lifecycle checks, codec matrix, and separate WhatsApp Messenger/Business split-screen capture trials. Keep DSP disabled and the optional overlay deferred. Do not merge PR #1 or merge the implementation branch into `main`.
