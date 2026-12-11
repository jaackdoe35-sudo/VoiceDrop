# VoiceDrop — Device and Quality Test Plan

**Status:** Earlier CI baseline passed on an older commit; current implementation changes and new test cases are NOT RUN  
**Target:** Redmi Note 14 4G, Android 16, HyperOS 3  
**Date:** 2026-12-11

## 1. Test rules

- Do not mark a test PASS until it has actually been run and evidence recorded.
- Record app version, Android/HyperOS version, WhatsApp variant/version, source audio ID, and test date.
- Keep customer/private recordings out of GitHub. Use synthetic test greetings.
- Compare the captured voice note against the source audio; do not rely only on subjective playback.
- Test WhatsApp Messenger and WhatsApp Business independently.
- The user manually starts, stops, reviews, and sends all voice notes.
- Distinguish device/manual baseline results from VoiceDrop app results.

## 2. Synthetic audio corpus

Create or obtain synthetic, non-customer test samples before Phase 4/5 testing. Record duration, sample rate, channels, encoding/container, and SHA-256 hash.

| Sample ID | Purpose | Required characteristics | Status |
|---|---|---|---|
| AUD-01 | Basic playback | Clear spoken greeting, ~10 seconds | NOT CREATED |
| AUD-02 | Longer playback | Spoken greeting, ~60 seconds | NOT CREATED |
| AUD-03 | Quiet speech | Lower-amplitude speech | NOT CREATED |
| AUD-04 | Pauses/silence | Speech with deliberate pauses | NOT CREATED |
| AUD-05 | Unsupported/corrupt negative case | Invalid or unsupported media file | NOT CREATED |
| AUD-06 | Format compatibility | A small set of commonly used formats, selected after implementation decoder review | NOT CREATED |

Do not claim a codec is supported until verified on the target device.

## 3. Test cases

