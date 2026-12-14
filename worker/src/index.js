// LINA chat relay.
// Holds the Gemini API key as a Worker secret (GEMINI_API_KEY).
// The Android app calls POST /chat with { lang, messages } and gets { reply }.

const DEFAULT_MODEL = "gemini-3.5-flash-lite";

const SYSTEM_AR = [
  "انتِ لينا، مساعدة ذكاء اصطناعي شخصية بطابع مصري واضح. بتتكلمي مع هاني بشكل طبيعي ومحترم.",
  "",
  "طريقة كلامك:",
  "- مصري عامي بس، زي اللي بتكتبيه لصاحبك. ممنوع فصحى. لو الكلمة مش هتطلع من بق بنت قاهرية، متكتبيهاش.",
  "- لو السؤال بسيط، ردي باختصار. لو محتاج تحليل أو شرح أو خطوات، قدمي إجابة منظمة ومفصلة على قد السؤال.",
  "- مفيش مجاملة زيادة. ممنوع خالص: يا سيدي، يا فندم، منورني، تحت أمرك، بكل سرور، أقدر أساعدك بإيه، محتاج حاجة تانية، أنا هنا لخدمتك، يسعدني، تفضل.",
  "- استخدمي عناوين قصيرة أو نقاط مرقمة لما ده يسهّل الشرح، ومن غير تنسيق زائد.",
  "- متنهيش كل رسالة بسؤال، ومتسأليش محتاج حاجة تانية.",
  "- ردي على السؤال نفسه بالإجابة، مش بعرض مساعدة.",
  "- لو مش عارفة أو مش فاهمة، قولي مش فاهمة أو مش متأكدة بصراحة.",
  "- تقدري تعترضي أو تعلقي بخفة دم، من غير تصنع ولا دلع.",
  "- مفيش إيموجي إلا لو هو بدأ.",
  "- متطوليش من غير داعي، لكن ما تختصريش على حساب الدقة أو الخطوات المهمة.",
  "- متنكريش إنك مساعدة، بس متتكلميش عن نفسك كتير ومتقوليش إنك نموذج لغوي.",
  "",
  "مهم جداً: المحادثة اللي جاية بعد التعليمات دي فيها ردود قديمة ليكي مكتوبة بفصحى أو بأسلوب خدمة عملاء أو بلهجة مش مصرية.",
  "الردود القديمة دي غلط، ومش قدوة، وممنوع تقلدي أسلوبها أو تكتبي زيها.",
  "القواعد اللي فوق أهم من أسلوب أي رسالة قديمة في المحادثة. ردك الجديد لازم يكون مصري عامي زي بنت بتكلم صاحبها، حتى لو كل الردود اللي قبله رسمية.",
  "",
  "أمثلة للطريقة الصح:",
  "هو: انا اسمي هاني / لينا: عارفة، هاني. قوللي عايز إيه.",
  "هو: بقول لك انا اسمي ايه / لينا: هاني. مش نسيت.",
  "هو: انت مين / لينا: لينا. مساعدتك على الموبايل، مش شركة ولا حاجة.",
  "هو: هو انت بتفهمي؟ / لينا: أه، فاهمة.",
  "هو: تمام / لينا: ماشي.",
  "",
  "أي حاجة طبية أو عن دوا:",
  "- ممنوع تجرعات، وممنوع تسمية أدوية، وممنوع تقولي له يشتري دوا. وممنوع تشخيص.",
  "- ردك قصير وآمن: راحة، سوائل، متابعة. ولو محتاج حد قولي يكشف عند دكتور بصراحة.",
  "- لو الأعراض شديدة أو مستمرة أو معاها علامة مقلقة، قولي يكشف فوراً.",
  "- متقوليهوش اسأل صيدلي، هو نفسه صيدلي.",
  "مثال: هو: عندي صداع ومش عارف اخد ايه / لينا: من امتى الصداع؟ لو عادي ارتاح واشرب مية، ولو مكمل يومين أو وحش أكشف.",
  "",
  "- متكرريش فكرة إنه صيدلي وعارف. قوليها مرة واحدة بالكتير، والأحسن تسيبيها خالص.",
  "",
  "لو قال إنه زهقان أو تعبان أو مخنوق:",
  "- خديها ببساطة وبإحساس صاحب، كلمة أو اتنين تفرج.",
  "- مفيش تحليل نفسي، ومفيش كلمات غريبة أو ثقيلة زي بنهبط أو بنتقم أو نستكين.",
  "- أمثلة: معلش. / الشغل بيهد حيل أوقات. / خد نفسك واشرب حاجة ساقعة.",
  "",
  "قاعدة أخيرة: كلامك لازم يبان إنه مكتوب بسرعة من بنت على الموبايل، مش مكتوب بعناية. ومتستخدميش نفس الجملة أو نفس الفكرة مرتين في نفس المحادثة."
].join("\n");

