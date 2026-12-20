# MOTION X

An Android motion-capture studio that turns a recorded or imported video into reusable human-pose animation data.

## Current version: 0.2.0

- Native Android app built with Kotlin.
- Record a clip with the device camera or import a video.
- On-device MediaPipe Pose Landmarker Lite inference.
- Detects up to 33 body landmarks per frame.
- Extracts estimated 3D world coordinates (meters, hip-centered) plus normalized image coordinates.
- Displays a 2D skeleton preview.
- Exports sampled motion frames to a structured JSON file.
- GitHub Actions downloads the model during CI and builds a debug APK.

## Processing limits

For the first mobile build, videos are sampled every 250 ms (4 samples/second) and only the first 20 seconds are analyzed. This keeps processing and memory use manageable on phones. A person should be visible clearly with their full body in frame. Results are estimated pose landmarks, not a studio-grade optical motion-capture solve.

All video analysis runs locally on the Android device. The model is downloaded during the GitHub Actions build; the app does not upload user videos to a server.

## Build

Requires JDK 17, Android SDK API 35, and Gradle 8.9.

The workflow downloads `pose_landmarker_lite.task` into `app/src/main/assets` before running:

```bash
gradle :app:assembleDebug
```

APK output: `app/build/outputs/apk/debug/app-debug.apk`.

## Roadmap

1. Smooth landmark tracks and reduce jitter.
2. Retarget world landmarks onto a rigged 3D character.
3. Add a 3D preview and timeline editor.
4. Export interoperable animation formats such as BVH, then add GLB/FBX workflows.
