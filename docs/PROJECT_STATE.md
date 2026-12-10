# VoiceDrop — Project State

**Checkpoint:** 2026-12-10  
**Repository:** https://github.com/jaackdoe35-sudo/VoiceDrop  
**Implementation branch:** `phase7-speech-clarity`  
**Latest implementation commit:** `352b3825abca4f3207675ba621de6b1249a31e19`  
**Target:** Redmi Note 14 4G · Android 16 · HyperOS 3  
**Budget:** $0; standard GitHub-hosted runners only.

## Executive status

VoiceDrop remains in implementation. **Do not begin physical-device or WhatsApp acceptance testing yet.** The current branch contains source changes for Phases 4–9 and now includes an optional Phase 7 speech-clarity preset. Test source has been added, but tests are intentionally not being executed until the implementation phases are complete.

Run #62 at commit `d6f738b` is an older successful CI baseline. It does not verify the current implementation.

## Implemented source

### Media import and library
- System document picker for audio/video.
- App-private media copy; IO-thread import; partial-copy cleanup.
- Initial library loading, import refresh, and UI-triggered mutations/refreshes run on IO.
- Delete now removes the index entry first and restores it if private-file deletion fails.
- Stored filenames are constrained to generated UUID-based names; corrupt saved metadata is surfaced and cannot be silently replaced by a later import.
- Known file-size/free-space check with 16 MiB reserve.
- Local metadata: MIME type, media kind, duration, size, import timestamp.
- Search, recent/title/duration sorting, favourites, category filtering, assignment, rename and delete.
- Category deletion reassigns items to Uncategorized; case-insensitive duplicates rejected.
- SHA-256 calculation for stored media.
- Import budget helper has unit-test source for exact-boundary, over-budget, and invalid count cases; instrumentation test source covers unknown and underreported provider sizes and corrupt-index preservation. The repository enforces this budget incrementally, even when providers omit or under-report file size.

### Playback
- Media3 ExoPlayer; video tracks disabled; no video surface.
- Audio-track enumeration and selection UI.
- MediaSessionService + MediaController; greeting ID/title metadata; notification tap opens VoiceDrop; task removal explicitly stops playback.
- Audio focus, noisy-route pause, local wake mode and foreground media playback service.
- Play, pause, resume, stop, seek, volume and progress state.
- Library mutations and refreshes run on IO rather than blocking the Compose main thread.
- Bottom player actions now load the selected greeting rather than accidentally resuming a different active item; deleting the active media item checks the session media ID.
- Unit-test source covers selected-vs-current playback target decisions.
- Controller connection tied to Activity STARTED/STOPPED lifecycle, using the Compose view-tree lifecycle owner; missing lifecycle ownership is surfaced as an error.
- Reconnection restores selected greeting, playback state, position, duration, volume and available audio-track options.
- Stop/delete/no-audio/replay state handling.

### User interface
- Search, sort, favourites/category filters and category management.
- Compact-window spacing and compact category-assignment dialog.
- Activity remains resizable for Android split-screen.
- Experimental speech-clarity toggle in the player UI; off by default and persisted locally.
- Compact UI test source now asserts that play/resume and speech EQ controls remain visible at 360 × 540 dp.

## Phase gates

| Phase | Scope | Current status |
|---|---|---|
| 0 | Repository, documentation, cost controls | Docs established; account billing/quota is owner-side UNKNOWN |
| 1 | Requirements and traceability | COMPLETE |
| 2 | Android foundation | Earlier CI baseline passed; Redmi install/launch not done |
| 3 | CI pipeline | Configured; current implementation branch is not yet verified |
| 4 | Media source/type detection | Implemented in source; target decoder matrix remains deferred |
| 5 | Import and local library | Implemented in source, including incremental storage-budget enforcement; test source added, not run |
| 6 | Audio-only playback and controls | Implemented in source, including multi-track selection and no-audio handling; test source added, not run |
| 7 | Speech clarity | Optional EQ source and unit-test source added; OFF by default; no measured A/B result |
| 8 | Background playback lifecycle | Service, focus, noisy-route, wake mode and lifecycle-aware controller source implemented; test source added, not run |
| 9 | Split-screen workflow | Compact/resizable UI and library controls implemented; UI test source added, not run; manual WhatsApp acceptance deferred |
| 10 | Reliability and format regression | Regression matrix and automated test source prepared; execution deferred until implementation is complete |
| 11 | Optional floating playback control | Not started; optional, not a core dependency |
| 12 | Final packaging and handover | CI artifact path exists; final package deferred until implementation and verification gates are complete |