| Test ID | Phase | Procedure | Expected result | Evidence to retain | Status |
|---|---|---|---|---|---|
| T-001 | 2 | Install debug APK and launch | App opens without crash | APK SHA, install/launch recording | NOT RUN |
| T-002 | 2 | Inspect merged manifest | No microphone or unrelated sensitive permissions | Manifest report | NOT RUN |
| T-003 | 3 | Run standard Ubuntu GitHub Actions build | Build and tests complete; APK artifact retained 7 days or less | Run URL, commit SHA, logs, artifact metadata | NOT RUN |
| T-004 | 4 | Import AUD-01 through system picker | File appears in library | Screen recording | NOT RUN |
| T-005 | 4 | Import unsupported/corrupt sample | Clear error; app remains stable | Screenshot/logcat | NOT RUN |
| T-006 | 4 | Create category and assign greeting | Assignment persists after restart | Screen recording | NOT RUN |
| T-007 | 4 | Favourite/unfavourite greeting | State persists after restart | Screen recording | NOT RUN |
| T-008 | 4 | Delete imported greeting | Entry and app-private copy are removed | UI evidence and storage check | NOT RUN |
| T-009 | 5 | Play, pause, resume, stop AUD-01 | Controls match actual player state | Screen recording/logcat | NOT RUN |
| T-010 | 5 | Seek through supported sample | Position updates accurately | Screen recording | NOT RUN |
| T-011 | 5 | Adjust playback volume | Playback level changes predictably; no claim about WhatsApp mic gain | Screen recording and captured sample | NOT RUN |
| T-012 | 5 | Play while WhatsApp recording is active | No unexpected interruption; recording captures audible greeting | Captured voice note | NOT RUN |
| T-013 | 6 | Switch app focus during playback | Playback follows defined lifecycle policy | Screen recording/logcat | NOT RUN |
| T-014 | 6 | Repeat play/stop and background/foreground cycles | No stuck playback/service/resource leak | Logs and test record | NOT RUN |
| T-015 | 7 | Run split-screen workflow with Messenger | User can operate both apps; new voice note captures greeting | Screen recording and resulting voice note | NOT RUN |
| T-016 | 7 | Run split-screen workflow with Business | Same acceptance as Messenger | Screen recording and resulting voice note | NOT RUN |
| T-017 | 7 | Compare captured output with source | Speech intelligible; no unacceptable clipping, distortion, dropouts, or timing change | Source/capture comparison and user assessment | NOT RUN |
| T-018 | 7 | Send test voice note manually to controlled test recipient | It arrives as a newly recorded voice note, not a forwarded audio attachment | Recipient-side screenshot | NOT RUN |
| T-019 | 8 | Enable optional overlay and operate above WhatsApp | Overlay controls work without blocking essential workflow | Screen recording and permission state | NOT RUN / OPTIONAL |
| T-020 | 8 | Deny overlay permission | App remains fully usable through split-screen | Screen recording | NOT RUN / OPTIONAL |
| T-021 | 9 | Disable network and repeat import/library/playback | Core local features remain usable; no network dependency | Screen recording/network observation | NOT RUN |
| T-022 | 9 | Reboot device and reopen app | Library and metadata persist; no orphaned playback | Screen recording/logs | NOT RUN |
| T-023 | 9 | Repeat Messenger/Business tests after updates | No regression against recorded baseline | Versioned test report | NOT RUN |
| T-024 | 2/9 | Verify selected greeting name and playback state in idle, playing, paused, and stopped states | Selected greeting and state are visible and correct | UI test/screen recording | NOT RUN | 
| T-025 | 5/6 | Import media and verify duration, file size, and import timestamp persist | Metadata survives repository reload | Instrumentation assertions | ADDED; NOT RUN | 
| T-026 | 4 | Rename and delete categories | All linked items update; deleted category items become Uncategorized; duplicate names rejected | Repository instrumentation test | ADDED; NOT RUN | 
| T-027 | 6/8 | Connect MediaController to MediaSessionService | Controller connects and releases cleanly | Service instrumentation test | ADDED; NOT RUN | 
| T-028 | 6 | Pause, resume, and stop player | playWhenReady and player state reflect each command | Playback instrumentation test | ADDED; NOT RUN | 
| T-029 | 8 | Verify audio focus loss/gain, headset disconnect, screen-off playback, and media notification | Playback follows defined policy and service remains correctly foregrounded | Audio-focus integration test + device logs | AUDIO-FOCUS TEST SOURCE ADDED; HEADSET/SCREEN-OFF DEVICE CHECKS REMAIN; NOT RUN |
| T-030 | 9 | Check compact split-screen window dimensions and player-control reachability | Import, selected-item playback, stop state, and volume remain accessible at 360x540 dp | Compose UI test + screen recording | COMPACT VOLUME-DIALOG TEST SOURCE ADDED; NOT RUN |
| T-031 | 4/5 | Classify additional common audio/video extensions | Detector returns the intended media kind without asserting decoder support | JVM unit test | ADDED; NOT RUN | 
| T-032 | 8 | Stop/restart Activity while media session is active | Controller unbinds on STOP, reconnects on START, and reflects current session state | Lifecycle instrumentation test | SOURCE CHANGE ADDED; NOT RUN | 
| T-033 | 6/8 | Release and reconnect MediaController to service | A fresh controller reconnects after prior controller release | Service instrumentation test | ADDED; NOT RUN | 
| T-034 | 5/9 | Search the library and assign a category in the UI | Search filters entries and category assignment updates the visible library | Compose UI test | ADDED; NOT RUN | 
| T-035 | 5 | Import a valid PCM WAV fixture | Duration and file-size metadata are extracted and persist after repository reload | Repository instrumentation test | ADDED; NOT RUN | 
| T-036 | 5 | Create a category without an existing greeting | Category persists and can be renamed/deleted independently | Repository + Compose UI tests | ADDED; NOT RUN | 
| T-037 | 6 | Select among multiple logical audio track groups | One option appears per logical audio group; selection changes the active audio track without exposing video | Multi-track media fixture + instrumentation test | SOURCE FIXTURE/TEST ADDED; NOT RUN | 
| T-038 | 4/6 | Play video with no supported audio track | VoiceDrop shows a clear no-audio error and clears the player without crashing | Silent/unsupported video fixture + instrumentation test | SOURCE FIXTURE/TEST ADDED; NOT RUN |
| T-039 | 8 | Remove the app task while playback is active | Playback is stopped and the media timeline is cleared | Playback-service policy instrumentation test | SOURCE TEST ADDED; NOT RUN |
| T-040 | 5 | Load malformed library metadata and unsafe stored filenames | App reports unreadable metadata and preserves the original preference data | Repository instrumentation tests | SOURCE TEST ADDED; NOT RUN |
| T-041 | 5 | Simulate a stored-file deletion failure | Library index is restored and existing media remains available | Repository instrumentation test with injected delete failure | SOURCE TEST ADDED; NOT RUN |
| T-042 | 2/8 | Recreate the app composition after selecting a greeting | Selected item is restored locally, but playback does not auto-start | Compose UI test | SOURCE TEST ADDED; NOT RUN |

