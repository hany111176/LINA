# LINA

LINA is an Arabic-first AI assistant for Android: Egyptian Arabic conversation, voice in and out, memory, and an animated 3D avatar.

This repository holds the Android app (Kotlin + Jetpack Compose) and the GitHub Actions workflow that builds the APK in the cloud.

## Status: milestone 1

What works today:

- Native Android app written in Kotlin with Jetpack Compose.
- Opens to a right-to-left Arabic chat screen named LINA.
- Typing a message and pressing send adds it to the conversation and answers with a fixed placeholder reply.

Not in this milestone yet: any AI backend, voice input or output, the 3D avatar, and memory.

## Download the app

Every push to `main` builds a debug APK and attaches it to a GitHub Release. Open the [latest release](https://github.com/hany111176/LINA/releases/latest) and tap `LINA-debug.apk` to install it on an Android phone (allow install from unknown sources when the phone asks).

The same APK is available as a build artifact on the Actions run page.

## Build locally

Requirements: JDK 17 and the Android SDK (platform 34, build-tools 34.0.0).

```
./gradlew assembleDebug
```

The APK lands in `app/build/outputs/apk/debug/app-debug.apk`.

## Layout

- `app/src/main/java/com/lina/app/MainActivity.kt` - the chat screen.
- `app/src/main/res/values/` - app name and theme.
- `.github/workflows/build.yml` - builds the APK, uploads it as an artifact, and attaches it to a release.

## Secrets

Nothing secret belongs in this repository. It is public. API keys and backend credentials for later milestones go in GitHub Actions secrets or backend environment variables, never in source or commit history.
