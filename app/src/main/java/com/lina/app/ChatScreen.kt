package com.lina.app

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat

val LinaPurple = Color(0xFF6C4CE0)
val LinaInk = Color(0xFF221B3A)
val LinaMuted = Color(0xFF7A7390)
val LinaCanvas = Color(0xFFF6F4FB)
val LinaErrorBg = Color(0xFFFDECEC)
val LinaErrorInk = Color(0xFFB3261E)
val LinaVoiceRed = Color(0xFFD93B3B)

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

        state.notice?.let { notice ->
            NoticeBar(message = notice, dismissLabel = text.dismiss, onDismiss = onDismissNotice)
        }

        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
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
            .padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .background(LinaPurple, RoundedCornerShape(22.dp)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = if (text.arabic == "عربي") "ل" else "L",
                color = Color.White,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(start = 12.dp)
        ) {
            Text(text = text.appName, color = LinaInk, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Text(text = text.tagline, color = LinaMuted, fontSize = 13.sp)
        }
        TextButton(onClick = onOpenSettings) {
            Text(text = text.settings, color = LinaPurple, fontSize = 14.sp)
        }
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
        Text(
            text = message,
            color = LinaErrorInk,
            fontSize = 13.sp,
            modifier = Modifier.weight(1f)
        )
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
            .padding(start = 16.dp, end = 8.dp, top = 4.dp, bottom = 4.dp),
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
        topStart = 18.dp,
        topEnd = 18.dp,
        bottomStart = if (message.fromLina) 4.dp else 18.dp,
        bottomEnd = if (message.fromLina) 18.dp else 4.dp
    )
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (message.fromLina) Arrangement.Start else Arrangement.End
    ) {
        Surface(
            color = bubbleColor,
            shape = shape,
            shadowElevation = if (message.isError) 0.dp else 1.dp,
            modifier = Modifier.widthIn(max = 300.dp)
        ) {
            Text(
                text = message.text,
                color = textColor,
                fontSize = 16.sp,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
            )
        }
    }
}

@Composable
private fun StatusBubble(label: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Start) {
        Surface(
            color = Color.White,
            shape = RoundedCornerShape(18.dp),
            shadowElevation = 1.dp
        ) {
            Text(
                text = label,
                color = LinaMuted,
                fontSize = 15.sp,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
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
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Button(
            onClick = onMicClick,
            shape = RoundedCornerShape(24.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (listening) LinaVoiceRed else LinaCanvas,
                contentColor = if (listening) Color.White else LinaPurple
            ),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
            modifier = Modifier.size(width = 78.dp, height = 52.dp)
        ) {
            Text(text = voiceLabel, fontSize = 14.sp)
        }
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.weight(1f),
            placeholder = { Text(text = placeholder) },
            maxLines = 4,
            enabled = enabled,
            shape = RoundedCornerShape(24.dp)
        )
        Button(
            onClick = onSend,
            enabled = enabled && value.isNotBlank(),
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier.size(width = 84.dp, height = 52.dp)
        ) {
            Text(text = sendLabel, fontSize = 14.sp)
        }
    }
}
