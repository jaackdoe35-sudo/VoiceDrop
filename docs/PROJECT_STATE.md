# VoiceDrop — Project State

**Checkpoint:** 2026-12-11  
**Repository:** https://github.com/jaackdoe35-sudo/VoiceDrop  
**Implementation branch:** `implementation-completion`  
**Latest CI-verified commit:** `75edb33938533877d660b048343e41b26c93fc78`  
**Target device:** Redmi Note 14 4G · Android 16 · HyperOS 3  
**Budget:** $0 · standard GitHub-hosted Ubuntu only  
**PR #1:** OPEN and DRAFT on `phase7-speech-clarity`; do not merge, close, retarget, or mark ready.

## Product boundary

VoiceDrop is a minimal local media selector/player. Audio files play normally. Video files are accepted only as audio sources: the audio track is played, video tracks are disabled, and no video surface, preview, or PiP is allowed.

Core UI is limited to media selection/listing and playback controls (play, pause/resume, stop, progress/seek where supported). No categories, favourites, search, sorting, DSP, audio effects, WhatsApp automation, microphone capture, network services, or other unapproved expansion.

## Current source implementation

- System document picker selects audio/video files.
- Imports are copied to app-private storage; original bytes are preserved.
- Media type detection rejects unsupported selection types; empty imports are rejected.
- Library metadata persists locally, including name, MIME type, media kind, duration when available, file size, and import time.
- Stored filenames are validated; corrupt metadata is preserved and surfaced rather than overwritten.
- Media3 ExoPlayer disables video tracks. No video rendering surface is attached.
- Video-only/no-audio media is rejected during playback; player errors are surfaced.
- Play/pause/resume/stop, seek/progress, selected/current item tracking, and media-session metadata are implemented.
- MediaSessionService owns playback independently of the Activity. Audio focus and noisy-route handling are configured; local wake mode supports screen-off playback while the service is active.
- Activity connects to MediaController while STARTED and releases it at STOP. Task removal clears playback and releases the session/service.
- Compose UI is compact and keeps selection and playback controls reachable.
- Android PiP is declared and implemented with automatic entry on Android 12+, a leave-hint fallback on Android 8–11, compact audio controls, and Play/Pause actions routed to the existing media session. No video surface is used.

These are source-level findings. They do not prove physical-device behaviour or support for every codec/container.

## Phase status

| Phase | Scope | Status |
|---|---|---|
| 0 | Repository, privacy, and $0 cost controls | PARTIAL — public repository and standard-runner policy documented; account billing/storage controls UNKNOWN |
| 1 | Requirements and traceability | COMPLETE — requirements now aligned to the minimal product scope |
| 2 | Android foundation | IMPLEMENTED; latest branch CI passed; physical install pending |
| 3 | CI/APK pipeline | CONFIGURED and VERIFIED by run #300 |
| 4 | Media detection and compatibility | IMPLEMENTED IN SOURCE; target-device format matrix pending |
| 5 | Import and local library | IMPLEMENTED IN SOURCE; device persistence acceptance pending |
| 6 | Audio-only playback and controls | IMPLEMENTED IN SOURCE; device playback acceptance pending |
| 7 | Audio quality processing | CLOSED — no DSP/effects; clean unprocessed playback is the baseline |
| 8 | Background playback lifecycle | IMPLEMENTED IN SOURCE; target-device lifecycle acceptance pending |
| 9 | Split-screen workflow | UI/source implemented; manual app/device acceptance pending |
| 10 | Automated regression | VERIFIED by CI run #305 on commit 75edb33938533877d660b048343e41b26c93fc78 |
| 11 | Android PiP audio mini-player | IMPLEMENTED IN SOURCE; CI #305 passed; physical-device acceptance pending |
| 12 | Packaging and handover | APK artifact built; physical-device acceptance and final handover pending |

## Latest CI evidence

- Workflow: Android CI
- Run: #305, ID `48783370829`
- Commit: `75edb33938533877d660b048343e41b26c93fc78`
- Conclusion: SUCCESS
- Job: Build and test debug APK — SUCCESS
- Successful steps include JVM unit tests, debug APK assembly, API 36 emulator instrumentation tests, merged-manifest collection, permission allowlist enforcement, and artifact uploads.
- Debug APK artifact: ID `16518583723`; expires 2026-12-18.
- Build verification artifact: ID `16518618782`; expires 2026-12-18.
- CI is evidence for this exact commit and workflow only; no physical-device test has been performed.

## Remaining work

1. Retrieve the run #305 APK and verification artifacts; retain the run/commit/artifact evidence.
2. Physical Redmi acceptance: install/launch, select/import audio and video, confirm video plays audio only, verify controls and persistence, and test silent/corrupt/video-only handling.
3. Verify actual supported formats using representative media on the target device; do not infer decoder support from MIME type or extension.
4. Verify minimized/screen-off playback, audio focus interruptions, headset disconnect, notification controls, repeated foreground/background transitions, task removal, reboot, and process recreation.
5. Manually verify split-screen use and audio capture with WhatsApp Messenger and Business separately, using synthetic samples. User manually starts/stops/reviews/sends any test voice notes.
6. Record failures and evidence, fix source issues, and rerun CI on the resulting head.
7. Complete final APK handover after device acceptance.

The user's phone must not be treated as tested unless the user actually performs or provides the physical-device evidence. Emulator CI is not a substitute.

## VERIFIED / UNVERIFIED / UNKNOWN

### VERIFIED
- Branch head and exact commit above.
- Latest Android CI run #305 passed on commit 75edb33938533877d660b048343e41b26c93fc78.
- CI built an installable debug APK and uploaded both APK and verification artifacts.
- Source uses audio-only playback policy for video files; audio PiP controls are implemented without a video surface.
- PR #1 remains OPEN and DRAFT on `phase7-speech-clarity`.

### UNVERIFIED
- Redmi installation, playback, PiP entry/actions, supported codecs, background behaviour, and split-screen.
- WhatsApp Messenger/Business capture and quality.
- Full physical-device regression.

### UNKNOWN
- Account-specific artifact/storage usage and billing controls.
- Exact codec support of the target device's installed decoders.

## Constraints

- $0 budget; standard public-repository GitHub-hosted runners only.
- Offline runtime; no backend, analytics, ads, telemetry, or INTERNET permission.
- No RECORD_AUDIO, WhatsApp API/private storage, virtual microphone, or automated sending.
- No broad storage/media permissions; import uses the system picker.
- Never commit secrets, credentials, signing keys, private/customer audio, or personal data.
- Do not merge PR #1 or `implementation-completion` into `main`; do not rewrite history or delete branches.
