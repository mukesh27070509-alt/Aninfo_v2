# Anime Glass (Android 10+)

Anime series browser with an iOS 26 "Liquid Glass" look. Kotlin + Jetpack Compose, minSdk 29.
Data: [Jikan API](https://jikan.moe) (MyAnimeList) - no API key required.

## Build with GitHub Actions
1. Create a repo and push this folder's contents (keep `.github/workflows/android.yml`).
2. Open **Actions -> Build Android APK** (runs on every push, or press *Run workflow*).
3. Download the `AnimeGlass-apk` artifact and install `app-release.apk` (or `app-debug.apk`).

## Local build
`gradle assembleDebug` (Gradle 8.7+, JDK 17), or open in Android Studio.
