package com.lina.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val LinaPurple = Color(0xFF6C4CE0)
private val LinaInk = Color(0xFF221B3A)
private val LinaMuted = Color(0xFF7A7390)
private val LinaCanvas = Color(0xFFF6F4FB)

private val LinaColors = lightColorScheme(
    primary = LinaPurple,
    onPrimary = Color.White,
    surface = Color.White,
    onSurface = LinaInk,
    background = LinaCanvas,
    onBackground = LinaInk
)

data class ChatMessage(val text: String, val fromLina: Boolean)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = LinaColors) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    ChatScreen()
                }
            }
        }
    }
}

@Composable
private fun ChatScreen() {
    val messages = remember {
        mutableStateListOf(
            ChatMessage(
                "أهلاً يا هاني، أنا لينا. مساعدتك الشخصية على الموبايل. اكتب أي حاجة وأنا هرد عليك.",
                true
            )
        )
    }
    var input by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    val onSend: () -> Unit = {
        val text = input.trim()
        if (text.isNotEmpty()) {
            messages.add(ChatMessage(text, false))
            input = ""
            messages.add(
                ChatMessage(
                    "وصلتني رسالتك. أنا لسه في أول مراحلي: الردود الذكية والصوت والأفاتار جايين في الخطوات الجاية.",
                    true
                )
            )
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(LinaCanvas)
            .imePadding()
    ) {
        Header()
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(messages) { message ->
                MessageBubble(message)
            }
        }
        InputBar(value = input, onValueChange = { input = it }, onSend = onSend)
    }
}

@Composable
private fun Header() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.White)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .background(LinaPurple, RoundedCornerShape(22.dp)),
            contentAlignment = Alignment.Center
        ) {
            Text(text = "ل", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        }
        Column {
            Text(text = "لينا", color = LinaInk, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Text(text = "مساعدتك الشخصية", color = LinaMuted, fontSize = 13.sp)
        }
    }
}

@Composable
private fun MessageBubble(message: ChatMessage) {
    val bubbleColor = if (message.fromLina) Color.White else LinaPurple
    val textColor = if (message.fromLina) LinaInk else Color.White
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
            shadowElevation = 1.dp,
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
private fun InputBar(value: String, onValueChange: (String) -> Unit, onSend: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.White)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.weight(1f),
            placeholder = { Text(text = "اكتب رسالتك") },
            maxLines = 4,
            shape = RoundedCornerShape(24.dp)
        )
        Button(
            onClick = onSend,
            enabled = value.isNotBlank(),
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier.size(width = 96.dp, height = 52.dp)
        ) {
            Text(text = "إرسال")
        }
    }
}
