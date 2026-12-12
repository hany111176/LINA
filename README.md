# LINA

LINA is an Arabic-first AI assistant for Android: Egyptian Arabic conversation, voice in and out, memory, and an animated 3D avatar.

This repository holds the Android app (Kotlin + Jetpack Compose), the Cloudflare Worker that relays chat to Google Gemini, and the GitHub Actions workflow that builds the APK in the cloud.

## Status: milestone 2

What works today:

- Native Android app in Kotlin with Jetpack Compose, right to left Arabic interface.
- Real conversation: your message goes to the Worker, Gemini answers in warm Egyptian Arabic, and the reply appears in the chat.
- Conversation history saved on the phone, so it survives closing the app.
- Settings screen: language for LINA's answers (Arabic or English) and a button that clears the conversation.
- If the Worker cannot be reached, the app shows a short Arabic error instead of hanging.

Not yet: voice input and output, the 3D avatar, long term memory beyond the conversation, and anything that needs a paid tier.

## How it fits together

```
Android app  --HTTPS-->  Cloudflare Worker (lina-api)  --HTTPS-->  Google Gemini
```

- The Gemini API key exists only as the Worker secret `GEMINI_API_KEY`. It is never in this repository, never in the APK, and never in the app's code.
- The Worker lives in `worker/`, is deployed at https://lina-api.hanyezzataziz.workers.dev, and only exposes `POST /chat` plus a health check on `GET /`.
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
