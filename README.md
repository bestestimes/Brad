# VoxNote Pro (#Bestestimes) — Android Studio Project

Native Kotlin + Jetpack Compose voice recorder built for **Samsung Galaxy S26 Ultra** and **Google Pixel 10 Pro XL**.

## Included Native Features
- **Bitrate control:** 46 kbps to 328 kbps (`MediaRecorder` AAC-LC `.m4a`).
- **Auto voice leveling:** Android `AutomaticGainControl` toggle + live amplitude tracking.
- **Background noise cut:** Android `NoiseSuppressor` + `AcousticEchoCanceler` toggle.
- **Microphone routing:** Built-in, Bluetooth headset / DJI Mic, and Wired / USB-C selection (`AudioManager`).
- **Voice sound profiles:** Natural, Broadcast, Deep Voice, Bright/Light, Soft/Quiet, Outdoor/Wind.
- **4 real-time VU meters:** Analog Arc, LED Stack, Waveform, and Radial Ring.
- **Screen-off recording:** `RecordingForegroundService` with `FOREGROUND_SERVICE_MICROPHONE`, `PARTIAL_WAKE_LOCK`, and live notification controls.
- **Scheduled recording:** `AlarmManager.setExactAndAllowWhileIdle` wakes the device and triggers `ScheduledRecordingReceiver`.
- **Share sheet:** Native Android share intents for **Facebook Messenger** (`com.facebook.orca`) and **Quick Share / System Share** via `FileProvider`.
- **#Bestestimes** branding with S26 Ultra & Pixel 10 Pro XL accent themes.

## How to Build Your APK (2 Options)

### Option 1: Build Automatically in the Cloud (No PC Required)
1. Create a new GitHub repository and upload the contents of this zip.
2. Go to the **Actions** tab → run **Build Android APK**.
3. Download the compiled `VoxNotePro-Bestestimes-debug.apk` from the workflow artifacts directly to your phone.

### Option 2: Android Studio
1. Open this folder in **Android Studio** (Ladybug or newer).
2. Let Gradle sync, then choose **Build → Build Bundle(s) / APK(s) → Build APK(s)**.
3. Install `app/build/outputs/apk/debug/app-debug.apk` on your S26 Ultra or Pixel 10 Pro XL.

## Battery & Schedule Tip (Android 15/16)
Set **App info → Battery → Unrestricted** and allow **Alarms & reminders** so scheduled recordings fire reliably with the screen off.
