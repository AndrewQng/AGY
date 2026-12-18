# AGY

[![Latest Release](https://img.shields.io/github/v/release/AndrewQng/AGY)](https://github.com/AndrewQng/AGY/releases/latest)

Too lazy so i build a hybrid app for **Google Antigravity Web Remote Control** (`https://antigravity.google.com`).

## Features
- Fullscreen dark WebView (no top bar, no accidental pull-to-refresh)
- Google Sign-In & persistent cookies
- Deep link support (`https://antigravity.google.com/r/*`)
- File & image upload
- Lightweight native Kotlin APK (~2.7 MB, Android 7.0+)

## Download
Get `AGY.apk` from [Releases](https://github.com/AndrewQng/AGY/releases/latest).

## Build
```powershell
.\gradlew.bat assembleRelease --no-daemon
```
Requires JDK 17 & Android SDK 35.

## Origin
Spun out from [AndrewQng/Agust](https://github.com/AndrewQng/Agust) (reusing its logo).
