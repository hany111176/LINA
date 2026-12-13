package com.lina.app

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun SettingsScreen(
    state: ChatUiState,
    onSetLanguage: (String) -> Unit,
    onSetHandsFree: (Boolean) -> Unit,
    onSelectVoice: (String) -> Unit,
    onSampleVoice: (String) -> Unit,
    onSamplePhoneVoice: () -> Unit,
    onSampleCloudVoice: () -> Unit,
    onSetVoiceMode: (String) -> Unit,
    onClearConversation: () -> Unit,
    onBack: () -> Unit
) {
    val language = state.language
    val text = uiText(language)
    val context = LocalContext.current
    var cleared by remember { mutableStateOf(false) }
    var showVoices by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(LinaCanvas)
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Start) {
            TextButton(onClick = onBack) {
                Text(text = text.back, color = LinaPurple, fontSize = 15.sp)
            }
        }

        Text(
            text = text.settings,
            color = LinaInk,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
        )

        Text(
            text = text.languageTitle,
            color = LinaInk,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(top = 20.dp)
        )
        Text(
            text = text.languageHint,
            color = LinaMuted,
            fontSize = 13.sp,
            modifier = Modifier.padding(top = 4.dp, bottom = 10.dp)
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ChoiceButton(label = text.arabic, selected = language == "ar") { onSetLanguage("ar") }
            ChoiceButton(label = text.english, selected = language == "en") { onSetLanguage("en") }
        }

        Text(
            text = text.voiceTitle,
            color = LinaInk,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(top = 28.dp)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = text.handsFreeTitle, color = LinaInk, fontSize = 15.sp)
                Text(text = text.handsFreeHint, color = LinaMuted, fontSize = 12.sp)
            }
            Switch(checked = state.handsFree, onCheckedChange = onSetHandsFree)
        }

        Text(
            text = if (language == "ar") "طريقة تشغيل الصوت" else "Voice mode",
            color = LinaInk,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(top = 14.dp, bottom = 8.dp)
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            ChoiceButton(
                label = if (language == "ar") "تلقائي" else "Automatic",
                selected = state.voiceMode == ChatStore.VOICE_MODE_AUTO
            ) { onSetVoiceMode(ChatStore.VOICE_MODE_AUTO) }
            ChoiceButton(
                label = if (language == "ar") "Gemini" else "Gemini",
                selected = state.voiceMode == ChatStore.VOICE_MODE_CLOUD
            ) { onSetVoiceMode(ChatStore.VOICE_MODE_CLOUD) }
            ChoiceButton(
                label = if (language == "ar") "أندرويد" else "Android",
                selected = state.voiceMode == ChatStore.VOICE_MODE_PHONE
            ) { onSetVoiceMode(ChatStore.VOICE_MODE_PHONE) }
        }
        Text(
            text = if (language == "ar")
                "التلقائي يستخدم صوت Gemini عند توفر الإنترنت، ويرجع لصوت أندرويد عند عدم الاتصال أو تعذر الخدمة."
            else
                "Automatic uses Gemini when online and falls back to Android when offline or unavailable.",
            color = LinaMuted,
            fontSize = 12.sp,
            modifier = Modifier.padding(top = 6.dp, bottom = 2.dp)
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.White, RoundedCornerShape(16.dp))
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (language == "ar") "صوت لينا الأساسي" else "LINA's default voice",
                    color = LinaInk,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (language == "ar") "Despina · صوت أنثوي ناعم · لهجة مصرية" else "Despina · soft female voice · Egyptian Arabic",
                    color = LinaMuted,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(top = 3.dp)
                )
            }
            Button(
                onClick = onSampleCloudVoice,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = LinaPurple)
            ) {
                Text(text = if (language == "ar") "اسمع لينا" else "Hear LINA")
            }
        }
        if (state.ttsReady) {
            TextButton(onClick = onSamplePhoneVoice) {
                Text(text = text.voiceSamplePhone, color = LinaInk, fontSize = 13.sp)
            }
        }

        if (state.voices.isEmpty()) {
            Text(
                text = text.voiceNoEgyptianShort,
                color = LinaMuted,
                fontSize = 12.sp,
                modifier = Modifier.padding(top = 2.dp)
            )
        } else {
            Text(
                text = text.voiceCurrent + ": " + (state.currentVoice ?: "-"),
                color = LinaMuted,
                fontSize = 12.sp,
                modifier = Modifier.padding(top = 2.dp)
            )
            TextButton(onClick = { showVoices = !showVoices }) {
                Text(text = text.voicePick, color = LinaPurple, fontSize = 14.sp)
            }
            if (showVoices) {
                state.voices.forEach { voice ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = voice.localeLabel + "  (" + voice.name + ")",
                                color = if (voice.name == state.currentVoice) LinaPurple else LinaInk,
                                fontSize = 13.sp,
                                fontWeight = if (voice.name == state.currentVoice) FontWeight.Bold else FontWeight.Normal
                            )
                            if (voice.needsNetwork) {
                                Text(text = text.voiceNeedsNetwork, color = LinaMuted, fontSize = 11.sp)
                            }
                        }
                        TextButton(onClick = { onSampleVoice(voice.name) }) {
                            Text(text = text.voiceSample, color = LinaPurple, fontSize = 13.sp)
                        }
                        if (voice.name != state.currentVoice) {
                            TextButton(onClick = { onSelectVoice(voice.name) }) {
                                Text(text = text.voiceUse, color = LinaInk, fontSize = 13.sp)
                            }
                        }
                    }
                }
            }
        }

        if (!state.recognitionReady) {
            Text(
                text = text.voiceNoRecognizer,
                color = LinaErrorInk,
                fontSize = 13.sp,
                modifier = Modifier.padding(top = 10.dp)
            )
        }

        Text(
            text = text.memoryTitle,
            color = LinaInk,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(top = 28.dp)
        )
        Text(
            text = if (cleared) text.memoryCleared else "",
            color = LinaMuted,
            fontSize = 13.sp,
            modifier = Modifier.padding(top = 4.dp)
        )
        Button(
            onClick = {
                onClearConversation()
                cleared = true
            },
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = LinaErrorInk),
            modifier = Modifier.padding(top = 10.dp)
        ) {
            Text(text = text.clearMemory)
        }

        Text(
            text = text.about,
            color = LinaMuted,
            fontSize = 12.sp,
            modifier = Modifier.padding(top = 32.dp, bottom = 24.dp)
        )
    }
}

@Composable
private fun ChoiceButton(label: String, selected: Boolean, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (selected) LinaPurple else Color.White,
            contentColor = if (selected) Color.White else LinaInk
        )
    ) {
        Text(text = label)
    }
}