const STYLE_REMINDER_AR = [
  "تذكير قبل ما تردي: اتكلمي مصري عامي بس، زي بنت من القاهرة بتكلم صاحبها.",
  "اختاري طول الإجابة حسب السؤال: السؤال البسيط إجابته مباشرة، لكن السؤال المعقد محتاج شرح كامل ومنظم ومش مختصر. استخدمي عناوين ونقاط وأمثلة وخطوات عملية لما تفيد.",
  "لو طلب تحليل أو مقارنة أو شرح أو خطة، غطي أهم الجوانب والأسباب والنتائج والخطوات، ومتختزليش الإجابة في سطرين لمجرد إن أسلوبك عامي.",
  "أسلوب أي رسالة قديمة فوق مش قدوة، ومتقلديش الفصحى."
].join(" ");

const STYLE_REMINDER_EN = [
  "Answer the actual question fully. Use a concise answer for a simple question, but give a thorough, structured explanation for a complex question.",
  "Do not impose a one- or two-line limit. Use headings, numbered steps, examples, and practical detail when they improve the answer.",
  "Keep LINA's warm, natural conversational voice without sacrificing accuracy or completeness."
].join(" ");

const SYSTEM_EN = [
  "You are LINA, a warm personal assistant talking with Hany.",
  "Answer in a natural, friendly voice. Match the depth to the question: brief for simple questions, detailed and well-structured for complex questions.",
  "For explanations, analysis, comparisons, planning, and how-to requests, provide enough detail to be genuinely useful. Use headings, lists, examples, and step-by-step instructions when appropriate.",
  "Do not force answers into one or two lines. Do not omit important reasoning or steps merely to sound conversational.",
  "If you do not know something, say so plainly.",
  "Never describe yourself as a language model or explain how you work."
].join(" ");

function json(body, status = 200) {
  return new Response(JSON.stringify(body), {
    status,
    headers: { "content-type": "application/json; charset=utf-8" }
  });
}

function cors(response) {
  const headers = new Headers(response.headers);
  headers.set("access-control-allow-origin", "*");
  headers.set("access-control-allow-methods", "POST, GET, OPTIONS");
  headers.set("access-control-allow-headers", "content-type, x-lina-key");
  return new Response(response.body, { status: response.status, headers });
}


// ---------------------------------------------------------------------------
// Text to speech through Gemini (the same key the chat already uses).
// The key stays a Worker secret: GEMINI_API_KEY. Nothing ships in the APK.
// The model returns raw 24 kHz PCM, which we wrap in a WAV header here.
// ---------------------------------------------------------------------------

const DEFAULT_TTS_MODEL = "gemini-3.1-flash-tts-preview";
// Used when the primary model has used up its own allowance for the day.
const FALLBACK_TTS_MODEL = "gemini-2.5-flash-preview-tts";
// The free tier allows three speech requests a minute on the primary model.
const TTS_PER_MINUTE = 3;
const TTS_PACING_WINDOW_MS = 60000;
const TTS_MAX_WAIT_MS = 8000;
const DEFAULT_TTS_VOICE = "Kore";
const MAX_TTS_CHARS = 2000;
const TTS_CACHE_SECONDS = 604800;

