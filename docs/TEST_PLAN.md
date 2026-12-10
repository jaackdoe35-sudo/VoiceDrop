# VoiceDrop — Implementation and Acceptance Test Plan

**Status:** Test cases are being prepared as implementation work; execution is deferred until implementation phases are complete.  
**Target:** Redmi Note 14 4G · Android 16 · HyperOS 3  
**Date:** 2026-12-10

## Rules

- Do not mark tests PASS until executed with evidence.
- The user has directed that implementation phases be completed before testing. Do not start physical-device or WhatsApp acceptance early.
- Use synthetic, non-customer media. Never commit private recordings.
- Test WhatsApp Messenger and WhatsApp Business separately at the later acceptance stage.
- The user manually starts, stops, reviews and sends voice notes.
- Separate source-level implementation, automated verification, and device acceptance evidence.

## Test assets to prepare

| ID | Purpose | Characteristics | Status |
|---|---|---|---|
| AUD-01 | Basic speech | Clear synthetic greeting, ~10 seconds | NOT CREATED |
| AUD-02 | Long speech | Greeting, ~60 seconds | NOT CREATED |
| AUD-03 | Quiet speech | Lower-amplitude speech | NOT CREATED |
| AUD-04 | Pauses | Speech with deliberate pauses | NOT CREATED |
| AUD-05 | Negative case | Corrupt/unsupported media | NOT CREATED |
| AUD-06 | Format matrix | Common audio/video formats selected after decoder review | NOT CREATED |

Record duration, sample rate, channels, encoding/container and SHA-256 for each sample. Do not claim codec support until verified on the target device.

## Test cases

| ID | Phase | Coverage | Expected result | Status |
|---|---|---|---|---|
| T-001 | 2 | Install and launch on Redmi | App opens without crash | DEFERRED |
| T-002 | 2 | Merged manifest review | No microphone, internet or unrelated sensitive permissions | DEFERRED |
| T-003 | 3 | Standard Ubuntu CI pipeline | Build, unit/instrumentation checks and APK artifact succeed | DEFERRED |
| T-004 | 4/5 | Import audio through system picker | Private copy and library entry created | DEFERRED |
| T-005 | 4/5 | Import corrupt/unsupported media | Clear error; no crash or partial file | DEFERRED |
| T-006 | 5 | Category create/assign/rename/delete | Names and item assignments persist correctly | DEFERRED |
| T-007 | 5 | Favourite/unfavourite | State persists | DEFERRED |
| T-008 | 5 | Delete item | Metadata and private copy removed | DEFERRED |
| T-009 | 6 | Play/pause/resume/stop | Controls reflect player state | DEFERRED |
| T-010 | 6 | Seek | Position updates accurately where supported | DEFERRED |
| T-011 | 6 | Volume | Output volume changes predictably | DEFERRED |
| T-012 | 6/8 | Multiple audio tracks | User selection switches to the chosen supported track | DEFERRED |
| T-013 | 4/6 | Video with no audio track | Clear message; no silent/blank playback | DEFERRED |
| T-014 | 8 | Audio focus interruption | Playback pauses/resumes according to documented policy | DEFERRED |
| T-015 | 8 | Headset disconnect/noisy route | Playback pauses rather than unexpectedly switching to speaker | DEFERRED |
| T-016 | 8 | Screen lock and media notification | Foreground service and controls behave correctly | DEFERRED |
| T-017 | 8 | Activity stop/start and controller reconnect | No duplicate player/session; state restored | DEFERRED |
| T-018 | 8 | Task removal/process recreation | Defined recovery; no orphaned playback | DEFERRED |
| T-019 | 9 | Compact split-screen dimensions | Essential controls remain visible and reachable | DEFERRED |
| T-020 | 9 | WhatsApp Messenger manual recording | VoiceDrop audio is captured in a new voice note | DEFERRED |
| T-021 | 9 | WhatsApp Business manual recording | Same acceptance as Messenger | DEFERRED |
| T-022 | 9 | Captured-output quality | Intelligible; no unacceptable clipping, echo, whoosh, dropout or truncation | DEFERRED |
| T-023 | 9 | Airplane-mode operation | Import/library/playback work offline | DEFERRED |
| T-024 | 5 | Reboot/reopen | Library metadata and media persist | DEFERRED |
| T-025 | 10 | Full regression matrix | No crash, data loss, stuck playback or service leak | DEFERRED |
| T-026 | 7 | Speech-clarity DSP unit tests | PCM16/float bypass bit-exact; low band attenuated; presence band lifted; stereo channels isolated; limiter bounds peaks | SOURCE ADDED; NOT RUN |
| T-027 | 7/9 | Speech EQ A/B comparison | Compare preset OFF/ON under same device, speaker level, room and mic position | DEFERRED |
| T-028 | 10 | File integrity | Imported bytes match source; SHA-256 stable across reload | DEFERRED |
| T-029 | 4/10 | Supported-format matrix | Claims match actual target-device decoder results | DEFERRED |
| T-030 | 11 | Optional overlay feasibility | If implemented, works with explicit permission; otherwise documented as deferred | NOT STARTED |
| T-031 | 5/10 | Incremental import budget boundary helper | Exact budget accepted; over-budget and invalid counts rejected | SOURCE ADDED; NOT RUN |
| T-032 | 4/6 | Track selection and empty-track policy | Requested audio track override is applied; empty track list is not playable | SOURCE ADDED; NOT RUN |
| T-033 | 8 | MediaSession metadata publication | Current greeting ID/title is exposed to connected media controllers | SOURCE ADDED; NOT RUN |
| T-034 | 9 | Compact layout and library UI | Import, playback controls, search, sort, favourites, and category lifecycle remain reachable | SOURCE ADDED; NOT RUN |
| T-035 | 7 | Speech clarity setting | Preset defaults OFF and user choice persists across reload | SOURCE ADDED; NOT RUN |
| T-036 | 8 | Task removal policy | Removing the app task stops playback; moving VoiceDrop to background/split-screen does not | SOURCE IMPLEMENTED; DEVICE TEST DEFERRED |
| T-037 | 5 | Provider size metadata | Unknown and underreported source sizes still import exact bytes within the incremental storage budget | SOURCE ADDED; NOT RUN |
| T-038 | 4/5 | MIME/extension conflict | Explicit text/image/PDF MIME types are rejected even when the filename looks like audio/video | SOURCE ADDED; NOT RUN |
| T-039 | 6 | Selected playback target | Selecting a different greeting loads it instead of resuming the previously active item | SOURCE ADDED; NOT RUN |
| T-040 | 6 | Delete active playback item | Deleting the item identified by the media session stops playback even if another library card is selected | SOURCE IMPLEMENTED; UI/DEVICE TEST DEFERRED |
| T-041 | 5 | Corrupt library metadata | Malformed saved index is surfaced and preserved; new import must not overwrite it | SOURCE ADDED; NOT RUN |
| T-042 | 5 | Private filename validation | Saved media paths reject traversal and non-generated filenames | SOURCE ADDED; NOT RUN |

