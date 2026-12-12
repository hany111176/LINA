package com.lina.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.viewmodel.compose.viewModel

private val LinaColors = lightColorScheme(
    primary = LinaPurple,
    onPrimary = Color.White,
    surface = Color.White,
    onSurface = LinaInk,
    background = LinaCanvas,
    onBackground = LinaInk
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = LinaColors) {
                LinaApp()
            }
        }
    }
}

@Composable
private fun LinaApp(viewModel: ChatViewModel = viewModel()) {
    val state by viewModel.state.collectAsState()
    var showSettings by remember { mutableStateOf(false) }

    CompositionLocalProvider(
        LocalLayoutDirection provides if (state.language == "en") LayoutDirection.Ltr else LayoutDirection.Rtl
    ) {
        if (showSettings) {
            SettingsScreen(
                state = state,
                onSetLanguage = viewModel::setLanguage,
                onSetHandsFree = viewModel::setHandsFree,
                onSelectVoice = viewModel::selectVoice,
                onSampleVoice = viewModel::sampleVoice,
                onSamplePhoneVoice = viewModel::samplePhoneVoice,
                onSampleCloudVoice = viewModel::sampleCloudVoice,
                onSetVoiceMode = viewModel::setVoiceMode,
                onClearConversation = viewModel::clearConversation,
                onBack = { showSettings = false }
            )
        } else {
            ChatScreen(
                state = state,
                onInputChange = viewModel::onInputChange,
                onSend = viewModel::send,
                onOpenSettings = { showSettings = true },
                onStartListening = viewModel::startListening,
                onStopListening = viewModel::stopListening,
                onStopSpeaking = viewModel::stopSpeaking,
                onDismissNotice = viewModel::dismissNotice,
                onVoicePermissionMissing = { viewModel.reportVoiceError(VoiceErrorKind.PERMISSION) }
            )
        }
    }
}