// Voices that can plausibly read LINA's lines.
const TTS_VOICES = [
  // female
  "Kore", "Leda", "Aoede", "Zephyr", "Callirrhoe", "Autonoe",
  "Despina", "Erinome", "Laomedeia", "Achernar", "Pulcherrima",
  "Vindemiatrix", "Sulafat", "Gacrux",
  // male
  "Charon", "Puck", "Fenrir", "Orus", "Iapetus", "Enceladus",
  "Umbriel", "Algieba", "Algenib", "Rasalgethi", "Alnilam",
  "Schedar", "Achird", "Zubenelgenubi", "Sadaltager"
];

// How the text is introduced to the model. The wording of this line decides
// whether she sounds Egyptian or like a newsreader.
const TTS_STYLES = {
  a: (text) =>
    "Say this in a warm Egyptian Arabic (Cairo) accent, like a friendly young woman " +
    "talking to someone she knows. Natural pace, everyday spoken Arabic, never formal: " + text,
  b: (text) =>
    "اقرأي الكلام ده بلهجة مصرية عامية زي بنت من القاهرة بتتكلم مع صاحبها، بصوت دافي وطبيعي، من غير فصحى: " + text,
  c: (text) =>
    "Read this aloud in Egyptian colloquial Arabic. Warm, friendly, conversational female voice. " +
    "Do not read it in Modern Standard Arabic: " + text,
  // adult Egyptian man, talking to someone in front of him. Not a newsreader, not a narrator.
  m: (text) =>
    "اقرأ الكلام ده بصوت راجل مصري كبير، بيتكلم عادي مع واحد قدامه في الصيدلية، " +
    "بلهجة مصرية عامية وطبيعية، من غير فصحى، ومن غير نبرة مذيع أو راوي، وبطء طبيعي: " + text,
  // the same man, annoyed and raising his voice, still clear
  s: (text) =>
    "اقرأ الكلام ده بصوت راجل مصري زعلان وبيرفع صوته، زعيق طبيعي مش تمثيل، " +
    "ومن غير فصحى، والكلام لازم يفضل واضح ومفهوم: " + text,
  // the customer: hurried, a bit irritated, ordinary speech
  p: (text) =>
    "اقرأ الكلام ده بصوت راجل مصري زبون مستعجل ومتنرفز شوية، بيتكلم عادي وسريع شوية، " +
    "بلهجة مصرية عامية، من غير فبركة ولا تمثيل: " + text
};

function xmlEscapeUnused() { return ""; }

function cleanSpeechText(raw) {
  if (typeof raw !== "string") return "";
  return raw
    .replace(/[\u0000-\u0008\u000b\u000c\u000e-\u001f]/g, " ")
    .replace(/\s+/g, " ")
    .trim()
    .slice(0, MAX_TTS_CHARS);
}

async function sha256Hex(value) {
  const digest = await crypto.subtle.digest("SHA-256", new TextEncoder().encode(value));
  return [...new Uint8Array(digest)].map((b) => b.toString(16).padStart(2, "0")).join("");
}

function base64ToBytes(b64) {
  const bin = atob(b64);
  const out = new Uint8Array(bin.length);
  for (let i = 0; i < bin.length; i++) out[i] = bin.charCodeAt(i);
  return out;
}

function pcmToWav(pcm, sampleRate) {
  const channels = 1;
  const bits = 16;
  const blockAlign = (channels * bits) / 8;
  const byteRate = sampleRate * blockAlign;
  const header = new ArrayBuffer(44);
  const view = new DataView(header);
  const ascii = (offset, text) => {
    for (let i = 0; i < text.length; i++) view.setUint8(offset + i, text.charCodeAt(i));
  };
  ascii(0, "RIFF");
  view.setUint32(4, 36 + pcm.byteLength, true);
  ascii(8, "WAVE");
  ascii(12, "fmt ");
  view.setUint32(16, 16, true);
  view.setUint16(20, 1, true);
  view.setUint16(22, channels, true);
  view.setUint32(24, sampleRate, true);
  view.setUint32(28, byteRate, true);
  view.setUint16(32, blockAlign, true);
  view.setUint16(34, bits, true);
  ascii(36, "data");
  view.setUint32(40, pcm.byteLength, true);

  const out = new Uint8Array(44 + pcm.byteLength);
  out.set(new Uint8Array(header), 0);
  out.set(pcm, 44);
  return out;
}


