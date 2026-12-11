# VoiceDrop

VoiceDrop is a simple Android media selector and audio player. It plays audio files and can also play the audio track from selected video files. **Video is never displayed.** A video file is treated only as an audio source.

## Product scope

The app has one purpose: let the user choose a local media file and play its sound clearly, with simple playback controls.

### Required behaviour

- Select audio or video files from the device using Android's system file picker.
- Show the selected/imported files in a straightforward media list.
- Play audio from audio files.
- For video files, play only the audio track. Do not show video frames, a video preview, or a video playback surface.
- Provide simple **Play**, **Pause/Resume**, and **Stop** controls, with playback progress/seeking where supported.
- Keep audio playing when the user minimizes VoiceDrop or switches to another app, subject to Android's background-playback rules.
- Keep imported media and its metadata on the device.
- Handle unsupported, corrupt, silent, or video-only files with a clear message rather than crashing.

### Explicitly out of scope

Do not turn VoiceDrop into a media-management application or a video player. Do not add:

- Video display, video previews, or Picture-in-Picture.
- Categories, category creation/management, or category filters.
- Favorites.
- Search or sorting controls.
- Elaborate library-management workflows.
- Unnecessary playback settings or audio-track selection interfaces.
- Audio effects, equalizers, DSP, or automatic sound enhancement without a separately approved requirement and repeatable evidence that they improve sound.
- WhatsApp integration, microphone recording, automated messaging, or automated sending.

Keep the interface minimal and make the core selection and playback actions easy to reach.

## Technical direction

- Native Android application using Kotlin and Jetpack Compose.
- Use Android's Storage Access Framework/system picker for user-selected files; do not request broad storage access solely for importing.
- Use AndroidX Media3/ExoPlayer (or a justified equivalent) to play audio files and audio tracks inside video containers.
- Do not attach a video surface or render video frames. This is a firm product requirement, not a temporary limitation.
- Preserve source files; do not transcode or recompress them merely for playback.
- Use Android-supported decoders and report unsupported media clearly. Codec support is device-dependent.
- Use the appropriate Android media playback service/session so audio can continue when the app is minimized. Handle audio focus, interruptions, and playback lifecycle correctly.
- Do not request microphone permission. VoiceDrop plays selected media; it does not record audio.
- Runtime media selection and playback must work offline. No backend, account, analytics, ads, telemetry, or paid API is required.

## Repository and build constraints

- Repository: https://github.com/jaackdoe35-sudo/VoiceDrop
- Active implementation branch: `implementation-completion`.
- `main` is the preserved baseline branch.
- PR #1 must remain OPEN and DRAFT unless the owner explicitly changes that instruction.
- Use standard GitHub-hosted Ubuntu runners and keep the project within the $0 budget. Do not enable paid builders, APIs, larger runners, paid services, or paid overages.
- The user works from Android; GitHub's website and Actions should remain sufficient for routine source and APK workflows.
- Never commit secrets, private media, or personal/customer data.
- Do not rewrite history, force-push, delete branches, merge into `main`, or change the agreed product scope without explicit approval.
- Inspect the latest branch state and CI evidence before making changes. Keep implementation and verification evidence sequential and distinguish VERIFIED, UNVERIFIED, BLOCKED, and NOT RUN.

## Acceptance criteria

| Area | Required result |
|---|---|
| Selection | User can select local audio and video files through the system picker. |
| Media list | Selected media is shown in a simple, usable list. |
| Audio file playback | Audio plays with working play, pause/resume, and stop controls. |
| Video-file playback | The file's audio track plays; no video image or frame is ever displayed. |
| Playback state | Controls and progress reflect the actual player state. |
| Minimized playback | Audio continues when VoiceDrop is minimized or another app is opened, within Android lifecycle and audio-focus rules. |
| Unsupported media | Silent, corrupt, unsupported, or video-only files produce a clear error and do not crash the app. |
| Local data | Imported media remains local; source bytes are not altered for playback. |
| Permissions | No microphone permission and no unnecessary broad storage permission. |
| Simplicity | No unapproved categories, favorites, search, sorting, video UI, PiP, or advanced audio-processing features. |

## Verification record

### VERIFIED

- The product requirement is audio-only playback for both audio files and video files.
- Video files must not be displayed; their audio track is the only content played.
- The required user controls are simple play/pause/resume and stop, with progress/seeking where supported.
- Run #270 passed on commit `148d80f2382074dc130ca2bf0a46076a0fbe4d0c`: GitHub Actions completed successfully and its 38 Compose instrumentation tests passed.
  - Run: https://github.com/jaackdoe35-sudo/VoiceDrop/actions/runs/48771002273

### UNVERIFIED / PENDING

- The latest source has not yet been confirmed on the physical Redmi Note 14.
- Background playback while minimizing the app still requires physical-device acceptance.
- Audio clarity and supported codecs need testing with representative files on the target device.
- The current implementation must be reviewed against this simplified product scope; documentation does not prove that every listed requirement is implemented or device-tested.
- Workflow #271 was pending at the last recorded check; its final result must be checked before reporting it as passed or failed.

## Working rule

Before adding or retaining a feature, check it against the product scope above. If it does not directly support selecting media, playing its audio, controlling playback, or continuing playback while minimized, do not add it without the owner's explicit approval. Update this README when the agreed scope changes or a verification milestone is completed.
