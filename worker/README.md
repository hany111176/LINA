# LINA relay Worker

Cloudflare Worker for the LINA Android app.

- `POST /chat` accepts `{ "lang": "ar", "messages": [...] }` and returns `{ "reply": "..." }`.
- `POST /tts` accepts `{ "text": "..." }` and returns WAV audio in Egyptian Arabic using Azure Speech voice `ar-EG-SalmaNeural`.
- Chat uses the `GEMINI_API_KEY` Worker secret.
- Egyptian speech uses the `AZURE_SPEECH_KEY` and `AZURE_SPEECH_REGION` Worker secrets.
- The Android app token is supplied to the build as `LINA_APP_TOKEN`; secrets are not stored in source code.

## Required Cloudflare secrets

Configure these in the Cloudflare Worker dashboard under Settings → Variables and Secrets:

- `GEMINI_API_KEY`
- `AZURE_SPEECH_KEY`
- `AZURE_SPEECH_REGION` (for example, the Azure resource region)
- `LINA_APP_TOKEN`

The Android app calls `https://lina-api.hanyezzataziz.workers.dev`. Its `/tts` route returns Azure Speech WAV audio directly; users do not need to install a separate voice pack.

## Deploy

From this folder, with Wrangler authenticated:

```sh
npx wrangler deploy
```
