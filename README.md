# ScentSafe Android

Android version of the ScentSafe drowsiness detection app for drivers.

## Setup

### 1. Open in Android Studio

Open the `/Users/dominicyu/Desktop/ScentSafe-Android/` folder in Android Studio. It will auto-detect it as a Gradle project.

### 2. Download the MediaPipe Face Landmarker Model

Download `face_landmarker.task` and place it in `app/src/main/assets/`:

```
https://storage.googleapis.com/mediapipe-models/face_landmarker/face_landmarker/float16/latest/face_landmarker.task
```

### 3. Add Sound Files (Optional)

Place your alert sound files in `app/src/main/res/raw/`:
- `warning_bell.mp3`
- `warning_cash.mp3`
- `warning_cock.mp3`
- `drowsiness_alarm.mp3`
- `drowsiness_yay.mp3`
- `drowsiness_urgent.mp3`

You can copy these from the iOS project's bundle resources.

### 4. Sync Gradle and Build

Click "Sync Now" when prompted, then Build > Make Project (or Ctrl+F9).

### 5. Run on Device

Connect an Android device with a front camera and run the app.

**Important**: The front camera is required for face detection. The app will not work properly on emulators without camera support.

## Architecture

- **Language**: Kotlin
- **UI**: XML layouts + Activities/Fragments (optimized for older/budget phones)
- **Camera**: CameraX
- **Face Detection**: MediaPipe Face Landmarker (468 landmarks)
- **BLE**: Android Bluetooth LE APIs (ESP32/XIAO scent devices)
- **Database**: Room (rides, events, alertness score)
- **Preferences**: SharedPreferences (settings, calibration)
- **DI**: Hilt
- **Min SDK**: 24 (Android 7.0)

## Project Structure

```
app/src/main/java/com/scentsafe/android/
├── model/          - Data models (DataModels, AlertnessModels)
├── data/           - Persistence (Room DB, PreferencesManager)
├── viewmodel/      - Business logic managers
│   ├── DrowsinessDetectionManager  - State machine (EAR/MAR/PERCLOS)
│   ├── FaceLandmarkViewModel       - MediaPipe face landmarker
│   ├── BluetoothManager            - BLE scent device
│   ├── SoundManager                - Alert sounds + vibration
│   ├── AlertnessScoreManager       - Score tracking
│   ├── RideHistoryManager          - Ride session management
│   ├── InsightsEngine              - Driving pattern analysis
│   └── DrivingMonitor              - Location-based idle detection
├── ui/
│   ├── login/      - Login screen
│   ├── onboarding/ - 5-step onboarding flow
│   ├── main/       - Main activity with bottom nav
│   ├── driving/    - Camera + drowsiness detection
│   ├── history/    - Ride history list + detail
│   ├── alertness/  - Dashboard with buddy + score
│   └── settings/   - App settings
└── util/           - Calculations, colors, image utils
```

## BLE Device Compatibility

Connects to the same ESP32/XIAO scent devices as the iOS version:
- Service UUID: `4fafc201-1fb5-459e-8fcc-c5c9c331914b`
- Characteristic UUID: `beb5483e-36e1-4688-b7f5-ea07361b26a8`
- Sends: `NORMAL\n`, `WARNING\n`, `DANGER\n`
