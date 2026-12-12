# LINA relay Worker

A small Cloudflare Worker that sits between the Android app and Google Gemini.

- `POST /chat` with `{ "lang": "ar", "messages": [{ "role": "user", "text": "..." }] }`
- returns `{ "reply": "..." }` or `{ "error": "..." }`
- `POST /tts` with `{ "text": "..." }` returns generated WAV audio from Gemini TTS. Requires the `GEMINI_API_KEY` Worker secret.

The Gemini API key is never in this repository. It lives as the Worker secret `GEMINI_API_KEY`.

## Deploy

From this folder, with wrangler logged in to the Cloudflare account:

```
npx wrangler deploy
npx wrangler secret put GEMINI_API_KEY
```

Or paste `src/index.js` into the Worker editor in the Cloudflare dashboard, then add `GEMINI_API_KEY` under Settings, Variables and Secrets.

The app expects the Worker at `https://lina-api.hanyezzataziz.workers.dev` (set in `app/build.gradle.kts` as `LINA_API_URL`).
