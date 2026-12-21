# VĨ LƯƠNG BUSINESS Android wrapper

This Android project packages the existing `index.html` UI as-is in a WebView. The UI is not redesigned. GitHub Actions builds the Vite web bundle and copies `dist/` into `app/src/main/assets/www/` before Gradle assembles the APK.

## Build

From the repository root:

```bash
bun install --frozen-lockfile
bun run build
gradle -p android :app:assembleDebug
```

APK output: `android/app/build/outputs/apk/debug/app-debug.apk`.

## Native capabilities added

- Vietnamese Android speech input via the installed speech recognition provider (`EXTRA_PREFER_OFFLINE` is requested, but offline availability depends on the installed provider/language pack).
- Android TextToSpeech; offline Vietnamese speech depends on an installed Vietnamese voice in the device TTS engine.
- Notification Listener integration; the user must explicitly enable notification access in Android Settings. The app forwards only selected app labels.
- Flashlight control after runtime camera permission.
- Media volume control.
- DND control only after Notification Policy Access is granted.
- Opens relevant Android settings panels for Wi-Fi, Bluetooth, location, airplane mode, mobile data, battery, display, sound, security and assistant selection. Android does not permit ordinary apps to silently toggle several of these system radios/settings.
- Direct HTTP(S) audio URL playback in a foreground media service with notification controls. Demo `vl://` tracks are placeholders, not playable songs.
- Video remains in the app's video surface; Android Picture-in-Picture is requested when a real HTML video is playing and the user leaves the app. Playback still depends on a valid, permitted media URL and device WebView support.

## Security / platform constraints

Notification contents are sensitive. The Android user must enable Notification Access and choose apps in the app's existing notification settings list. Microphone, camera/torch, notification and DND permissions are requested or opened only when needed. Wi-Fi, Bluetooth, mobile data, GPS, airplane mode and other protected settings cannot be silently toggled by a normal third-party app on current Android versions; the app opens the relevant system page for user confirmation.
