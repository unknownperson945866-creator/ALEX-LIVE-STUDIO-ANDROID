# ALEX LIVE STUDIO ANDROID

A native Android live-streaming application built with Kotlin and Jetpack Compose.

## Development approach
- Native Android project (not a website wrapper)
- Android phones and tablets
- Kotlin + Jetpack Compose
- MediaProjection-based screen capture foundation
- RootEncoder integration planned for RTMP streaming
- YouTube and custom RTMP destinations planned

## Build
Open the project in Android Studio, or use a compatible Gradle 8.11.1 installation with JDK 17+ and Android SDK 35:

```bash
gradle assembleDebug
```

The generated APK is at `app/build/outputs/apk/debug/app-debug.apk`.

## Status
Phase 1: project foundation and initial dashboard. Streaming, capture, and audio features will be added in later phases and must be tested on a real Android device.
