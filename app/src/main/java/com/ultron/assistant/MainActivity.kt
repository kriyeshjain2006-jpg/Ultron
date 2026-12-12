package com.ultron.assistant

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import java.util.Locale

private val Cyan = Color(0xFF35E7FF)
private val Dark = Color(0xFF050912)

class MainActivity : ComponentActivity() {
    private var speechCallback: ((String) -> Unit)? = null
    private var tts: TextToSpeech? = null
    private var ttsReady = false

    private val speechPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) launchSpeechRecognition()
        else Toast.makeText(this, "Microphone permission is required for voice input.", Toast.LENGTH_SHORT).show()
    }

    private val speechLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val spoken = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
        if (spoken != null) {
            if (spoken.contains("ULTRON STOP", ignoreCase = true)) stopSpeaking()
            else speechCallback?.invoke(spoken)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        tts = TextToSpeech(this) { status ->
            ttsReady = status == TextToSpeech.SUCCESS
            if (ttsReady) tts?.language = Locale.getDefault()
        }
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(primary = Cyan, background = Dark, surface = Color(0xFF101B2B))) {
                StudentUltronScreen(
                    onListen = { callback ->
                        speechCallback = { spoken ->
                            if (spoken.contains("ULTRON STOP", ignoreCase = true)) callback("ULTRON STOP")
                            else callback(spoken)
                        }
                        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                            launchSpeechRecognition()
                        } else {
                            speechPermission.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    },
                    onSpeak = { speak(it) },
                    onStopSpeaking = { stopSpeaking() }
                )
            }
        }
    }

    private fun launchSpeechRecognition() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak to ULTRON")
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, Locale.getDefault().toLanguageTag())
        }
        try {
            speechLauncher.launch(intent)
        } catch (_: Exception) {
            Toast.makeText(this, "Speech recognition is unavailable on this device.", Toast.LENGTH_SHORT).show()
        }
    }

    private fun speak(text: String) {
        if (!ttsReady) return
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "ultron-response")
    }

    private fun stopSpeaking() {
        tts?.stop()
    }

    override fun onDestroy() {
        stopSpeaking()
        tts?.shutdown()
        tts = null
        super.onDestroy()
    }
}