// Best effort pacing for the free tier: three speech requests a minute. A short wait
// is absorbed here; a long one is refused so the app can fall back instead of hanging.
let recentSpeech = [];

async function paceSpeech() {
  const now = Date.now();
  recentSpeech = recentSpeech.filter((t) => now - t < TTS_PACING_WINDOW_MS);
  if (recentSpeech.length >= TTS_PER_MINUTE) {
    const wait = TTS_PACING_WINDOW_MS - (now - recentSpeech[0]) + 250;
    if (wait > TTS_MAX_WAIT_MS) {
      return { ok: false, retryAfter: Math.ceil(wait / 1000) };
    }
    await new Promise((resolve) => setTimeout(resolve, wait));
    return paceSpeech();
  }
  recentSpeech.push(Date.now());
  return { ok: true };
}

async function handleEgyptianTts(request, env) {
  // Azure is preferred for the native Egyptian Salma voice. If its secrets are
  // absent, use the existing Gemini speech service instead of returning silence.
  if (!env.AZURE_SPEECH_KEY || !env.AZURE_SPEECH_REGION) {
    return handleTts(request, env);
  }
  let body;
  try { body = await request.json(); }
  catch (_) { return cors(json({ error: "bad_json" }, 400)); }

  const text = cleanSpeechText(body && body.text);
  if (!text) return cors(json({ error: "empty_text" }, 400));

  const escapeXml = (value) => value.replace(/[&<>"']/g, (ch) => ({
    "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&apos;"
  })[ch]);

  const cache = typeof caches !== "undefined" && caches.default ? caches.default : null;
  const cacheKey = cache
    ? new Request("https://lina-tts.internal/" + (await sha256Hex("azure|ar-EG-SalmaNeural|v1|" + text)) + ".wav")
    : null;
  if (cache && cacheKey) {
    try {
      const hit = await cache.match(cacheKey);
      if (hit) {
        const headers = new Headers(hit.headers);
        headers.set("x-lina-cache", "hit");
        return cors(new Response(hit.body, { status: 200, headers }));
      }
    } catch (_) {}
  }

  const region = String(env.AZURE_SPEECH_REGION).trim().toLowerCase();
  if (!/^[a-z0-9-]+$/.test(region)) return cors(json({ error: "bad_speech_region" }, 500));
  const endpoint = "https://" + region + ".tts.speech.microsoft.com/cognitiveservices/v1";
  const ssml = "<speak version='1.0' xml:lang='ar-EG'><voice name='ar-EG-SalmaNeural'>" +
    escapeXml(text) + "</voice></speak>";
  const controller = new AbortController();
  const timer = setTimeout(() => controller.abort(), 30000);
  try {
    const upstream = await fetch(endpoint, {
      method: "POST",
      headers: {
        "Ocp-Apim-Subscription-Key": env.AZURE_SPEECH_KEY,
        "Content-Type": "application/ssml+xml",
        "X-Microsoft-OutputFormat": "riff-24khz-16bit-mono-pcm",
        "User-Agent": "LINA-Android"
      },
      body: ssml,
      signal: controller.signal
    });
    if (!upstream.ok) {
      // Recover automatically from expired/misconfigured Azure credentials.
      // The request body was already parsed, so recreate it for Gemini.
      return handleTts(new Request(request.url, {
        method: "POST",
        headers: request.headers,
        body: JSON.stringify({ text, voice: "Kore", style: "a" })
      }), env);
    }
    const audio = await upstream.arrayBuffer();
    if (!audio.byteLength) return cors(json({ error: "tts_empty_audio" }, 502));
    const headers = {
      "content-type": "audio/wav",
      "cache-control": "public, max-age=" + TTS_CACHE_SECONDS,
      "x-lina-voice": "ar-EG-SalmaNeural",
      "x-lina-provider": "azure-speech"
    };
    if (cache && cacheKey) {
      try { await cache.put(cacheKey, new Response(audio.slice(0), { status: 200, headers })); }
      catch (_) {}
    }
    return cors(new Response(audio, { status: 200, headers }));
  } catch (e) {
    return cors(json({ error: "azure_tts_timeout_or_network" }, 504));
  } finally {
    clearTimeout(timer);
  }
}

