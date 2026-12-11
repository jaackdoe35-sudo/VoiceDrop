# VoiceDrop — Requirements Baseline

**Status:** Accepted minimal product scope  
**Updated:** 2026-12-11  
**Implementation branch:** `implementation-completion`

## 1. Purpose

VoiceDrop is an offline Android media selector and audio player for locally selected audio/video files. A video file is an audio source only: VoiceDrop must play its audio track and must never display or render its video.

## 2. Functional requirements

| ID | Requirement | Priority | Verification |
|---|---|---|---|
| FR-001 | Launch to a clean, minimal media library/player screen. | MUST | UI and target-device launch |
| FR-002 | Select local audio and video files using Android's system document picker. | MUST | Import tests |
| FR-003 | Copy selected media into app-private storage without changing source bytes. | MUST | Stream-copy/integrity tests |
| FR-004 | List imported media in a straightforward library. | MUST | UI test |
| FR-005 | Play audio files and provide play, pause/resume, stop, and progress/seek where supported. | MUST | Player tests |
| FR-006 | For video containers, play only an available audio track; never render video frames or attach a video surface. | MUST | Track-policy tests and source review |
| FR-007 | Reject or clearly report empty, unsupported, corrupt, silent, or video-only media without crashing. | MUST | Negative import/player tests |
| FR-008 | Preserve library metadata and imported files across app restarts. | MUST | Repository/device persistence tests |
| FR-009 | Continue playback while VoiceDrop leaves the foreground, subject to Android lifecycle and audio-focus policy. | MUST | Service tests and physical-device test |
| FR-010 | Enter Android PiP when a playable item is loaded and show Play/Pause/Stop controls for the same audio session. | MUST | PiP instrumentation and physical-device test |
| FR-011 | Handle audio focus, noisy-route events, task removal, and controller lifecycle predictably. | MUST | Automated lifecycle tests and device tests |
| FR-012 | Work without network access during normal import/library/playback use. | MUST | Manifest/source review and offline device test |
| FR-013 | Do not request microphone or unnecessary broad storage permissions. | MUST | Merged-manifest allowlist |
| FR-014 | Keep UI limited to media selection/listing and essential playback controls. | MUST | UI/source review |

## 3. Non-functional requirements

- $0 operating/build budget; use standard GitHub-hosted Ubuntu runners only.
- Kotlin and Jetpack Compose with AndroidX Media3.
- No backend, account, analytics, ads, telemetry, cloud sync, or network runtime dependency.
- No microphone recording, WhatsApp API/private-data access, virtual microphone, or automated messaging/sending.
- No private/customer recordings, credentials, signing keys, or secrets in the public repository.
- Do not claim codec/container support until verified on the target Android device.
- Keep the application simple; changes outside the stated purpose require explicit approval.

## 4. Explicit exclusions

- Video display, video previews, video playback surfaces, and video PiP.
- Non-PiP overlay windows, floating bubbles, and draw-over-other-apps permission.
- Categories, favourites, search, sorting, and elaborate media management.
- Equalizers, DSP, denoising, loudness normalization, or automatic audio enhancement.
- Audio-track selection UI or unnecessary playback settings.
- WhatsApp integration, microphone recording, virtual microphone injection, automated voice-note recording, or sending.
- Backend services, analytics, advertisements, telemetry, accounts, and cloud media storage.

## 5. Requirements-to-test traceability

| Requirement | Verification |
|---|---|
| FR-001 | Compose UI test; physical install/launch |
| FR-002–FR-004 | Repository import tests; UI library test; physical picker test |
| FR-005 | Player instrumentation tests; physical playback test |
| FR-006 | Audio-only track policy tests; no-surface source review; physical video-with-audio test |
| FR-007 | Unsupported/corrupt/video-only negative tests |
| FR-008 | Repository persistence tests; physical restart test |
| FR-009 | MediaSessionService/lifecycle instrumentation; physical background test |
| FR-010 | PiP action/configuration tests; physical PiP entry and control test |
| FR-011–FR-012 | CI merged-manifest allowlist; offline device test |
| FR-013 | UI tests and source review |

## 6. Acceptance boundary

Passing GitHub Actions proves the configured build and emulator tests for the exact commit. It does not prove Redmi/HyperOS codec support, background playback, split-screen behaviour, or WhatsApp capture quality. These require physical-device evidence and must remain UNVERIFIED until performed.

PR #1 must remain OPEN and DRAFT. Do not merge or mark ready.