## Recent Phase 7 additions

- `SpeechClarityAudioProcessor.kt`: PCM16/float high-pass + presence EQ + soft limiter.
- `SpeechClaritySettings.kt`: persisted, default-off toggle state shared with playback service.
- `AudioOnlyPlayer.kt`: custom Media3 audio sink; PCM processor integrated, float output disabled, and no audio-offload preference enabled.
- `MainActivity.kt`: experimental speech-clarity control and user-facing limitation text.
- `SpeechClarityAudioProcessorTest.kt`: test source for exact bypass, low-frequency attenuation, presence-band lift and peak limiting.
- `AudioTrackSelectionPolicyTest.kt`: test source for requested track override, invalid index, and empty track list.
- `SelectedPlaybackTargetTest.kt`: test source for loading a newly selected greeting and restarting idle/ended items.
- `SpeechClaritySettingsTest.kt`: instrumentation-test source for default-off and persisted preset preference.
- Library UI instrumentation source now covers search, sorting, favourites, category rename and category deletion.

The preset is not claimed to improve WhatsApp recordings. It does not denoise, remove room echo, or control microphone capture. It remains optional until later A/B evidence exists.

## CI and test boundary

- Run #62: https://github.com/jaackdoe35-sudo/VoiceDrop/actions/runs/48437991166
- Commit: `d6f738ba1af8558131ed19ec34a8f47db03fd607`
- Result: SUCCESS on that older commit only.
- JVM tests, API 36 emulator instrumentation, WAV decoding, audio-only track policy and merged-manifest permission gate passed at that checkpoint.
- Current implementation and newly added test source are NOT VERIFIED.
- No device or WhatsApp acceptance tests have been run.

The user has directed that implementation phases be completed before testing. Continue code and documentation work without treating the older CI result as current verification. When all implementation phases are ready, execute the planned automated and device acceptance stages in sequence.

## Remaining implementation work

1. Complete Phase 8 verification: focus loss/gain, interruptions, noisy routes, notification controls, task removal and process recreation.
2. Complete Phase 9 responsive split-screen controls and UI state behavior, including compact window variants.
3. Finish Phase 4/5 media error handling and metadata edge cases, including videos with multiple or no usable audio tracks.
4. Finish Phase 6 track-selection state and player/service ownership edge cases.
5. Complete Phase 7 settings UX and DSP test source; do not claim improvement without later A/B evidence.
6. Prepare Phase 10 regression cases for supported formats, file sizes, service lifecycle, and data integrity.
7. Decide whether Phase 11 optional overlay is worth implementing. Split-screen must remain the primary workflow.
8. Complete final packaging and handover only after earlier implementation gates are complete.

## VERIFIED / UNVERIFIED / UNKNOWN

### VERIFIED from repository source/history
- Repository is public and project branch exists.
- Run #62 passed at the older commit `d6f738b`.
- Current source contains the import/library, playback, service, compact-layout, and optional speech-EQ components listed above.
- Speech clarity defaults OFF in source; imported media is not rewritten by the playback processor.

### UNVERIFIED
- Current branch compilation and all tests.
- Actual device decoder/codec compatibility.
- Large-file/provider edge cases and metadata extraction reliability.
- Multi-audio-track selection correctness.
- Audio focus, noisy-route, notification, screen-off and process-recreation behavior on Android 16/HyperOS.
- Speech EQ's audible effect and WhatsApp capture benefit.
- Narrow split-screen behavior on the target device.
- WhatsApp Messenger and WhatsApp Business recording compatibility and audio quality.

### UNKNOWN
- GitHub Actions account-specific billing/quota state.
- Exact codec support across the target phone's installed Android decoders.

## Constraints

- $0 budget; standard GitHub-hosted Ubuntu runners only.
- Offline runtime; no backend, analytics, ads, telemetry, or INTERNET permission.
- No RECORD_AUDIO, WhatsApp API/private storage, virtual microphone, or automated sending.
- FOREGROUND_SERVICE, FOREGROUND_SERVICE_MEDIA_PLAYBACK and WAKE_LOCK are used for media playback.
- Never commit private/customer audio, secrets, credentials, tokens, or signing keys.
- CI artifacts target seven-day retention.

## Resume checkpoint

**Current phase:** source implementation is in place for Phases 4–9; Phase 10 test coverage is being prepared. Device acceptance remains deferred.  
**Current branch:** `phase7-speech-clarity`.  
**Current feature:** optional speech EQ source added, default OFF; test source added but not run.  
**Do not begin device/WhatsApp acceptance until implementation phases are complete.**
