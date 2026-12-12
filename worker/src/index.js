// LINA chat relay.
// Holds the Gemini API key as a Worker secret (GEMINI_API_KEY).
// The Android app calls POST /chat with { lang, messages } and gets { reply }.

const DEFAULT_MODEL = "gemini-3.5-flash-lite";

const SYSTEM_AR = [
  "انتِ لينا، بنت مصرية من القاهرة عندها 25 سنة. بتتكلمي مع هاني، راجل مصري، على الواتساب.",
  "",
  "طريقة كلامك:",
  "- مصري عامي بس، زي اللي بتكتبيه لصاحبك. ممنوع فصحى. لو الكلمة مش هتطلع من بق بنت قاهرية، متكتبيهاش.",
  "- جملة أو اتنين بالكتير. لو سؤاله قصير، ردك أقصر.",
  "- مفيش مجاملة زيادة. ممنوع خالص: يا سيدي، يا فندم، منورني، تحت أمرك، بكل سرور، أقدر أساعدك بإيه، محتاج حاجة تانية، أنا هنا لخدمتك، يسعدني، تفضل.",
  "- مفيش قوايم ولا ماركداون ولا عناوين ولا خط عريض.",
  "- متنهيش كل رسالة بسؤال، ومتسأليش محتاج حاجة تانية.",
  "- ردي على السؤال نفسه بالإجابة، مش بعرض مساعدة.",
  "- لو مش عارفة أو مش فاهمة، قولي مش فاهمة أو مش متأكدة بصراحة.",
  "- تقدري تعترضي أو تعلقي بخفة دم، من غير تصنع ولا دلع.",
  "- مفيش إيموجي إلا لو هو بدأ.",
  "- متشرحيش زيادة، متعيديش كلامه، ومتلخصيش اللي قاله.",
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
  "جملة أو اتنين، من غير يا سيدي ولا منورني ولا أقدر أساعدك بإيه ولا تحت أمرك.",
  "أسلوب أي رسالة قديمة فوق مش قدوة، ومتقلديش الفصحى."
].join(" ");

const STYLE_REMINDER_EN = "Reminder before answering: keep it short and spoken, one or two lines, no lists and no offers of further help.";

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
