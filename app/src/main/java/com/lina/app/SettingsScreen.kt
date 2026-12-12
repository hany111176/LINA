package com.lina.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun SettingsScreen(
    language: String,
    onSetLanguage: (String) -> Unit,
    onClearConversation: () -> Unit,
    onBack: () -> Unit
) {
    val text = uiText(language)
    var cleared by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(LinaCanvas)
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Start
        ) {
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
            LanguageButton(
                label = text.arabic,
                selected = language == "ar",
                onClick = { onSetLanguage("ar") }
            )
            LanguageButton(
                label = text.english,
                selected = language == "en",
                onClick = { onSetLanguage("en") }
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
            text = text.memoryCleared.takeIf { cleared } ?: "",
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
            modifier = Modifier.padding(top = 32.dp)
        )
    }
}

@Composable
private fun LanguageButton(label: String, selected: Boolean, onClick: () -> Unit) {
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