@Composable
private fun StudentUltronScreen(
    onListen: ((String) -> Unit) -> Unit,
    onSpeak: (String) -> Unit,
    onStopSpeaking: () -> Unit,
    vm: AssistantViewModel = viewModel()
) {
    val messages by vm.messages.collectAsState()
    val busy by vm.busy.collectAsState()
    val provider by vm.provider.collectAsState()
    val config by vm.config.collectAsState()
    var input by remember { mutableStateOf("") }
    var settings by remember { mutableStateOf(false) }
    var url by remember(config) { mutableStateOf(config?.baseUrl.orEmpty()) }
    var token by remember(config) { mutableStateOf(config?.appToken.orEmpty()) }
    var error by remember { mutableStateOf<String?>(null) }
    var confirmClearMemory by remember { mutableStateOf(false) }
    var lastSpokenCount by remember { mutableIntStateOf(messages.size) }

    LaunchedEffect(messages.size) {
        if (messages.size > lastSpokenCount) {
            val latest = messages.lastOrNull()
            if (latest != null && !latest.fromUser && !latest.text.startsWith("AI connection failed:")) onSpeak(latest.text)
            lastSpokenCount = messages.size
        }
    }

    Column(Modifier.fillMaxSize().background(Dark).padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("ULTRON", color = Cyan, fontSize = 27.sp)
                Text("PERSONAL AI • VOICE ENABLED", color = Color.LightGray, fontSize = 10.sp)
            }
            IconButton(onClick = { vm.stop(); onStopSpeaking() }) { Icon(Icons.Default.Stop, "Stop ULTRON", tint = Color(0xFFFF9090)) }
            IconButton(onClick = { settings = true }) { Icon(Icons.Default.Settings, "Settings", tint = Cyan) }
        }
        Spacer(Modifier.height(12.dp))
        Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF0C2031))) {
            Column(Modifier.padding(14.dp)) {
                Text("ULTRON WORKSPACE", color = Cyan)
                Text("Ask questions • Use voice input • Choose your AI provider", color = Color.White, fontSize = 12.sp)
                Text("Selected AI: $provider", color = Color.LightGray, fontSize = 11.sp)
                Text("Voice recognition runs only when you tap the microphone.", color = Color.LightGray, fontSize = 10.sp)
            }
        }
        Spacer(Modifier.height(12.dp))
        LazyColumn(Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(messages) { message ->
                Card(colors = CardDefaults.cardColors(containerColor = if (message.fromUser) Color(0xFF12324A) else Color(0xFF101B2B))) {
                    Column(Modifier.padding(12.dp)) {
                        Text(if (message.fromUser) "YOU" else "ULTRON", color = Cyan, fontSize = 9.sp)
                        Text(message.text, color = Color.White, fontSize = 14.sp)
                    }
                }
            }
            if (busy) item { LinearProgressIndicator(Modifier.fillMaxWidth(), color = Cyan) }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(value = input, onValueChange = { input = it }, modifier = Modifier.weight(1f), placeholder = { Text("Ask ULTRON…") }, maxLines = 3)
            IconButton(onClick = {
                onListen {
                    if (it.contains("ULTRON STOP", ignoreCase = true)) {
                        vm.stop()
                        onStopSpeaking()
                        input = ""
                    } else input = it
                }
            }) { Icon(Icons.Default.Mic, "Voice input", tint = Cyan) }
            IconButton(onClick = {
                if (input.contains("ULTRON STOP", ignoreCase = true)) {
                    vm.stop()
                    onStopSpeaking()
                } else vm.send(input)
                input = ""
            }) { Icon(Icons.Default.Send, "Send", tint = Cyan) }
        }
    }

    if (confirmClearMemory) {
        AlertDialog(
            onDismissRequest = { confirmClearMemory = false },
            title = { Text("Clear chat history?") },
            text = { Text("This permanently clears the encrypted conversation history stored on this device.") },
            confirmButton = {
                TextButton(onClick = {
                    vm.clearMemory()
                    confirmClearMemory = false
                    settings = false
                }) { Text("CLEAR", color = Color(0xFFFF9090)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmClearMemory = false }) { Text("CANCEL", color = Cyan) }
            },
            containerColor = Color(0xFF101B2B)
        )
    }

    if (settings) {
        AlertDialog(
            onDismissRequest = { settings = false },
            title = { Text("ULTRON AI SETTINGS", color = Cyan) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Choose provider", color = Color.White)
                    listOf("OpenAI", "Gemini", "Claude").forEach { name ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(selected = provider == name, onClick = { vm.setProvider(name) })
                            Text(name, color = Color.White)
                        }
                    }
                    OutlinedTextField(value = url, onValueChange = { url = it; error = null }, label = { Text("HTTPS backend URL") }, singleLine = true)
                    OutlinedTextField(value = token, onValueChange = { token = it; error = null }, label = { Text("ULTRON app token") }, visualTransformation = PasswordVisualTransformation(), singleLine = true)
                    Text("Provider API keys must stay on the backend. This device stores the gateway token and chat history encrypted.", color = Color.LightGray, fontSize = 11.sp)
                    TextButton(onClick = { confirmClearMemory = true }) { Text("CLEAR ENCRYPTED CHAT HISTORY", color = Color(0xFFFF9090)) }
                    error?.let { Text(it, color = Color(0xFFFF9090), fontSize = 11.sp) }
                    Text(if (config == null) "Gateway not configured" else "Gateway configured", color = if (config == null) Color(0xFFFFC078) else Color(0xFF70D6B8))
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    runCatching { vm.saveConfig(url, token); settings = false }
                        .onFailure { error = it.message ?: "Invalid settings" }
                }) { Text("SAVE", color = Cyan) }
            },
            dismissButton = {
                Row {
                    if (config != null) TextButton(onClick = { vm.clearConfig(); settings = false }) { Text("DISCONNECT", color = Color(0xFFFF9090)) }
                    TextButton(onClick = { settings = false }) { Text("CLOSE", color = Cyan) }
                }
            },
            containerColor = Color(0xFF101B2B)
        )
    }
}
