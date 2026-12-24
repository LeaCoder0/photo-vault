# Photo Vault

A private photo storage Android app. Photos are stored in the app's private directory — invisible to the gallery and file manager. Protected by a PIN on every launch.

## Features

- PIN authentication (set on first launch, required every open)
- Categories with photo count
- Camera capture
- Import from gallery
- Share target (receive images from other apps)
- EXIF-based sort order (newest first by default, configurable)
- Full-screen photo viewer with swipe navigation
- Multi-select with drag-to-select, copy to gallery, delete
- Change PIN

## Requirements

| Tool | Version |
|------|---------|
| JDK | 17 (or 24 with Gradle 8.13+) |
| Android SDK | API 26 – 35 |
| Gradle | 8.13 |
| AGP | 8.7.3 |
| Kotlin | 2.0.21 |

## Build

### 1. Clone

```bash
git clone https://github.com/LeaCoder0/photo-vault.git
cd photo-vault
```

### 2. Set environment variables

```bash
export JAVA_HOME=/path/to/jdk-17        # adjust to your JDK path
export ANDROID_HOME=~/android-sdk         # adjust to your SDK path
```

### 3. Build debug APK

```bash
./gradlew assembleDebug
```

Output: `app/build/outputs/apk/debug/app-debug.apk`

### 4. Build release APK (unsigned)

```bash
./gradlew assembleRelease
```

### 5. Build release AAB (Play Store)

```bash
./gradlew bundleRelease
```

## Install via ADB

```bash
# Connect device with USB debugging enabled, then:
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

## Deploy (build + install in one step)

```bash
./gradlew assembleDebug && \
  adb install -r app/build/outputs/apk/debug/app-debug.apk
```

## Project structure

```
app/src/main/
├── java/com/photovault/
│   ├── PinActivity.kt          # Launcher — PIN set/verify
│   ├── MainActivity.kt         # Category list
│   ├── CategoryActivity.kt     # Photo grid, multi-select
│   ├── CameraActivity.kt       # CameraX capture
│   ├── PhotoViewActivity.kt    # Full-screen swipe viewer
│   ├── ShareReceiverActivity.kt# Share target from other apps
│   ├── ChangePinActivity.kt    # Change PIN flow
│   ├── PhotoViewModel.kt       # Sort order + photo ops
│   ├── CategoryViewModel.kt    # Category CRUD
│   ├── ExifUtils.kt            # Read EXIF capture date
│   ├── PhotoAdapter.kt         # Photo grid adapter (multi-select)
│   ├── CategoryAdapter.kt      # Category list adapter
│   └── data/
│       ├── AppDatabase.kt      # Room database singleton
│       ├── Category.kt / CategoryDao.kt
│       └── Photo.kt / PhotoDao.kt
└── res/
    ├── layout/                 # XML layouts
    ├── menu/                   # Toolbar and action mode menus
    └── values/                 # Themes, strings, colors
```

## Security

The PIN only locks the app's screens. Photos are kept unencrypted in the app's private folder, so someone with root access can read them. Uninstalling the app deletes them.

MIT licensed.