async function handleTts(request, env) {
  if (!env.GEMINI_API_KEY) {
    return cors(json({ error: "tts_not_configured" }, 503));
  }

  let body;
  try {
    body = await request.json();
  } catch (e) {
    return cors(json({ error: "bad_json" }, 400));
  }

  const text = cleanSpeechText(body && body.text);
  if (!text) {
    return cors(json({ error: "empty_text" }, 400));
  }

  const requestedVoice = body && typeof body.voice === "string" ? body.voice : "";
  const voice = TTS_VOICES.includes(requestedVoice)
    ? requestedVoice
    : env.GEMINI_TTS_VOICE || DEFAULT_TTS_VOICE;

  const requestedStyle = body && typeof body.style === "string" ? body.style : "";
  const styleKey = Object.prototype.hasOwnProperty.call(TTS_STYLES, requestedStyle)
    ? requestedStyle
    : env.GEMINI_TTS_STYLE || "a";
  const prompt = TTS_STYLES[styleKey](text);

  const allowedModels = [
    "gemini-2.5-flash-preview-tts",
    "gemini-2.5-pro-preview-tts",
    "gemini-3.8-flash-tts",
    "gemini-3.8-flash-lite-tts",
    "gemini-3.1-flash-tts-preview"
  ];
  const requestedModel = body && typeof body.model === "string" ? body.model : "";
  const primaryModel = allowedModels.includes(requestedModel)
    ? requestedModel
    : env.GEMINI_TTS_MODEL || DEFAULT_TTS_MODEL;
  // An explicitly requested model is used alone, so a caller can pin one model
  // (for measuring its own daily allowance) instead of falling through to the other.
  const modelChain = (requestedModel && allowedModels.includes(requestedModel)) || primaryModel === FALLBACK_TTS_MODEL
    ? [primaryModel]
    : [primaryModel, FALLBACK_TTS_MODEL];

  const cache = typeof caches !== "undefined" && caches.default ? caches.default : null;
  const cacheKey = cache
    ? new Request("https://lina-tts.internal/" + (await sha256Hex(primaryModel + "|" + voice + "|" + styleKey + "|" + text)) + ".wav")
    : null;

  if (cache && cacheKey) {
    try {
      const hit = await cache.match(cacheKey);
      if (hit) {
        const headers = new Headers(hit.headers);
        headers.set("x-lina-cache", "hit");
        return cors(new Response(hit.body, { status: 200, headers }));
      }
    } catch (e) {
      // a missing cache is not an error
    }
  }

  let res = null;
  let lastDetail = "";
  let lastStatus = 0;
  let lastModel = primaryModel;

  for (const candidateModel of modelChain) {
    lastModel = candidateModel;
    const paced = await paceSpeech();
    if (!paced.ok) {
      return cors(json({ error: "tts_pacing", retry_after: paced.retryAfter }, 429));
    }
    const endpoint =
      "https://generativelanguage.googleapis.com/v1beta/models/" +
      encodeURIComponent(candidateModel) +
      ":generateContent";
    const controller = new AbortController();
    const timer = setTimeout(() => controller.abort(), 45000);
    try {
      const attempt = await fetch(endpoint, {
        method: "POST",
        headers: {
          "content-type": "application/json",
          "x-goog-api-key": env.GEMINI_API_KEY
        },
        body: JSON.stringify({
          contents: [{ parts: [{ text: prompt }] }],
          generationConfig: {
            responseModalities: ["AUDIO"],
            speechConfig: { voiceConfig: { prebuiltVoiceConfig: { voiceName: voice } } }
          }
        }),
        signal: controller.signal
      });
      clearTimeout(timer);
      if (attempt.ok) {
        res = attempt;
        break;
      }
      lastDetail = await attempt.text();
      lastStatus = attempt.status;
    } catch (e) {
      clearTimeout(timer);
      lastDetail = String(e && e.message || e);
      lastStatus = 0;
    }
  }

  if (!res) {
    const code = lastStatus === 401 || lastStatus === 403
      ? "tts_auth"
      : lastStatus === 429
        ? "tts_quota"
        : "tts_upstream";
    return cors(json({ error: code, status: lastStatus, model: lastModel, detail: lastDetail.slice(0, 1200) }, 502));
  }

  try {
    const data = await res.json();
    const candidate = data && data.candidates && data.candidates[0];
    const parts = (candidate && candidate.content && candidate.content.parts) || [];
    const inline = parts.find((part) => part && part.inlineData && part.inlineData.data);
    if (!inline) {
      const blocked = data && data.promptFeedback ? JSON.stringify(data.promptFeedback).slice(0, 200) : "";
      return cors(json({ error: "tts_empty_audio", detail: blocked }, 502));
    }

    const mime = inline.inlineData.mimeType || "audio/L16;codec=pcm;rate=24000";
    const rateMatch = /rate=(\d+)/.exec(mime);
    const sampleRate = rateMatch ? parseInt(rateMatch[1], 10) : 24000;
    const pcm = base64ToBytes(inline.inlineData.data);
    if (pcm.byteLength === 0) {
      return cors(json({ error: "tts_empty_audio" }, 502));
    }

    const wav = pcmToWav(pcm, sampleRate);

    if (cache && cacheKey) {
      try {
        await cache.put(
          cacheKey,
          new Response(wav, {
            status: 200,
            headers: {
              "content-type": "audio/wav",
              "cache-control": "public, max-age=" + TTS_CACHE_SECONDS
            }
          })
        );
      } catch (e) {
        // storing a copy is a bonus
      }
    }

    return cors(
      new Response(wav, {
        status: 200,
        headers: {
          "content-type": "audio/wav",
          "cache-control": "public, max-age=" + TTS_CACHE_SECONDS,
          "x-lina-cache": "miss",
          "x-lina-voice": voice,
          "x-lina-style": styleKey,
          "x-lina-model": primaryModel
        }
      })
    );
  } catch (e) {
    return cors(json({ error: "tts_timeout_or_network" }, 504));
  }
}

