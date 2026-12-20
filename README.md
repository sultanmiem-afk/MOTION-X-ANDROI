# MOTION X

A mobile motion-capture studio for Android. Record or import a video, turn human movement into animation, preview it on a 3D character, and export it for use in other projects.

## Current foundation (v0.1.0)

- Native Android application scaffold (Kotlin).
- Home screen and motion-capture workflow overview.
- Record a video using the device's camera app.
- Import an existing video from device storage.
- GitHub Actions workflow to build and upload a debug APK.

## Roadmap

1. **Pose tracking:** run on-device human pose detection on imported/recorded video.
2. **Motion data:** convert detected landmarks into a time-based skeleton animation.
3. **3D preview:** retarget motion onto a rigged character.
4. **Editor:** trim, retime, and combine motion clips.
5. **Export:** add interoperable motion formats such as BVH, then evaluate GLB/FBX workflows.

## Build

Requires JDK 17, Android SDK (API 35), and Gradle 8.9.

```bash
gradle :app:assembleDebug
```

The APK is generated at `app/build/outputs/apk/debug/app-debug.apk`.

## Notes

The current version is the project foundation only. It captures/imports video; pose estimation, 3D retargeting, and animation export are planned next.
