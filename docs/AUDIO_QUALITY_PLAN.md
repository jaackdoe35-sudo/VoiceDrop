# VoiceDrop — Speech Playback Quality Plan

**Status:** Planning only; no speech processing is enabled.  
**Purpose:** Determine whether any optional playback processing improves the sound captured by WhatsApp's own microphone recording without creating distortion or artifacts.

## Boundary

VoiceDrop controls only the audio it plays. It does not control WhatsApp's microphone gain, noise suppression, echo cancellation, encoding, or voice-note processing. A playback-side EQ or level change must not be described as cleaning the microphone recording.

## Required synthetic corpus

Create non-customer speech fixtures before implementing processing. Do not commit private recordings.

| Fixture | Content | Purpose | Status |
|---|---|---|---|
| Q-01 | Clear 10–15 second spoken greeting | Baseline intelligibility | NOT CREATED |
| Q-02 | Quiet speech with varied consonants | Test low-level speech | NOT CREATED |
| Q-03 | Speech with pauses and plosives | Check transient handling and pauses | NOT CREATED |
| Q-04 | Speech with low-frequency room-like rumble | Evaluate whether low-frequency reduction helps | NOT CREATED |
| Q-05 | Speech with moderate background noise | Check whether processing worsens intelligibility | NOT CREATED |

For each fixture record sample rate, channels, codec/container, duration, and SHA-256. Use the same source file and device volume for all comparisons.

## Comparison protocol

For each fixture, compare:
1. Unprocessed VoiceDrop playback.
2. Candidate processing at conservative settings.
3. Candidate processing disabled again to confirm the baseline is reproducible.

For each condition:
- Use the same device, speaker route, WhatsApp variant/version, recording procedure, and volume.
- Record a new voice note manually through WhatsApp's own microphone control.
- Make at least three captures per condition.
- Export/retain captures only as local test evidence; never commit private chats or recordings.
- Compare source and capture duration, clipping/peak level, RMS level, and audible artifacts.
- Perform a blinded listening comparison where practical.

## Acceptance criteria

A processing mode may be enabled only if:
- intelligibility is consistently no worse than the unprocessed baseline;
- no new clipping, harshness, pumping, metallic artifacts, or dropouts are introduced;
- pauses and speech timing remain natural;
- improvement is repeatable across multiple captures and both WhatsApp variants;
- the user can disable processing immediately.

A small increase in loudness alone is not proof of improved clarity. Do not add aggressive compression, denoising, or a fixed EQ curve without evidence.

## Candidate implementation order

1. Keep the current user volume slider as the baseline control.
2. Evaluate a conservative speech EQ only if the fixtures demonstrate a specific frequency problem.
3. Evaluate level normalization only if measured capture levels vary materially and clipping headroom is preserved.
4. Do not attempt microphone noise cancellation or echo cancellation; those are outside VoiceDrop's playback path.

## Exit gate

Phase 7 remains **NOT IMPLEMENTED** until the corpus exists, the comparison protocol has been executed, and results justify a specific processing option. Until then, no DSP is preferable to an unverified enhancement.
