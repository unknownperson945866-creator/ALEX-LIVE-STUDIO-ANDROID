# ALEX LIVE STUDIO 2.0 (Android)

Native Kotlin + Jetpack Compose broadcast studio for Android phones and tablets.

## 2.0 rebuild status

This branch is the controlled 2.0 rebuild line. Build workflow is enabled for this fix branch. It preserves the existing RootEncoder / MediaProjection foundation while removing the unused duplicate Studio workspace implementation.

### Current verified source modules
- Dashboard and adaptive navigation shell
- Persistent OBS-style Studio workspace
- Screen capture foreground service
- RootEncoder H.264/AAC preparation, RTMP/RTMPS publishing and MP4 recording actions
- Scene editor with locally persisted scene/layer data
- Audio mixer controls for the supported microphone and device-audio mix inputs
- Destination form for YouTube RTMPS and Custom RTMP

### Known incomplete work (not represented as finished)
- Scene layers are not yet composited into the outgoing encoder frames.
- Platform chat, OAuth, multi-destination streaming and remote moderation are not implemented.
- Dedicated Discord/app-audio bridge, music/SFX decks, full DSP and call-audio capture are not implemented. Android restricts third-party app/call audio capture.
- AI tools, avatar pipeline, full diagnostics and a production recordings library remain incomplete.
- A successful CI build is not proof of runtime stability; physical-device verification is required.

## 2.0 safety and lifecycle changes
- Guard repeated capture-start intents so a single-use MediaProjection permission result is not passed to `getMediaProjection()` more than once while a session is active.
- Keep the single OBS-style Studio workspace as the only active Studio UI implementation.

## Build
Use JDK 17+ and Android SDK 36 with Gradle 8.13:

```bash
gradle --no-daemon assembleDebug
```

APK: `app/build/outputs/apk/debug/app-debug.apk`

## Device acceptance checklist
1. Launch without crash.
2. Start screen share and verify the Android foreground notification.
3. Navigate across pages and return to Studio without requesting a second projection.
4. Open Destinations and validate Go Live preconditions without exposing a stream key.
5. Test RTMP only with a private test destination.
6. Stop capture and confirm the foreground notification/session ends cleanly.
