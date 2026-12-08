# VoiceDrop

**Project:** Native Android application  
**Repository:** https://github.com/jaackdoe35-sudo/VoiceDrop  
**Target device:** Redmi Note 14 4G · Android 16 · HyperOS 3  
**Build route:** GitHub Actions on standard GitHub-hosted Ubuntu runners  
**Budget:** $0. Do not enable paid builders, APIs, larger runners, or paid services.

> **Status — 2026-12-08: CI build and API 36 emulator smoke test pass; target-device installation remains pending.** Run #10 completed successfully: unit tests and APK assembly passed, the Compose instrumentation test passed (1/1), the merged manifest was collected, and both debug APKs were uploaded. The target Redmi Note 14 install/launch check has not yet been performed.

## 1. Purpose

VoiceDrop is an offline Android audio player for prerecorded customer greetings. The user manually starts and stops a WhatsApp voice-note recording; VoiceDrop plays the selected greeting while WhatsApp records through the phone microphone. The user reviews and sends the voice note manually.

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
- Import local audio through Android's system file picker.
- Support common audio formats where the device's Android decoders support them; show clear errors for unsupported/corrupt files.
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
- Evaluate AndroidX Media3 for playback.
- Avoid unnecessary audio-focus requests if they interrupt WhatsApp recording. Verify actual behavior on device; Android/HyperOS audio routing and WhatsApp capture processing may affect results.
- Add a media-playback foreground service only if lifecycle tests demonstrate it is needed.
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

**Acceptance:** Repository exists and is verified public by explicit owner approval; README committed; public-source exposure acknowledged; Actions permissions reviewed; no paid service or paid overage enabled; documentation validation workflow can run. No app code before this phase is complete.

**Status:** IN PROGRESS — repository visibility verified public on 2026-12-08; documentation updated; account-specific billing controls and Actions policy remain pending.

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

**Status:** CI PIPELINE OPERATIONALLY VERIFIED in Run #10; phase acceptance tracking remains subordinate to completing Phase 2's target-device gate.

### Phase 4 — Audio import and local library
**Tasks:** Import through system picker; validate/copy supported audio to app-private storage; build library list, metadata, categories, favourites, and file management.

**Acceptance:** Imports survive restart; category/favourite state persists; unsupported/corrupt files show actionable errors; no broad storage permission.

**Status:** PLANNED.

### Phase 5 — Playback engine and controls
**Tasks:** Implement play, pause, resume, stop, seek where supported, volume, playback state, and interruption handling. Evaluate audio-focus behavior for WhatsApp capture.

**Acceptance:** Controls reflect actual player state; supported files play; errors are clear; app-focus changes behave as designed; VoiceDrop never captures microphone audio.

**Status:** PLANNED.

### Phase 6 — Background playback lifecycle
**Tasks:** Determine whether playback continues reliably when VoiceDrop loses focus/backgrounds; add a media playback foreground service only if required.

**Acceptance:** No unexplained playback stop, stuck playback, or service leak; notification/permissions correct; behavior tested and documented on target device.

**Status:** PLANNED.

### Phase 7 — Split-screen WhatsApp workflow
**Tasks:** Make app resizable and usable in narrow layout; document HyperOS split-screen launch; test Messenger and Business separately with locked voice-note recording.

**Acceptance:** Both apps remain operable; VoiceDrop playback is captured; recording is a newly created voice note, not forwarded; audio intelligible. Record whoosh, clipping, delay, volume variation, interruptions; repeat trials with multiple greetings.

**Status:** PLANNED.

### Phase 8 — Floating playback control (optional)
**Tasks:** Evaluate overlay or supported equivalent; request overlay permission only when user enables feature; retain split-screen regardless.

**Acceptance:** If built, controls work above WhatsApp on target HyperOS; overlay dismisses cleanly; permission denial handled. If unreliable/blocked, mark BLOCKED and document why.

**Status:** PLANNED — feasibility unverified.

### Phase 9 — Quality, reliability, regression
**Tasks:** Repeat test matrix across both WhatsApp apps, supported formats, durations, focus changes, notifications, screen lock/unlock where relevant, and repeated play/stop cycles.

**Acceptance:** Results recorded per test; no unexplained crashes, playback leaks, stuck services, or data loss; output meets user's acceptable quality threshold; limitations explicit.

**Status:** PLANNED.

### Phase 10 — Packaging and final handover
**Tasks:** Publish final debug APK artifact; consider signed release only after agreeing safe key management; document installation, import, library management, split-screen, optional overlay, permissions, troubleshooting, and data deletion.

**Acceptance:** APK artifact verified; installation and core workflow tested on Redmi; successful Actions run and final commit linked; outstanding issues and next steps documented.

**Status:** PLANNED.

## 7. Test matrix

| Test ID | Test | Expected result | Evidence | Status |
|---|---|---|---|---|
| IMP-01 | Import supported audio | Appears in local library | Screenshot/log | NOT RUN |
| IMP-02 | Import corrupt/unsupported audio | Clear error; app stable | Screenshot/log | NOT RUN |
| LIB-01 | Create category and assign greeting | Persists after restart | Screenshot/log | NOT RUN |
| LIB-02 | Favourite/unfavourite greeting | State persists | Screenshot/log | NOT RUN |
| PLAY-01 | Play/pause/resume/stop/seek | Controls match playback | Screen recording/log | NOT RUN |
| PLAY-02 | Switch VoiceDrop/WhatsApp | Playback behaves as designed | Screen recording | NOT RUN |
| WA-01 | Messenger recording + playback | Greeting captured as new voice note | Audio comparison | NOT RUN |
| WA-02 | Business recording + playback | Greeting captured as new voice note | Audio comparison | NOT RUN |
| WA-03 | Send and inspect voice note | Sent as new voice note, not forwarded | Recipient screenshot | NOT RUN |
| SPLIT-01 | Split-screen recording/playback | Both apps usable | Screen recording | NOT RUN |
| FLOAT-01 | Optional floating control | Usable above WhatsApp after permission | Screen recording | NOT RUN |
| REG-01 | Repeated play/record cycles | No crash, stuck playback, or data loss | Logs/report | NOT RUN |

## 8. Permissions and privacy review

Review the final merged manifest; do not assume permissions based on design alone.

- No `RECORD_AUDIO`: WhatsApp records the microphone.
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

**Immediate next action:** Install the Run #10 debug APK on the target Redmi Note 14 and verify launch. Do not begin Phase 4 audio import until the Phase 2 target-device acceptance gate is satisfied.
