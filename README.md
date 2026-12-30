# VoiceDrop

VoiceDrop is a completed native Android audio playback application developed for a record label. Its central use case is playing different sounds simultaneously, allowing multiple audio elements to run at the same time rather than limiting playback to a single track.

## Real-world purpose

- Developed for a record label to support its audio playback workflow.
- Supports simultaneous playback of different sounds.
- The application was delivered as a completed project for the client's intended use.

## Application capabilities

VoiceDrop is an offline Android media player. It imports local audio and video files, but treats video files as audio sources: it plays their audio tracks without displaying video.

The application includes a local media library, media categories and favourites, playback controls, and support for background playback. Multiple audio elements can be played simultaneously for the record label's sound-use workflow.

## Privacy and operation

- Imported media remains on the device; there is no server upload.
- No account or backend is required for local playback.
- The application does not record microphone audio.
- It does not use WhatsApp APIs or automate sending messages.

## Technical direction

- Native Android application using Kotlin and Jetpack Compose.
- Android Storage Access Framework for user-selected media.
- Local media storage and metadata.
- AndroidX Media3 for media playback.
- Audio-only playback for video files; video frames are not rendered.

## Build

The repository includes the Android source, automated test source, and GitHub Actions build workflow. Build and test status should be read from the relevant current workflow run rather than inferred from the presence of source code.

## Project status

**Completed application.** The previous repository documentation described VoiceDrop as an unfinished implementation and instructed future contributors to continue development. That status description is outdated and has been replaced. The project was completed for its record-label use case.

This completion statement records the project status and intended real-world use as confirmed by the developer. It should not be confused with a claim that every possible Android device, media codec, or OS version has been independently tested.
