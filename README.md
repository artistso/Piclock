# Piclock

Piclock is an Android clock that combines a traditional time display with the digits of π.

## Features

- **Classic dial** — Displays π digits around a conventional clock face
- **Unit circle dial** — Visualizes the current time around a π/6-labelled unit circle
- **π Explorer** — Search for digit sequences among thousands of π decimals
- **Digit slicing** — Adjust the displayed digit sequence
- **Live clock** — Includes hour, minute, and smooth second hands
- **Drag scrubbing** — Drag across either dial to preview a time
- **Material 3** — Supports light and dark themes, including Android dynamic colors

## Requirements

- Android 8.0 (API 26) or newer
- Android Studio
- JDK 17
- Android SDK 35

## Build and Run

```bash
git clone https://github.com/artistso/Piclock.git
cd Piclock
```

Open the project in Android Studio, then build and run it on an emulator or Android device.

## Install the APK

After building the debug APK:

```bash
adb install app/build/outputs/apk/debug/app-debug.apk
```

## Technology

- Kotlin
- Android SDK
- Jetpack Compose
- Material 3
- Kotlin Coroutines
- Android DataStore
- Gibbons π spigot algorithm

## Project Structure

```text
Piclock/
├── deepseek_kotlin_*.kt  # Kotlin application components
├── deepseek_bash_*.sh    # Development helper script
└── .github/              # GitHub configuration
```

> The repository currently uses standalone source filenames. They can be organized into a standard Android project layout under `app/src/main/java/com/piclock/`.

## License

No license has been specified for this repository. All rights are reserved unless a license is added.

## Author

Created and maintained by [artistso](https://github.com/artistso).