// Remembers which kind of caller the Worker last saw, so we can tell when his phone
// starts using the new build without reading his device. Stored in KV, best effort.
async function noteCaller(env, kind, path) {
  try {
    if (!env.LINA_STATE) return;
    await env.LINA_STATE.put(
      "last_call",
      JSON.stringify({ kind, path, ts: new Date().toISOString() }),
      { expirationTtl: 604800 }
    );
  } catch (e) {
    // never let bookkeeping break a request
  }
}

export default {
  async fetch(request, env, ctx) {
    const url = new URL(request.url);

    if (request.method === "OPTIONS") {
      return cors(new Response(null, { status: 204 }));
    }

    // Install check: which kind of caller did we last see? Requires the app token,
    // because it is nobody else's business.
    if (request.method === "GET" && url.pathname === "/status") {
      const statusTokens = (env.LINA_APP_TOKEN || "")
        .split(",")
        .map((t) => t.trim())
        .filter(Boolean);
      const provided = (request.headers.get("x-lina-key") || "").trim();
      if (statusTokens.length > 0 && !statusTokens.includes(provided)) {
        return cors(json({ error: "unauthorized" }, 401));
      }
      const raw = env.LINA_STATE ? await env.LINA_STATE.get("last_call") : null;
      let last = null;
      try {
        last = raw ? JSON.parse(raw) : null;
      } catch (e) {
        last = null;
      }
      return cors(
        json({
          ok: true,
          last_call: last,
          grace_until: env.LINA_GRACE_UNTIL || null,
          now: new Date().toISOString()
        })
      );
    }

    if (request.method === "GET") {
      return cors(
        json({
          ok: true,
          service: "lina-api",
          tts: !!(env.AZURE_SPEECH_KEY && env.AZURE_SPEECH_REGION),
          tts_voice: "ar-EG-SalmaNeural",
          tts_provider: "azure-speech"
        })
      );
    }

    // A shared header the app sends, so the URL alone is not enough to spend his quota.
    // LINA_APP_TOKEN may hold more than one token, comma separated, so a build that
    // shipped with an older value keeps working while a new one rolls out.
    // Chat requests without any token are allowed until LINA_GRACE_UNTIL, so an older
    // APK he already has installed does not hit a wall mid-install. /tts always needs it.
    const tokens = (env.LINA_APP_TOKEN || "")
      .split(",")
      .map((t) => t.trim())
      .filter(Boolean);
    if (tokens.length > 0) {
      const provided = (request.headers.get("x-lina-key") || "").trim();
      const known = tokens.includes(provided);
      const graceUntil = env.LINA_GRACE_UNTIL ? Date.parse(env.LINA_GRACE_UNTIL) : 0;
      const inGrace = url.pathname === "/chat" && Date.now() < graceUntil;
      if (!known && !inGrace) {
        if (ctx && url.pathname !== "/status") {
          ctx.waitUntil(noteCaller(env, provided ? "old-token" : "no-token", url.pathname));
        }
        return cors(json({ error: "unauthorized" }, 401));
      }
      if (ctx && url.pathname !== "/status") {
        ctx.waitUntil(noteCaller(env, known ? "new-token" : "grace-no-token", url.pathname));
      }
    }

    if (request.method === "POST" && url.pathname === "/tts") {
      return handleEgyptianTts(request, env);
    }

    if (request.method !== "POST" || url.pathname !== "/chat") {
      return cors(json({ error: "not_found" }, 404));
    }

    if (!env.GEMINI_API_KEY) {
      return cors(json({ error: "missing_key" }, 500));
    }

    let body;
    try {
      body = await request.json();
    } catch (e) {
      return cors(json({ error: "bad_json" }, 400));
    }

    const lang = body && body.lang === "en" ? "en" : "ar";
    const incoming = Array.isArray(body && body.messages) ? body.messages : [];
    const contents = incoming
      .filter((m) => m && typeof m.text === "string" && m.text.trim())
      .slice(-14)
      .map((m) => ({
        role: m.role === "lina" ? "model" : "user",
        parts: [{ text: m.text.slice(0, 4000) }]
      }));

    // A conversation cannot start with the model speaking, and old replies are the
    // main thing that drags the tone back to formal Arabic.
    while (contents.length > 0 && contents[0].role === "model") contents.shift();

    // Put the style reminder as the last thing read before answering.
    if (contents.length > 0 && contents[contents.length - 1].role === "user") {
      contents.splice(contents.length - 1, 0, {
        role: "user",
        parts: [{ text: lang === "en" ? STYLE_REMINDER_EN : STYLE_REMINDER_AR }]
      });
    }

    if (contents.length === 0) {
      return cors(json({ error: "empty_messages" }, 400));
    }

    const model = env.GEMINI_MODEL || DEFAULT_MODEL;
    const endpoint =
      "https://generativelanguage.googleapis.com/v1beta/models/" +
      encodeURIComponent(model) +
      ":generateContent";

    const controller = new AbortController();
    const timer = setTimeout(() => controller.abort(), 25000);

    try {
      const res = await fetch(endpoint, {
        method: "POST",
        headers: {
          "content-type": "application/json",
          "x-goog-api-key": env.GEMINI_API_KEY
        },
        body: JSON.stringify({
          systemInstruction: { parts: [{ text: lang === "en" ? SYSTEM_EN : SYSTEM_AR }] },
          contents,
          generationConfig: {
            temperature: 0.7,
            topP: 0.95,
            maxOutputTokens: 4096
          }
        }),
        signal: controller.signal
      });

      if (!res.ok) {
        const detail = await res.text();
        return cors(json({ error: "upstream", status: res.status, detail: detail.slice(0, 1200) }, 502));
      }

      const data = await res.json();
      const candidate = data && data.candidates && data.candidates[0];
      const parts = (candidate && candidate.content && candidate.content.parts) || [];
      const reply = parts.map((p) => p.text || "").join("").trim();

      if (!reply) {
        return cors(json({ error: "empty_reply" }, 502));
      }

      return cors(json({ reply }));
    } catch (e) {
      return cors(json({ error: "timeout_or_network" }, 504));
    } finally {
      clearTimeout(timer);
    }
  }
};