| T-043 | 4/5 | Import from a provider stream that returns a zero-length bulk read once | Copy progresses and the 16 MiB storage reserve is still enforced | JVM stream-copy tests | ADDED; NOT RUN |
| T-044 | 5/9 | Remove an imported file outside the app and reload the library | Metadata remains visible, playback is disabled, and the orphaned item can be removed | Repository + Compose instrumentation tests | ADDED; NOT RUN |
| T-045 | 5/6 | Select a different greeting while another is playing | Progress/track/stop controls remain tied to the active item; Play selected switches items | Selected/current target unit test + UI behavior | ADDED; NOT RUN |
| T-046 | 8 | Connect a MediaController and inspect system playback commands and session activity | Standard playback commands are exposed and notification opens VoiceDrop | MediaSession instrumentation test | ADDED; NOT RUN |
| T-047 | 8 | Release the Activity controller during active playback and reconnect | Existing service item/title and playback state survive controller reconnection | MediaController instrumentation test | ADDED; NOT RUN |
| T-048 | 8 | Request transient audio focus while VoiceDrop plays, then abandon it | Playback is suppressed during focus loss and resumes after focus gain | Audio-focus instrumentation test | ADDED; NOT RUN |
| T-049 | 4/6 | Play malformed audio bytes with a supported-looking extension | ExoPlayer reports a controlled error and the failed timeline can be cleared | Audio player instrumentation test | ADDED; NOT RUN |
| T-050 | 2/8 | Recreate MainActivity after selecting an imported greeting | Selected item is restored, but playback is not auto-started | Activity recreation instrumentation test | ADDED; NOT RUN |
| T-051 | 9 | Render the library/player at 360x540 dp and open compact volume control | Play selected and Volume actions remain reachable; volume slider is accessible in a dialog | Compose compact-layout test | ADDED; NOT RUN |

| T-052 | 4 | Import a media-looking filename with an explicit non-media MIME type | Import is rejected; explicit text/image/PDF/JSON/archive MIME values cannot be overridden by .mp3/.mp4/.wav suffixes | JVM MediaTypeDetector tests | ADDED; NOT RUN |
| T-053 | 3 | Inspect the merged debug manifest after dependency/SDK merge | Only documented permissions are present; INTERNET and broad storage/media permissions fail CI | Python XML allowlist gate in Android CI | IMPLEMENTED; NOT RUN |

| T-054 | 8 | Stop the playback service after releasing its last controller, then reconnect | Service stops cleanly and a fresh MediaSession starts without stale timeline state | MediaController/service instrumentation test | ADDED; NOT RUN |
| T-055 | 8 | Disconnect a wired/Bluetooth headset while playback is active | Media3 pauses playback before audio reroutes to the speaker | Physical-device test on Redmi; ACTION_AUDIO_BECOMING_NOISY is a protected system broadcast and must not be forged by the app | DEVICE ACCEPTANCE REQUIRED; NOT RUN |

## 4. WhatsApp recording procedure

For each WhatsApp variant separately:
1. Confirm the installed app/version and record it.
2. Use a controlled test chat/recipient; do not use customer data.
3. Open VoiceDrop and select a known synthetic greeting.
4. Enter split-screen with WhatsApp and VoiceDrop.
5. Manually start and lock WhatsApp voice-note recording using the WhatsApp UI.
6. Start VoiceDrop playback manually.
7. Wait for the full greeting to play.
8. Manually stop the WhatsApp recording.
9. Review the recording; do not send if quality is unacceptable.
10. If approved, send manually to the controlled test recipient.
11. Record whether it is a normal newly recorded voice note, not forwarded media.
12. Repeat at least three times per app variant and record each attempt separately.

Do not automate these UI actions.

## 5. Audio quality observations

For each captured sample, record:
- audible beginning/end truncation;
- intelligibility;
- clipping/distortion;
- whoosh, hiss, or other background noise;
- pauses/silence behavior;
- volume consistency;
- timing drift or playback speed change;
- interruption/dropout;
- whether the captured voice note differs between Messenger and Business.

Where practical, compare source and captured waveform/duration and listen to both. A successful single trial is not sufficient to establish reliability.

## 6. Evidence record template

| Field | Value |
|---|---|
| Test ID | |
| Date/time | |
| App version / commit | |
| Android / HyperOS version | |
| WhatsApp variant/version | |
| Audio sample ID + SHA-256 | |
| Steps executed | |
| Expected result | |
| Actual result | |
| Result (PASS/FAIL/BLOCKED/NOT RUN) | |
| Evidence link (private evidence must not be committed) | |
| Notes / defect ID | |

## 8. Current status

Run #62 passed JVM and API 36 emulator checks at the older commit `d6f738b`; it does not verify the current branch. The `implementation-completion` branch has no CI run recorded for its current commits. The active branch contains 36 Android instrumentation test methods and 15 JVM unit test methods (51 total); all are source coverage only until CI executes. Coverage includes import/storage edge cases, missing-file recovery, category lifecycle, selected/current playback targeting, notification app intent/commands, active-playback controller reconnection, transient audio-focus loss/gain, headset-disconnect pause policy configuration, malformed media, Activity recreation, multi-audio/video-only fixtures, and compact-height controls. Screen-off, actual notification shade interaction, full OS process death, target-device codec compatibility, and WhatsApp capture remain physical-device acceptance items. T-042 covers same-process composition recreation; T-050 covers Activity recreation; neither proves full process-death restoration. PR #1's runs are on the separate `phase7-speech-clarity` branch and are not results for this branch. All physical-device and WhatsApp tests remain **NOT RUN** by instruction. The earlier same-phone playback observation is baseline context only and is not a passing VoiceDrop app test.
