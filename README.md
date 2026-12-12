# LINA

LINA is an Arabic-first AI assistant for Android: Egyptian Arabic conversation, voice in and out, memory, and an animated 3D avatar.

This repository holds the Android app (Kotlin + Jetpack Compose), the Cloudflare Worker that relays chat to Google Gemini, and the GitHub Actions workflow that builds the APK in the cloud.

## Status: milestone 4 — voice modes (0.6.0)

What works in this source version:

- Android app in Kotlin + Jetpack Compose with Arabic-first right-to-left interface.
- Chat requests are relayed through the Cloudflare Worker to Gemini; the API key remains on the Worker.
- Speech input uses Android SpeechRecognizer.
- Speech output supports Gemini TTS from the Worker and Android TextToSpeech.
- Voice settings provide three modes: Automatic, Gemini, and Android.
- Automatic mode checks for a validated internet connection before using Gemini TTS, and falls back to Android TTS if offline or if cloud TTS fails.
- Gemini audio is cached on-device; the Worker also caches generated audio when its runtime cache is available.
- Hands-free mode resumes listening after LINA finishes speaking.
- Conversation history and voice preferences are stored locally.

The animated character and long-term personal memory are not implemented in this Android source snapshot yet. The app currently uses a chat interface, not a full animated 3D avatar.

### Voice architecture

- **Automatic:** Gemini TTS when the device has validated internet; Android TTS otherwise. If the Gemini request or playback fails, Android TTS is used as a fallback.
- **Gemini:** prefers the cloud-generated voice and falls back to Android TTS if the cloud service fails.
- **Android:** uses the device's installed text-to-speech voice only.

For Arabic, the Worker is configured to generate Egyptian-style speech using Gemini TTS. The actual voice availability depends on the Worker secret/configuration and the Gemini model/voice selected there. Android fallback quality depends on the voices installed on the device.

## How it fits together

```
Android app  --HTTPS-->  Cloudflare Worker (lina-api)  --HTTPS-->  Google Gemini
```

- The Gemini API key exists only as the Worker secret `GEMINI_API_KEY`. It is never in this repository, never in the APK, and never in the app's code.
- The Worker lives in `worker/`, is deployed at https://lina-api.hanyezzataziz.workers.dev, and exposes `POST /chat`, `POST /tts`, and a health check on `GET /`.
- The app's server address is the `LINA_API_URL` build config field in `app/build.gradle.kts`.

## Download the app

Every push to `main` builds a debug APK and attaches it to a GitHub Release. Open the [latest release](https://github.com/hany111176/LINA/releases/latest) and tap `LINA-debug.apk` to install it on an Android phone. Android asks for permission to install from an unknown source the first time, because this is not from Play Store.

The same APK is available as a build artifact on the Actions run page.

## Build locally

Requirements: JDK 17 and the Android SDK (platform 34, build-tools 34.0.0).

```
./gradlew assembleDebug
```

The APK lands in `app/build/outputs/apk/debug/app-debug.apk`.

## Deploy the Worker

From `worker/`, with wrangler logged in to the Cloudflare account:

```
npx wrangler deploy
npx wrangler secret put GEMINI_API_KEY
```

The Gemini model is set in `worker/wrangler.toml` as `GEMINI_MODEL`.

## Layout

- `app/src/main/java/com/lina/app/` - the chat screen, settings screen, view model, storage and the HTTP client.
- `app/src/main/res/values/` - app name and theme.
- `worker/src/index.js` - the relay Worker.
- `.github/workflows/build.yml` - builds the APK, uploads it as an artifact, and attaches it to a release.

## Secrets

Nothing secret belongs in this repository. It is public. API keys and backend credentials go in Worker secrets, GitHub Actions secrets or backend environment variables, never in source or commit history.
