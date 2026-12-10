# VoiceDrop — Phase 1 Requirements

**Status:** Draft baseline for implementation planning  
**Date:** 2026-12-08  
**Repository:** https://github.com/jaackdoe35-sudo/VoiceDrop

## 1. Scope and operating model

VoiceDrop is an offline Android audio player for prerecorded greetings. WhatsApp remains responsible for microphone capture, voice-note recording, recipient selection, review, and sending. The user operates both apps manually. VoiceDrop must not automate WhatsApp or access its private data.

## 2. Functional requirements

| ID | Requirement | Priority | Acceptance evidence |
|---|---|---|---|
| FR-001 | App launches to a clean, minimal home/library screen. | MUST | Install and launch on target device; screenshot |
| FR-002 | User can import an audio file using Android's system document picker. | MUST | Import test and resulting library entry |
| FR-003 | Imported audio is stored locally in app-private storage. | MUST | Restart/offline persistence test; storage inspection where practical |
| FR-004 | User can browse available greetings. | MUST | Library screenshot and interaction test |
| FR-005 | User can create/manage categories and assign greetings. | MUST | Category persistence test |
| FR-006 | User can mark/unmark greetings as favourites. | MUST | Favourite persistence test |
| FR-007 | User can play, pause, resume, and stop a greeting. | MUST | Playback control test |
| FR-008 | User can seek where the selected media/decoder supports seeking. | SHOULD | Seek test on supported sample |
| FR-009 | User can adjust playback volume without assuming WhatsApp recording gain is controlled. | SHOULD | Volume test and recorded-output comparison |
| FR-010 | Unsupported or corrupt media produces a clear error without crashing. | MUST | Negative import/playback tests |
| FR-011 | App remains usable in Android split-screen with WhatsApp. | MUST | Device screen recording |
| FR-012 | Playback can be captured by WhatsApp Messenger's own voice-note recording when user manually operates both apps. | MUST | Recorded voice-note sample and repeatable test log |
| FR-013 | The same workflow works with WhatsApp Business. | MUST | Separate recorded sample and test log |
| FR-014 | Imported library and metadata remain available after app/process restart. | MUST | Restart persistence test |
| FR-015 | App handles playback interruption and return-to-app predictably. | MUST | Interruption/lifecycle test |
| FR-016 | Floating playback controls may be provided only if reliable on target HyperOS; split-screen remains available regardless. | OPTIONAL | Overlay permission and behavior test, or documented deferral |
| FR-017 | App works without a network connection during normal use. | MUST | Airplane-mode functional test |
| FR-018 | App does not request microphone, contacts, SMS, accessibility, notification-listener, or broad storage permissions. | MUST | Merged manifest and runtime permission audit |
| FR-019 | User can remove an imported greeting from the library and its app-private copy. | MUST | Delete and persistence test |
| FR-020 | User can see the currently selected greeting and playback state clearly. | MUST | UI state test |
| FR-021 | User can optionally enable a speech-oriented playback preset; it is OFF by default and does not alter imported files. | SHOULD | DSP unit coverage and later controlled A/B recording comparison |
| FR-022 | Media with no supported audio track produces a clear message and does not remain silently playing. | MUST | No-audio/unsupported-track case |
| FR-023 | User can search, sort, and filter the local greeting library. | SHOULD | UI state and persistence coverage |
| FR-024 | Playback notification opens VoiceDrop, and removing the app task stops playback without stopping playback when VoiceDrop is merely backgrounded for split-screen. | MUST | Media-session and task-removal lifecycle coverage |

## 3. Non-functional requirements

| ID | Requirement | Acceptance |
|---|---|---|
| NFR-001 | $0 operating/build budget | Standard GitHub-hosted Ubuntu runners only; no paid services or larger runners |
| NFR-002 | Offline-first | Core library and playback function with network disabled |
| NFR-003 | Privacy | No backend, analytics, ads, telemetry, account, or upload of audio |
| NFR-004 | Minimal permissions | Use system picker; no microphone capture |
| NFR-005 | Stability | No crash, stuck playback, or unreleased playback resource in defined regression tests |
| NFR-006 | Compatibility | Validate on supplied Redmi Note 14 4G / Android 16 / HyperOS 3 baseline |
| NFR-007 | Maintainability | Kotlin/Compose, documented architecture, automated build and tests |
| NFR-008 | Honest format support | Support only formats verified on target Android decoder/player; report limitations |
| NFR-009 | Manual control | User manually starts/stops, reviews, and sends WhatsApp voice notes |
| NFR-010 | Public repository hygiene | No credentials, signing keys, private/customer recordings, or personal data committed |

