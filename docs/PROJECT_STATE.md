# VoiceDrop — Project State

**Checkpoint date:** 2026-12-08 19:35 UTC  
**Repository:** https://github.com/jaackdoe35-sudo/VoiceDrop  
**Visibility:** Public  
**Default branch:** main  
**Latest commit:** `f4b0b9dc83965e953f1c4015e9d2167b9150fc00`

## Current phase

**Phase 2 — Android foundation: CI build and emulator smoke test verified; target-device installation remains pending.**

Phase 1 requirements and test traceability are complete. The Kotlin/Compose foundation compiles, unit tests pass, the debug APK assembles, and the Compose instrumentation test executes successfully on an API 36 software-emulated Android device. Phase 2 is not accepted until installation and launch are verified on the target Redmi Note 14.

## Latest CI evidence

- **Workflow run:** [Run #10](https://github.com/jaackdoe35-sudo/VoiceDrop/actions/runs/48143207156)
- **Run ID:** 48143207156
- **Conclusion:** SUCCESS
- **Commit:** `f4b0b9dc83965e953f1c4015e9d2167b9150fc00`
- **Workflow:** `.github/workflows/android-ci.yml`
- **Emulator:** API 36, x86_64, Pixel 2 profile
- **Runner acceleration:** GitHub-hosted runner did not expose usable KVM. The workflow selected TCG software emulation; emulator boot completed, and instrumentation executed successfully.
- **Build:** `BUILD SUCCESSFUL`
- **Instrumentation:** 1 test, 0 failures, 0 errors, 0 skipped.
- **Passing test:** `emptyLibraryScreenShowsExpectedContent`
- **Merged manifest:** collected and inspected. No `RECORD_AUDIO` or `INTERNET` permission. Main activity is exported and resizable.
- **APK upload:** successful.

### APK artifact

- **Artifact:** `voicedrop-debug-apks`
- **Artifact ID:** 16207026304
- **Expires:** 2026-12-15 19:35 UTC
- **ZIP SHA-256:** `d0913ca93876786276521057cff0114a4b67ee39fed9c6cdf9963cd9084c38e5`
- **App APK:** `debug/app-debug.apk`, 13,033,841 bytes
- **App APK SHA-256:** `5a25ab8d2321b7c724eb9b8a2da2088f3f408a867fa673420f8712c91b03882b`
- **Instrumentation APK:** `androidTest/debug/app-debug-androidTest.apk`, 1,123,994 bytes
- **Verification artifact:** `voicedrop-build-verification`, ID 16207616866, expires 2026-12-15 19:34:58 UTC.
- **Verification ZIP SHA-256:** `079c51dd73eec893b57a0dabbe9ae765e20f6db501bc0ced0d88a32f5e873041`

## Implemented toolchain baseline

- AGP 9.4.1
- Gradle wrapper 9.8.1
- Kotlin / Compose compiler plugin 2.5.0
- Compose BOM 2026.12.00
- Activity Compose 1.13.0
- Java 17
- compileSdk 37.1, targetSdk 36, minSdk 26
- Application ID: `com.jaackdoe.voicedrop`

## Verification status

| Check | Status | Evidence / limitation |
|---|---|---|
| Repository public / main | PASS | GitHub repository metadata |
| Phase 1 requirements mapped | PASS | Requirements and test plan committed |
| Gradle wrapper validation | PASS | Run #10 |
| Unit tests | PASS | `testDebugUnitTest` completed in Run #10 |
| Debug APK assembly | PASS | `assembleDebug` completed; APK uploaded |
| Android test APK assembly | PASS | `assembleDebugAndroidTest` completed |
| API 36 emulator boot | PASS | Emulator boot completed in Run #10 |
| Compose instrumentation | PASS | 1 test passed, 0 failures |
| Merged manifest audit | PASS | No RECORD_AUDIO or INTERNET; resizable main activity |
| APK artifact upload | PASS | Artifact ID 16207026304 |
| Install / launch on Redmi Note 14 | PENDING | Requires user-side installation and launch check |
| Split-screen / WhatsApp tests | NOT RUN | Requires target device and implemented playback |
| Audio import / playback | NOT IMPLEMENTED | Later phases |

## Cost and privacy constraints

- $0 budget; use standard public GitHub-hosted runners only.
- Artifact retention: 7 days.
- Offline runtime; no backend or telemetry.
- No microphone permission or WhatsApp automation.
- Private/customer recordings must stay out of repository.
- Split-screen is core; overlay remains optional.
- The GitHub runner did not expose KVM in Run #10. TCG software emulation was used; it completed successfully in that run.

## Phase gates

- **Phase 0:** Repository and documentation established. Account-level Actions policy and billing/spending settings still require owner-side screenshot verification as recorded in `docs/PHASE0_CHECKLIST.md`.
- **Phase 1:** COMPLETE.
- **Phase 2:** CI source/build/emulator checks pass; target Redmi installation and launch still pending. Do not start Phase 4 before Phase 2 acceptance.
- **Phase 3:** Workflow now builds and uploads artifacts in Run #10. Record as operational CI evidence; keep phase sequencing and acceptance tracking explicit.
- **Phases 4–10:** Not started.

## Next actions

1. User downloads and installs the debug APK on the Redmi Note 14, then verifies app launch. This is a manual device check; no claim of device installation is made here.
2. Record the device install/launch result and close Phase 2 only after it passes.
3. Continue with the next sequential phase; do not begin audio import before Phase 2 acceptance.
4. Keep README and this file aligned with live GitHub state at the next milestone.
