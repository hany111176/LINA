package com.lina.app

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat

val LinaPurple = Color(0xFF176B87)
val LinaInk = Color(0xFF183247)
val LinaMuted = Color(0xFF66808F)
val LinaCanvas = Color(0xFFF3F7FA)
val LinaErrorBg = Color(0xFFFDECEC)
val LinaErrorInk = Color(0xFFB3261E)
val LinaVoiceRed = Color(0xFFD93B3B)
private val LinaNavy = Color(0xFF102D42)
private val LinaTeal = Color(0xFF25A6A0)
private val LinaPale = Color(0xFFE8F4F5)

@Composable
fun ChatScreen(
    state: ChatUiState,
    onInputChange: (String) -> Unit,
    onSend: () -> Unit,
    onOpenSettings: () -> Unit,
    onStartListening: () -> Unit,
    onStopListening: () -> Unit,
    onStopSpeaking: () -> Unit,
    onDismissNotice: () -> Unit,
    onVoicePermissionMissing: () -> Unit
) {
    val text = uiText(state.language)
    val listState = rememberLazyListState()
    val context = LocalContext.current
    val isArabic = state.language != "en"

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) onStartListening() else onVoicePermissionMissing()
    }

    val onMicClick: () -> Unit = {
        if (state.listening) {
            onStopListening()
        } else {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
            if (granted) onStartListening() else permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    LaunchedEffect(state.messages.size, state.sending, state.listening) {
        val count = state.messages.size + if (state.sending || state.listening) 1 else 0
        if (count > 0) listState.animateScrollToItem(count - 1)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(LinaCanvas)
            .imePadding()
    ) {
        Header(text = text, onOpenSettings = onOpenSettings)

        if (state.messages.size <= 1 && !state.sending) {
            WelcomePanel(
                isArabic = isArabic,
                onPrompt = onInputChange
            )
        }

        state.notice?.let { notice ->
            NoticeBar(message = notice, dismissLabel = text.dismiss, onDismiss = onDismissNotice)
        }

        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(state.messages) { message ->
                MessageBubble(message)
            }
            if (state.sending) {
                item { StatusBubble(text.thinking + "…") }
            } else if (state.listening) {
                item { StatusBubble(text.voiceListening + "…") }
            }
        }

        if (state.speaking) {
            SpeakingBar(label = text.speakingLabel, stopLabel = text.stopSpeaking, onStop = onStopSpeaking)
        }

        InputBar(
            value = state.input,
            placeholder = text.placeholder,
            sendLabel = text.send,
            voiceLabel = if (state.listening) text.voiceStop else text.voiceStart,
            listening = state.listening,
            enabled = !state.sending,
            onValueChange = onInputChange,
            onSend = onSend,
            onMicClick = onMicClick
        )
    }
}

@Composable
private fun Header(text: UiText, onOpenSettings: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.White)
            .padding(horizontal = 18.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .background(
                    Brush.linearGradient(listOf(LinaTeal, LinaPurple, LinaNavy)),
                    CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = if (text.arabic == "عربي") "ل" else "L",
                color = Color.White,
                fontSize = 23.sp,
                fontWeight = FontWeight.Bold
            )
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(start = 12.dp)
        ) {
            Text(text = text.appName, color = LinaNavy, fontSize = 21.sp, fontWeight = FontWeight.ExtraBold)
            Text(
                text = if (text.arabic == "عربي") "مساعدتك الذكية" else "Your intelligent companion",
                color = LinaMuted,
                fontSize = 12.sp
            )
        }
        Surface(
            color = LinaPale,
            shape = RoundedCornerShape(50)
        ) {
            TextButton(onClick = onOpenSettings, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)) {
                Text(text = text.settings, color = LinaPurple, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun WelcomePanel(isArabic: Boolean, onPrompt: (String) -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .background(
                Brush.linearGradient(listOf(LinaNavy, Color(0xFF15566A), LinaPurple)),
                RoundedCornerShape(26.dp)
            )
            .padding(18.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(58.dp)
                    .background(Color.White.copy(alpha = 0.13f), CircleShape)
                    .border(1.dp, Color.White.copy(alpha = 0.28f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text("ل", color = Color.White, fontSize = 31.sp, fontWeight = FontWeight.Bold)
            }
            Column(modifier = Modifier.padding(start = 13.dp)) {
                Text(
                    text = if (isArabic) "أهلاً، أنا لينا" else "Hello, I'm LINA",
                    color = Color.White,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (isArabic) "مساحتك الذكية… ابدأ من هنا" else "Your intelligent space starts here",
                    color = Color.White.copy(alpha = 0.78f),
                    fontSize = 12.sp
                )
            }
        }
        Spacer(Modifier.height(17.dp))
        Text(
            text = if (isArabic) "أقدر أساعدك في إيه النهارده؟" else "What can I help you with today?",
            color = Color.White,
            fontSize = 17.sp,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PromptChip(
                label = if (isArabic) "💡 أفكار جديدة" else "💡 Ideas",
                onClick = { onPrompt(if (isArabic) "ساعديني بأفكار جديدة ومبتكرة." else "Help me explore fresh ideas.") }
            )
            PromptChip(
                label = if (isArabic) "✍️ كتابة" else "✍️ Writing",
                onClick = { onPrompt(if (isArabic) "ساعديني أكتب نص احترافي." else "Help me write something professionally.") }
            )
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PromptChip(
                label = if (isArabic) "📚 تعلّم" else "📚 Learn",
                onClick = { onPrompt(if (isArabic) "اشرحي لي موضوعاً جديداً بطريقة بسيطة." else "Teach me something new in a simple way.") }
            )
            PromptChip(
                label = if (isArabic) "🧭 تنظيم" else "🧭 Planning",
                onClick = { onPrompt(if (isArabic) "ساعديني أنظم أفكاري وخطواتي." else "Help me organize my ideas and next steps.") }
            )
        }
    }
}

@Composable
private fun PromptChip(label: String, onClick: () -> Unit) {
    Surface(
        color = Color.White.copy(alpha = 0.13f),
        shape = RoundedCornerShape(30.dp),
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            color = Color.White,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
        )
    }
}

@Composable
private fun NoticeBar(message: String, dismissLabel: String, onDismiss: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(LinaErrorBg)
            .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(message, color = LinaErrorInk, fontSize = 13.sp, modifier = Modifier.weight(1f))
        TextButton(onClick = onDismiss) {
            Text(text = dismissLabel, color = LinaErrorInk, fontSize = 13.sp)
        }
    }
}