## 4. Explicit exclusions

- No WhatsApp API, unofficial client, private database access, or WhatsApp automation.
- No auto-reply, message sending, recipient selection, or scheduled messaging.
- No microphone recording or virtual microphone injection.
- No root, Shizuku, ADB dependency for normal app use.
- No cloud sync, server, analytics, advertisements, or network runtime dependency.
- No promise that every audio codec/container is supported.
- No guarantee that recording quality is identical across WhatsApp versions, device firmware, or audio routing conditions.

## 5. Baseline evidence and known uncertainty

**User-reported baseline:** The user manually played audio on the same phone while WhatsApp recorded a voice note. They reported that it sounded usable, with a slight whoosh in some portions.

This is not a VoiceDrop app test and does not establish:
- app lifecycle behavior;
- split-screen reliability;
- consistent capture quality;
- compatibility with both WhatsApp variants;
- supported codec list;
- overlay feasibility.

Target device details supplied by the user:
- Redmi Note 14 4G, model 24117RN76G;
- Android 16, HyperOS 3.0.302.0.WOGMIXM.C08;
- MediaTek Helio G99-Ultra;
- WhatsApp Messenger 2.26.47.82 (2026-12-05);
- WhatsApp Business 2.26.47.79 (2026-12-04).

Recheck versions before final regression because they may change.

## 6. Implementation constraints

- Kotlin + Jetpack Compose.
- Android Storage Access Framework for import.
- App-private storage for imported copies.
- Evaluate AndroidX Media3 for playback.
- No `RECORD_AUDIO` permission.
- Use AndroidX Media3 MediaSessionService for background playback and platform media controls; validate lifecycle behavior before acceptance.
- Speech-clarity processing is optional, disabled by default, and must not modify imported source files.
- Overlay is optional and must not block split-screen fallback.
- Use standard GitHub-hosted Ubuntu runners only; short artifact retention (target 7 days); no larger runners or paid services.

## 8. Requirements-to-test traceability

Every MUST requirement maps to at least one planned test or documented review. Passing status still requires executed evidence.

| Requirement | Planned verification |
|---|---|
| FR-001 | T-001 |
| FR-002 | T-004 |
| FR-003 | T-004, T-022 |
| FR-004 | T-004 |
| FR-005 | T-006 |
| FR-006 | T-007 |
| FR-007 | T-009 |
| FR-008 | T-010 |
| FR-009 | T-011, T-017 |
| FR-010 | T-005 |
| FR-011 | T-015, T-016 |
| FR-012 | T-012, T-015, T-017 |
| FR-013 | T-016, T-017 |
| FR-014 | T-022 |
| FR-015 | T-013, T-014 |
| FR-016 | T-019, T-020 (optional feature) |
| FR-017 | T-021 |
| FR-018 | T-002 and merged-manifest review |
| FR-019 | T-008 |
| FR-020 | T-009, T-024 |
| FR-021 | T-026, T-027 |
| FR-022 | T-013 |
| FR-023 | T-019 and library UI coverage |
| FR-024 | T-016, T-036 |
| NFR-001 | T-003 and workflow configuration review |
| NFR-002 | T-021 |
| NFR-003 | T-002, T-021 and permission/dependency review |
| NFR-004 | T-002 |
| NFR-005 | T-014, T-023 |
| NFR-006 | All target-device tests, T-001 and T-015 through T-023 |
| NFR-007 | T-003, code review, build/test reports |
| NFR-008 | T-005, T-006 and codec results recorded for AUD-06 |
| NFR-009 | T-018 and manual-operation observation during T-015/T-016 |
| NFR-010 | Public-repository secret/data hygiene review |

## 9. Phase 1 review outcome

**REVIEW COMPLETE — REQUIREMENTS BASELINE ACCEPTED FOR PHASE 2.**

The product scope is sufficiently defined to create the Android project foundation. The requirements-to-test map identifies how every MUST requirement is planned to be verified. This approval does not mean tests have been run; all product tests remain NOT RUN.

## 10. Phase 1 exit criteria

Phase 1 is complete when:
1. Requirements are assigned stable IDs and priorities.
2. Test cases cover all MUST requirements, including both WhatsApp variants.
3. User-reported baseline is clearly separated from app verification.
4. Known uncertainties and exclusions are recorded.
5. Phase 2 technical foundation can be implemented without unresolved product-scope questions.

**Current assessment:** REVIEW COMPLETE. Requirements and planned test coverage are mapped. Phase 1 is accepted; planned tests remain NOT RUN.
