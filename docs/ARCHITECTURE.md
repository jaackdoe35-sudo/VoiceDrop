# VoiceDrop — Current Architecture

**Checkpoint:** 2026-12-10  
**Implementation branch:** `phase7-speech-clarity`  
**Status:** Implementation in progress; no target-device acceptance claimed.

## Product boundaries

VoiceDrop is an offline Android audio player for prerecorded greetings. It imports audio and video files but only outputs audio. WhatsApp independently captures sound through its own microphone and UI. The user manually starts/stops, reviews, and sends the voice note. No WhatsApp API, private-storage access, UI automation, virtual microphone, or automatic transmission is in scope.

## Foundation

| Area | Implementation |
|---|---|
| Language/UI | Kotlin, Jetpack Compose, Material 3 |
| Build | Android Gradle Plugin 9.4.1; Gradle 9.8.1; JDK 17 |
| SDK | compileSdk 37.1; targetSdk 36; minSdk 26 |
| Application ID | com.jaackdoe.voicedrop |
| Playback | AndroidX Media3 ExoPlayer + MediaSessionService |
| Local data | App-private media files + SharedPreferences JSON metadata |
| Network | No INTERNET permission; runtime is designed to be offline |

## Import and library

- Android Storage Access Framework picker accepts audio and video sources.
- Imported bytes are copied to app-private `filesDir/library`; file and metadata work runs on IO. Initial library loading and UI-triggered mutations/refreshes also run off the Compose main thread.
- Known provider-reported size is checked against usable storage with a 16 MiB reserve. Copying is bounded incrementally against the same budget, including providers that under-report or omit size; partial imports are deleted on failure.
- Metadata includes MIME type, media kind, duration when readable, file size, and import timestamp.
- Repository supports list/import/update/delete, SHA-256, category list/rename/delete, favourites, and category assignment. Private stored filenames are constrained to generated UUID-based names; malformed saved index data is surfaced and never silently treated as an empty library before writes.
- Category deletion moves affected items to Uncategorized; case-insensitive duplicates are rejected.
- UI includes search, recent/title/duration sorting, favourite/category filters, category assignment and management.

## Audio-only playback

- Media3 ExoPlayer is configured with video tracks disabled. No video surface is attached.
- Supported audio tracks are enumerated; UI exposes selection when multiple tracks are available.
- MediaSessionService owns the player; Compose uses MediaController.
- Session metadata includes the greeting ID/title; notification tap opens VoiceDrop. Removing the app task stops playback, while backgrounding VoiceDrop for split-screen does not.
- Controller binds while the Activity is STARTED and releases at STOP; a later START reconnects and restores session state.
- Stop, delete, no-audio errors, and replay after completion have explicit state handling.
- Audio focus is managed by ExoPlayer; playback pauses on a noisy-route transition such as headset removal.
- Local wake mode and the media playback foreground service support screen-off playback.
- Controls include play, pause, resume, stop, seek and volume. The bottom action loads the selected greeting when it differs from the current session item; deleting the actual playing item stops that item first.

## Phase 7 — Experimental speech clarity processing

The optional preset is implemented in the PCM playback pipeline using a Media3 `BaseAudioProcessor` attached to a custom `DefaultAudioSink`.

- 90 Hz high-pass filter to attenuate low-frequency rumble.
- +1.5 dB peaking EQ around 2.6 kHz to lift speech presence.
- Soft peak limiter above approximately -0.72 dBFS to reduce hard clipping.
- PCM16 and PCM float input are supported.
- The preset is OFF by default and can be toggled in the player UI; the preference is persisted locally.
- Imported files are not modified or transcoded.
- Float output is disabled and no audio-offload preference is enabled; the custom PCM processor is installed in the audio sink.

This is a cautious, experimental EQ profile, not a verified improvement. It does not remove room noise, echo, or hiss and cannot alter WhatsApp's microphone processing. Keep it optional until controlled A/B recordings show a consistent benefit. Unit-test source covers bit-exact bypass, low-frequency attenuation, presence lift, and peak limiting; those tests have not been run.

## Lifecycle and split-screen

- MediaSessionService, foreground media-playback permissions, WAKE_LOCK, audio focus and noisy-route handling are implemented in source.
- MediaController connection follows Activity STARTED/STOPPED lifecycle.
- The Activity is resizable; compact-window UI changes and a compact category-assignment dialog are implemented.
- Remaining Phase 8 verification: focus loss/gain, interruption handling, notification controls, task-removal policy, process death/recreation, and service/player ownership on device.
- Remaining Phase 9 work: finish responsive control reachability and state behavior for real narrow windows; manual WhatsApp Messenger and Business workflows remain acceptance activities, not yet performed.

## Permission policy

Manifest declares foreground media playback permissions and WAKE_LOCK only. It must not request:
- RECORD_AUDIO;
- INTERNET;
- broad storage/media permissions;
- contacts, SMS, phone, accessibility, notification-listener, or WhatsApp-private-storage access.

No overlay permission is requested. Floating controls remain optional and must not become a dependency of the split-screen workflow.

## Build, privacy and cost policy

- Standard GitHub-hosted Ubuntu runners only; $0 budget.
- Workflow artifacts target seven-day retention.
- Never commit private/customer audio, secrets, credentials, or signing keys.
- Debug APK only until release-signing design is separately approved.

## Verification boundary

Run #62 passed at the older commit `d6f738ba1af8558131ed19ec34a8f47db03fd607`. It predates the later import/library, service, responsive UI, and speech-clarity changes.

The current implementation branch has not been built or tested. No Redmi installation, device codec matrix, split-screen acceptance, or WhatsApp Messenger/Business recording has been performed.
