# VoiceDrop

VoiceDrop is a simple Android media selector and audio player. It plays audio files and can also play the audio track from selected video files. **Video is never displayed.** A video file is treated only as an audio source.

## Product scope

The app has one purpose: let the user choose a local media file and play its sound clearly, with simple playback controls.

### Required behaviour

- Select audio or video files from the device using Android's system file picker.
- Show selected/imported files in a straightforward media list.
- Play audio from audio files.
- For video files, play only the audio track. Do not show video frames, a video preview, or a video playback surface.
- Provide Play, Pause/Resume, Stop, and playback progress/seeking where supported.
- Keep audio playing when VoiceDrop is minimized or another app is opened, subject to Android background-playback and audio-focus rules.
- Keep imported media and metadata on the device.
- Handle unsupported, corrupt, silent, or video-only files with a clear message rather than crashing.

### Explicitly out of scope

No video display, previews, or Picture-in-Picture; categories; favourites; search; sorting; elaborate library management; unnecessary playback settings or audio-track selection UI; DSP/equalizers/automatic sound enhancement; WhatsApp integration; microphone recording; automated messaging or sending.

Keep the interface minimal and make media selection and playback actions easy to reach.

## Technical direction

- Kotlin, Jetpack Compose, AndroidX Media3/ExoPlayer.
- Android Storage Access Framework/system picker; no broad storage access solely for importing.
- App-private copies preserve the original source bytes; no transcoding or recompression.
- Video tracks are disabled and no video surface is attached.
- Use Android's media playback service/session for minimized playback; handle focus and lifecycle correctly.
- No microphone permission, backend, account, analytics, ads, telemetry, or network runtime dependency.
- Codec support is device-dependent and must not be claimed until tested on the target device.

## Repository and build constraints

- Repository: https://github.com/jaackdoe35-sudo/VoiceDrop
- Active implementation branch: `implementation-completion`; `main` remains the preserved baseline.
- PR #1 must remain OPEN and DRAFT unless the owner explicitly changes that instruction.
- $0 budget: standard GitHub-hosted Ubuntu runners only. No paid builders, APIs, larger runners, paid services, or paid overages.
- Do not rewrite history, force-push, delete branches, merge into `main`, or change product scope without explicit approval.
- Never commit secrets, private media, or personal/customer data.

## Acceptance criteria

| Area | Required result |
|---|---|
| Selection | Audio and video files can be selected through Android's system picker. |
| Audio playback | Audio files play with working play, pause/resume, stop, and progress controls. |
| Video-file playback | Only the video's audio track plays; no image/frame is rendered. |
| Minimized playback | Playback continues when minimized, subject to Android lifecycle and audio-focus rules. |
| Unsupported media | Silent, corrupt, unsupported, and video-only files fail clearly without a crash. |
| Local data | Imported media and metadata persist locally; source bytes are preserved. |
| Permissions | No microphone permission or unnecessary broad storage permission. |
| Simplicity | No unapproved media-management, video, PiP, or audio-processing features. |

## Verification record

### VERIFIED

- Latest implementation branch head at this checkpoint: `054e4be92e0e0e6c4c1f3f6a891386e1ed8e91bc`.
- Android CI run #300 passed on that exact commit: [run #300](https://github.com/jaackdoe35-sudo/VoiceDrop/actions/runs/48778058525).
- CI completed JVM unit tests, debug APK assembly, API 36 emulator instrumentation tests, merged-manifest collection, and permission allowlist enforcement.
- Installable debug APK artifact `voicedrop-debug-apk` was uploaded; artifact ID `16518583723`, SHA-256 `b055c6b93dcfd3b977d11c7bf7413a403093947f0212a769b9739d2316a78413`, expires 2026-12-18.
- Build-verification artifact ID `16518618782`, expires 2026-12-18.
- PR #1 remains OPEN and DRAFT on the separate `phase7-speech-clarity` branch. It has not been merged or retargeted.

### NOT YET VERIFIED

- Installation and playback on the physical Redmi Note 14 4G.
- Actual codec/container compatibility on that device.
- Screen-off/minimized playback, audio-focus interruptions, headset disconnect, task removal, reboot, and process recreation on HyperOS.
- Manual split-screen and WhatsApp capture/quality behaviour.

CI success verifies the source at the stated commit on the configured build/emulator workflow. It does not replace physical-device acceptance.

## Working rule

Treat video files as audio sources only. Never add video playback or display. Before adding any feature, check it against the minimal scope above. Distinguish source implementation, automated verification, and physical-device acceptance.

Documentation checkpoint: requirements, phase status, and device-test boundaries are maintained in `docs/` and updated with verified evidence.
