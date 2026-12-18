# AGY

[![Android CI/CD](https://github.com/AndrewQng/AGY/actions/workflows/android.yml/badge.svg)](https://github.com/AndrewQng/AGY/actions/workflows/android.yml)
[![Latest Release](https://img.shields.io/github/v/release/AndrewQng/AGY)](https://github.com/AndrewQng/AGY/releases/latest)

Fullscreen hybrid Android app for **Google Antigravity Web Remote Control** (`https://antigravity.google.com`), spun out from [AndrewQng/Agust](https://github.com/AndrewQng/Agust) and reusing the Agust logo and adaptive launcher icons.

## Features

- **Clean fullscreen WebView** — no browser chrome or top bar cluttering the screen, with only a thin 2dp loading indicator while navigating.
- **Google Sign-In & persistent sessions** — strips Android WebView UA markers (`; wv`, `Version/X.X`), enables third-party cookies, flushes cookies on pause/stop, and supports OAuth popup windows (`onCreateWindow`).
- **SPA-friendly scrolling** — no `SwipeRefreshLayout` hijacking inner scroll containers inside Antigravity chats.
- **Deep link support** — handles `https://antigravity.google.com/r/*` handoff links directly from `agy /remote-control`.
- **File & image upload** — supports `onShowFileChooser` for attaching files/screenshots in conversations.
- **Offline / error recovery** — displays a clean dark screen with **Retry** and **Open in Browser** (Chrome Custom Tabs) fallback.
- **Hardware back navigation** — navigates WebView history before exiting the app.
- **Lightweight** — native Kotlin shell (~2.7 MB APK), no Node/Expo runtime needed.

## Download

Grab the latest `AGY.apk` from the [Releases](https://github.com/AndrewQng/AGY/releases/latest) page and install it directly on Android (Android 7.0+ / API 24+).

> **Tip:** Make sure **Enable Remote Control** is turned on in the Antigravity Desktop App (Settings → Application) or run `agy remote-control start` on your host machine.

## Build locally

Requires **JDK 17** and **Android SDK 35**.

```powershell
$env:JAVA_HOME = "D:\Android\jdk-17"
$env:ANDROID_HOME = "D:\Android\Sdk"
.\gradlew.bat assembleRelease --no-daemon
```

Output APK: `app\build\outputs\apk\release\app-release.apk`

## CI/CD

GitHub Actions ([`.github/workflows/android.yml`](.github/workflows/android.yml)) automatically:

1. Builds `AGY.apk` on every push and pull request to `main`.
2. Uploads `AGY.apk` as a workflow artifact.
3. Publishes a GitHub Release with `AGY.apk` attached whenever a `v*` tag is pushed.

## Origin

Spun out from **[AndrewQng/Agust](https://github.com/AndrewQng/Agust)**. Reuses the minimalist geometric arch logo and dark theme palette.
