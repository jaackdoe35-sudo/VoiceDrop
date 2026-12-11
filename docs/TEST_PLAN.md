# VoiceDrop — Verification and Device Test Plan

**Updated:** 2026-12-11  
**Target:** Redmi Note 14 4G · Android 16 · HyperOS 3  
**Current CI baseline:** Run #305 on `75edb33938533877d660b048343e41b26c93fc78` — SUCCESS

## Test rules

- Mark a test PASS only when it has actually run and evidence is recorded.
- Distinguish CI/emulator results from physical-device and manual acceptance.
- Use synthetic, non-customer media. Never commit private recordings.
- Do not claim codec support based only on filename, extension, or MIME type.
- User manually starts, stops, reviews, and sends any WhatsApp test voice note.
- Video files are audio sources only. No video rendering test or feature is in scope.

## Automated CI coverage

Run #305 completed successfully on the exact current implementation commit:
- JVM unit tests.
- Debug APK assembly.
- Compose instrumentation tests on API 36 emulator.
- Merged debug manifest collection.
- Manifest permission allowlist enforcement.
- Debug APK and build-verification artifact uploads.

Run URL: https://github.com/jaackdoe35-sudo/VoiceDrop/actions/runs/48783370829

This CI result is VERIFIED for the exact commit above. It is not physical-device acceptance.

## Physical-device acceptance matrix

All rows below remain NOT RUN until tested on the Redmi Note 14 4G.

| ID | Procedure | Expected result | Status |
|---|---|---|---|
| D-001 | Install debug APK and launch | App opens without crash | NOT RUN |
| D-002 | Inspect app permissions | No microphone or unnecessary broad storage permission | NOT RUN |
| D-003 | Import representative audio file(s) | Files appear in the local library | NOT RUN |
| D-004 | Import video containing an audio track | Only sound plays; no video frame or preview appears | NOT RUN |
| D-005 | Import video without audio | Clear no-playable-audio message; no crash | NOT RUN |
| D-006 | Import corrupt/unsupported media | Clear error; app remains stable | NOT RUN |
| D-007 | Play, pause, resume, stop, and seek | Controls and progress reflect player state | NOT RUN |
| D-008 | Restart app and inspect library | Imported media and metadata persist | NOT RUN |
| D-009 | Minimize app/switch to another app | Audio continues under Android background-playback rules | NOT RUN |
| D-009a | Start playback and press Home/switch apps | Android PiP mini-player appears automatically | NOT RUN |
| D-009b | Use PiP Play/Pause actions | Same service-owned audio session responds correctly | NOT RUN |
| D-009c | Use PiP Stop and dismiss PiP | Playback stops and service/session cleans up | NOT RUN |
| D-009d | Play a video file's audio and enter PiP | PiP shows audio controls only; no video frames | NOT RUN |
| D-010 | Lock screen and use media notification | Playback and controls remain functional | NOT RUN |
| D-011 | Trigger audio-focus interruption | Playback responds predictably and resumes only as policy allows | NOT RUN |
| D-012 | Disconnect wired/Bluetooth headset | Playback pauses rather than unexpectedly switching to speaker | NOT RUN |
| D-013 | Remove app task | Playback stops and service/session is released | NOT RUN |
| D-014 | Repeat foreground/background and controller reconnect cycles | No duplicate player, stuck playback, or resource leak | NOT RUN |
| D-015 | Reboot device and reopen app | Library persists; no orphaned playback | NOT RUN |
| D-016 | Test representative audio/video containers | Actual decoder compatibility is recorded per file/device | NOT RUN |
| D-017 | Use Android split-screen with WhatsApp Messenger | Both apps remain usable; manually recorded note captures the playing audio | NOT RUN |
| D-018 | Repeat with WhatsApp Business | Same acceptance, recorded separately | NOT RUN |
| D-019 | Review captured sample against source | No unacceptable clipping, distortion, dropout, truncation, or timing issue | NOT RUN |
| D-020 | Disable network and repeat import/library/playback | Core app functions remain available offline | NOT RUN |

## Evidence record

For each device test, record:
- Test ID and date/time.
- VoiceDrop version and commit SHA.
- Android/HyperOS version.
- Source media identifier, container/codec if known, duration, and SHA-256.
- Exact steps, expected result, actual result, and PASS/FAIL/BLOCKED.
- Screenshot/logcat/screen recording reference where applicable.
- Defect and follow-up commit, if any.

Keep private recordings and personal data out of GitHub.

## Current status

- CI run #305: VERIFIED PASS on commit `75edb33938533877d660b048343e41b26c93fc78`.
- Debug APK artifact: uploaded as `voicedrop-debug-apk`, artifact ID `16518583723`, expires 2026-12-18.
- Physical-device tests D-001 through D-020 and PiP checks D-009a through D-009d: NOT RUN.
- Codec/container support on the target device: UNKNOWN.
- WhatsApp Messenger/Business capture quality: UNKNOWN.

Do not mark device tests PASS from emulator results or source inspection.
