# VoiceDrop branch consolidation record

**Date:** 2026-12-11  
**Integration destination:** `implementation-completion`  
**Branches preserved:** `main`, `phase7-speech-clarity`, `implementation-completion`  
**PR #1:** Must remain OPEN and DRAFT.

## Verified branch relationship

At the start of consolidation, GitHub reported:

- `main` at `e1c94638fe41d6d679b4519c730dc233addb1c79`.
- `phase7-speech-clarity` at `43b74a95626b4853601811f0856a9fd6d6418ee9`.
- `implementation-completion` at `7bce6fc8bce15d03e961af9ec47e62b0bf386c8c`.
- `phase7-speech-clarity` was 233 commits ahead of main and had no commits behind it.
- The two development branches had diverged from merge base `9feb50069ded372e1719a5787355c5aa74f9df5a`; the comparison reported 234 commits ahead and 86 behind relative to `implementation-completion`.
- PR #1 targeted `main` from `phase7-speech-clarity`, and was OPEN and DRAFT.

These counts are evidence of divergence, not a recommendation to merge commit histories wholesale.

## Changes selectively recovered into implementation-completion

1. **Stricter media MIME classification.** Explicit non-media MIME types now override media-looking extensions. Extension resolution is permitted for generic MIME types and known container MIME types such as application/ogg, application/mp4, and application/x-matroska. Additional unit tests cover conflicting MIME/extension pairs and container suffixes.
2. **CI manifest permission allowlist.** Added a parsed XML allowlist gate for the merged debug manifest. It requires foreground media playback and wake-lock permissions, allows only explicitly documented support permissions, and rejects unapproved permissions. INTERNET and broad storage/media permissions are not allowed.
3. **Explicit debug APK assembly.** CI now has a distinct assembleDebug step and uploads the installable debug APK only if assembly succeeded.
4. **Bounded instrumentation execution.** The emulator test script now uses a 12-minute timeout, emits a stack trace, and preserves logcat and instrumentation XML on failure.

These changes are committed source/workflow updates. They have NOT been compiled or executed in CI yet.

## Changes deliberately not copied wholesale

- **SpeechClarityAudioProcessor / SpeechClaritySettings:** Not recovered. The branch adds an EQ/limiter processor and a user toggle, but no controlled device A/B evidence has established improved intelligibility without artifacts, clipping, or latency. Phase 7 remains disabled until the documented evidence gate is satisfied.
- **phase7-speech-clarity MainActivity:** Not copied. It is a large divergent UI revision and includes the unvalidated speech-clarity control. The implementation branch contains later selected-versus-current playback, missing-file recovery, and compact-height volume behavior. Replacing it wholesale would risk regressing those fixes.
- **ImportStoragePolicy helper:** Not copied as a duplicate. The implementation branch already has `MediaStoragePolicy.kt` and a reserve-aware streaming-copy helper with zero-length-read handling. The phase-branch helper expresses similar policy but is not needed as a second abstraction.
- **Audio track-selection tests and service tests:** Not copied wholesale because the implementation branch already has overlapping tests for logical audio groups, unsupported tracks, audio overrides, task removal, controller reconnection, and active-session behavior. Keep the implementation-branch variants as the base; reconcile any genuinely uncovered assertions later.
- **Fixture-generation script:** Not copied. The implementation branch already contains committed deterministic synthetic media fixtures; a second generation route would create unnecessary CI complexity.

## Rules for further consolidation

- Do not merge either development branch wholesale.
- Do not merge PR #1, close it, or mark it ready for review.
- Preserve `main` as the baseline until the implementation branch is complete and verified.
- Recover only changes with a clear requirement, no duplicate implementation, and a reviewable test/evidence path.
- Do not claim a branch is tested because another branch's CI passed.
- Do not begin target-device or WhatsApp acceptance until implementation is complete and the current integration branch has a green full CI run.