@Composable
private fun SpeakingBar(label: String, stopLabel: String, onStop: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.White)
            .padding(horizontal = 16.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label + "…", color = LinaMuted, fontSize = 13.sp, modifier = Modifier.weight(1f))
        TextButton(onClick = onStop) {
            Text(text = stopLabel, color = LinaVoiceRed, fontSize = 13.sp)
        }
    }
}

@Composable
private fun MessageBubble(message: ChatMessage) {
    val bubbleColor = when {
        message.isError -> LinaErrorBg
        message.fromLina -> Color.White
        else -> LinaPurple
    }
    val textColor = when {
        message.isError -> LinaErrorInk
        message.fromLina -> LinaInk
        else -> Color.White
    }
    val shape = RoundedCornerShape(
        topStart = 20.dp,
        topEnd = 20.dp,
        bottomStart = if (message.fromLina) 6.dp else 20.dp,
        bottomEnd = if (message.fromLina) 20.dp else 6.dp
    )
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (message.fromLina) Arrangement.Start else Arrangement.End
    ) {
        Surface(
            color = bubbleColor,
            shape = shape,
            shadowElevation = if (message.isError) 0.dp else 2.dp,
            modifier = Modifier.widthIn(max = 310.dp)
        ) {
            Text(
                text = message.text,
                color = textColor,
                fontSize = 15.sp,
                lineHeight = 23.sp,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
            )
        }
    }
}

@Composable
private fun StatusBubble(label: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Start) {
        Surface(color = Color.White, shape = RoundedCornerShape(20.dp), shadowElevation = 1.dp) {
            Text(
                text = label,
                color = LinaMuted,
                fontSize = 14.sp,
                modifier = Modifier.padding(horizontal = 15.dp, vertical = 10.dp)
            )
        }
    }
}

@Composable
private fun InputBar(
    value: String,
    placeholder: String,
    sendLabel: String,
    voiceLabel: String,
    listening: Boolean,
    enabled: Boolean,
    onValueChange: (String) -> Unit,
    onSend: () -> Unit,
    onMicClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.White)
            .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Button(
            onClick = onMicClick,
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(
                containerColor = if (listening) LinaVoiceRed else LinaPale,
                contentColor = if (listening) Color.White else LinaPurple
            ),
            contentPadding = PaddingValues(0.dp),
            modifier = Modifier.size(52.dp)
        ) {
            Text(text = if (listening) "■" else "●", fontSize = 17.sp)
        }
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.weight(1f),
            placeholder = { Text(text = placeholder, fontSize = 13.sp) },
            maxLines = 3,
            enabled = enabled,
            shape = RoundedCornerShape(22.dp)
        )
        Button(
            onClick = onSend,
            enabled = enabled && value.isNotBlank(),
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(containerColor = LinaPurple),
            contentPadding = PaddingValues(0.dp),
            modifier = Modifier.size(52.dp)
        ) {
            Text(text = if (sendLabel == "إرسال") "➤" else "➤", fontSize = 20.sp, color = Color.White)
        }
    }
}
