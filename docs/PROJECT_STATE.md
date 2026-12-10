# VoiceDrop — Project State

**Checkpoint:** 2026-12-10  
**Repository:** https://github.com/jaackdoe35-sudo/VoiceDrop  
**Implementation branch:** `phase7-speech-clarity`  
**Latest verified implementation commit:** `a764cbd756bca4830205fe7e85f489b71a76d0f6`  
**Target:** Redmi Note 14 4G · Android 16 · HyperOS 3  
**Budget:** $0; standard GitHub-hosted runners only.

## Executive status

VoiceDrop remains in implementation. **Do not begin physical-device or WhatsApp acceptance testing yet.** The current branch contains source changes for Phases 4–9 and now includes an optional Phase 7 speech-clarity preset. Automated verification is now available on the current implementation: Run #166 passed on commit `a764cbd756bca4830205fe7e85f489b71a76d0f6`. This is an API 36 emulator/CI result only. Physical-device and WhatsApp acceptance remain deferred until implementation phases are complete.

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
| 2 | Android foundation | Debug APK assembles in Run #166; Redmi install/launch deferred |
| 3 | CI pipeline | PASS in Run #166 on current verified commit `a764cbd` |
| 4 | Media source/type detection | Implemented in source; target decoder matrix remains deferred |
| 5 | Import and local library | Implemented in source, including incremental storage-budget enforcement; automated coverage passes in Run #166; device-specific acceptance deferred |
| 6 | Audio-only playback and controls | Implemented in source; audio decode, malformed media, video-only rejection, multi-track selection and track policy tests pass in Run #166 |
| 7 | Speech clarity | Optional EQ source and unit tests pass in Run #166; OFF by default; no measured A/B result |
| 8 | Background playback lifecycle | Service, focus, noisy-route, wake mode and lifecycle-aware controller source implemented; service connection/reconnection tests pass in Run #166; focus/notification/process lifecycle acceptance remains |
| 9 | Split-screen workflow | Compact/resizable UI and library controls implemented; compact UI and library UI tests pass in Run #166; manual WhatsApp acceptance deferred |
| 10 | Reliability and format regression | 30 API 36 instrumentation tests and JVM tests pass in Run #166; device format/lifecycle/quality regression remains deferred |
| 11 | Optional floating playback control | Not started; optional, not a core dependency |
| 12 | Final packaging and handover | debug APK artifact produced by Run #166; final handover waits for remaining implementation and device acceptance |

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

- Current verified run: [Run #166](https://github.com/jaackdoe35-sudo/VoiceDrop/actions/runs/48532544207).
- Verified commit: `a764cbd756bca4830205fe7e85f489b71a76d0f6` on `phase7-speech-clarity`.
- Result: SUCCESS.
- JVM unit tests: SUCCESS.
- API 36 emulator instrumentation: 30 tests, 0 failures, 0 errors, 0 skipped.
- Debug APK assembly: SUCCESS; artifact `voicedrop-debug-apk`, ID `16399079230`, expires 2026-12-17.
- Merged-manifest permission allowlist: PASS. Allowed set includes foreground media playback, wake lock, and Media3 connectivity-state permission; no INTERNET or RECORD_AUDIO.
- Verification report artifact: ID `16399084397`, expires 2026-12-17.
- No Redmi device or WhatsApp acceptance test has been run.

Automated CI may be used to verify source changes. The user's phone must remain out of the test loop until implementation phases are complete.

## Remaining implementation work

1. Complete source-level lifecycle coverage for audio-focus loss/gain, interruptions, noisy routes, notification actions, task removal, and process recreation where these can be tested deterministically without a physical device.
2. Close remaining compact-layout and library state edge cases; current 360 × 540 dp compact UI and library controls pass emulator coverage.
3. Expand source-level negative media coverage where feasible; corrupt media and valid video-only/no-audio sources are already covered in Run #166.
4. Keep audio-track selection and playback-service ownership regression covered; current selection and service connection/reconnection tests pass.
5. Keep speech EQ OFF by default. Do not claim benefit until controlled A/B recordings can be collected after implementation is complete.
6. Preserve the device-specific format, focus/interruption, split-screen and WhatsApp regression matrix for later acceptance.
7. Phase 11 overlay remains optional and is not a blocker; split-screen is the primary workflow.
8. Final packaging/handover remains pending until source implementation and all automated gates are complete, followed by the user's later device acceptance.

## VERIFIED / UNVERIFIED / UNKNOWN

### VERIFIED from repository source/history
- Repository is public and project branch exists.
- Run #166 passed on `a764cbd`; Run #62 is an older baseline only.
- Current source contains the import/library, playback, service, compact-layout, and optional speech-EQ components listed above.
- Speech clarity defaults OFF in source; imported media is not rewritten by the playback processor.

### UNVERIFIED
- Behavior on the target Redmi device and all physical-device acceptance.
- Actual device decoder/codec compatibility.
- Large-file/provider edge cases beyond the current synthetic unknown/underreported-size coverage.
- Audio focus, noisy-route, notification, screen-off and process-recreation behavior on Android 16/HyperOS.
- Speech EQ's audible effect and WhatsApp capture benefit.
- Full audio-focus interruption, notification action, task-removal, and process-recreation behavior; these remain source-level coverage gaps or later device acceptance.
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

**Current phase:** implementation completion for Phases 4–10; Run #166 verified the current code on API 36 emulator.  
**Current branch:** `phase7-speech-clarity`.  
**Latest verified commit:** `a764cbd756bca4830205fe7e85f489b71a76d0f6`.  
**Next:** close remaining source-level lifecycle gaps and keep device/WhatsApp/A-B acceptance deferred until implementation is complete. The PR must remain OPEN and DRAFT.