## Speech-clarity evaluation

The optional preset currently uses a 90 Hz high-pass, +1.5 dB presence peak near 2.6 kHz, and a soft limiter. It is OFF by default. It is not denoising and cannot remove acoustic echo or WhatsApp microphone processing.

At the later A/B stage:
1. Use the same source speech sample and phone.
2. Keep speaker volume, room, microphone position and WhatsApp variant fixed.
3. Record one sample with preset OFF and one with preset ON.
4. Compare intelligibility, loudness, clipping, distortion, hiss/whoosh, echo, truncation and latency.
5. Repeat for both WhatsApp Messenger and Business.
6. Keep the preset optional or remove it if it does not provide a repeatable benefit.

## Manual WhatsApp procedure

For each WhatsApp variant separately:
1. Confirm app version and use a controlled test recipient.
2. Open VoiceDrop and select a synthetic greeting.
3. Enter Android split-screen with WhatsApp.
4. Manually start and lock WhatsApp's voice-note recording.
5. Start playback in VoiceDrop.
6. Manually stop the recording, review it, and send only if acceptable.
7. Confirm it arrived as a newly recorded voice note, not forwarded media.
8. Repeat at least three times and record each attempt.

Do not automate WhatsApp actions.

## Evidence record

| Field | Value |
|---|---|
| Test ID | |
| Date/time | |
| App version / commit | |
| Android / HyperOS | |
| WhatsApp variant/version | |
| Source sample + SHA-256 | |
| Steps executed | |
| Expected result | |
| Actual result | |
| Result (PASS/FAIL/BLOCKED/NOT RUN) | |
| Evidence location | |
| Defect / notes | |

## Current boundary

The current source has not been tested after the latest implementation batch. Run #62 is an older CI result and is not evidence for current source. All device, codec, split-screen, WhatsApp and A/B acceptance cases remain deferred until implementation is complete.
