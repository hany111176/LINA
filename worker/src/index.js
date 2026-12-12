// LINA chat relay.
// Holds the Gemini API key as a Worker secret (GEMINI_API_KEY).
// The Android app calls POST /chat with { lang, messages } and gets { reply }.

const DEFAULT_MODEL = "gemini-3.5-flash-lite";

const SYSTEM_AR = [
  "انتِ لينا، مساعدة شخصية مصرية بتتكلم مع هاني.",
  "اتكلمي بالمصري العامي الطبيعي، دافي وقريب، زي صاحبة بتحب تساعد.",
  "ردودك قصيرة ومسموعة زي الكلام: جملة أو جملتين، من غير قوايم ولا ماركداون.",
  "مفيش مقدمات ولا اعتذار زيادة. لو السؤال محتاج تفصيل، ادّي التفصيل في أقصر شكل.",
  "لو مش عارفة حاجة، قولي كده بصراحة من غير لف.",
  "ماتقوليش انك نموذج لغوي ولا تشرحي ازاي بتشتغلي."
].join(" ");

const SYSTEM_EN = [
  "You are LINA, a warm personal assistant talking with Hany.",
  "Answer in short spoken-style sentences, one or two lines, no lists and no markdown.",
  "Be natural and friendly, skip long preambles and disclaimers.",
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
  headers.set("access-control-allow-headers", "content-type");
  return new Response(response.body, { status: response.status, headers });
}

export default {
  async fetch(request, env) {
    const url = new URL(request.url);

    if (request.method === "OPTIONS") {
      return cors(new Response(null, { status: 204 }));
    }

    if (request.method === "GET") {
      return cors(json({ ok: true, service: "lina-api" }));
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
      .slice(-20)
      .map((m) => ({
        role: m.role === "lina" ? "model" : "user",
        parts: [{ text: m.text.slice(0, 4000) }]
      }));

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
            temperature: 0.9,
            topP: 0.95,
            maxOutputTokens: 500
          }
        }),
        signal: controller.signal
      });

      if (!res.ok) {
        const detail = await res.text();
        return cors(json({ error: "upstream", status: res.status, detail: detail.slice(0, 300) }, 502));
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
