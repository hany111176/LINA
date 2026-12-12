package com.lina.app

data class UiText(
    val appName: String,
    val tagline: String,
    val placeholder: String,
    val send: String,
    val settings: String,
    val thinking: String,
    val greeting: String,
    val back: String,
    val languageTitle: String,
    val languageHint: String,
    val arabic: String,
    val english: String,
    val memoryTitle: String,
    val clearMemory: String,
    val memoryCleared: String,
    val errorNetwork: String,
    val errorServer: String,
    val errorTimeout: String,
    val errorEmpty: String,
    val about: String
)

fun uiText(language: String): UiText = if (language == "en") {
    UiText(
        appName = "LINA",
        tagline = "Your personal assistant",
        placeholder = "Type your message",
        send = "Send",
        settings = "Settings",
        thinking = "LINA is typing",
        greeting = "Hi Hany, I'm LINA. Your personal assistant. Say anything and I'll answer.",
        back = "Back",
        languageTitle = "Language",
        languageHint = "The language LINA answers in.",
        arabic = "Arabic",
        english = "English",
        memoryTitle = "Memory",
        clearMemory = "Clear conversation",
        memoryCleared = "Conversation cleared",
        errorNetwork = "I can't reach the internet right now. Check your connection and try again.",
        errorServer = "The server isn't answering properly. Try again in a moment.",
        errorTimeout = "The answer took too long. Try again.",
        errorEmpty = "I didn't get an answer that time. Try again.",
        about = "LINA 0.2.0 - conversation with Gemini through a private server. No API key is stored in the app."
    )
} else {
    UiText(
        appName = "لينا",
        tagline = "مساعدتك الشخصية",
        placeholder = "اكتب رسالتك",
        send = "إرسال",
        settings = "إعدادات",
        thinking = "لينا بتكتب",
        greeting = "أهلاً يا هاني، أنا لينا. مساعدتك الشخصية. اكتب أي حاجة وأنا هرد عليك.",
        back = "رجوع",
        languageTitle = "اللغة",
        languageHint = "اللغة اللي لينا بترد بيها.",
        arabic = "عربي",
        english = "English",
        memoryTitle = "الذاكرة",
        clearMemory = "امسح المحادثة",
        memoryCleared = "المحادثة اتمسحت",
        errorNetwork = "مش قادرة أوصل للإنترنت دلوقتي. اتأكد من الاتصال وجرب تاني.",
        errorServer = "السيرفر مش بيرد صح. جرب تاني بعد لحظة.",
        errorTimeout = "الرد اتأخر أوي. جرب تاني.",
        errorEmpty = "ماجاليش رد المرة دي. جرب تاني.",
        about = "لينا 0.2.0 - محادثة مع Gemini عن طريق سيرفر خاص. مفيش أي مفتاح API متخزن في التطبيق."
    )
}
