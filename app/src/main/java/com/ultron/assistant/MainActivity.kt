package com.ultron.assistant

import android.content.Intent
import android.os.Bundle
import android.speech.RecognizerIntent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import java.util.Locale

private val Cyan = Color(0xFF35E7FF)
private val Dark = Color(0xFF050912)

class MainActivity : ComponentActivity() {
    private var speechCallback: ((String) -> Unit)? = null
    private val speechLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()?.let { speechCallback?.invoke(it) }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(primary = Cyan, background = Dark, surface = Color(0xFF101B2B))) {
                StudentUltronScreen(
                    onListen = { callback ->
                        speechCallback = callback
                        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                            putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak to ULTRON")
                            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
                        }
                        runCatching { speechLauncher.launch(intent) }
                    }
                )
            }
        }
    }
}

@Composable
private fun StudentUltronScreen(onListen: ((String) -> Unit) -> Unit, vm: AssistantViewModel = viewModel()) {
    val messages by vm.messages.collectAsState()
    val busy by vm.busy.collectAsState()
    val provider by vm.provider.collectAsState()
    val config by vm.config.collectAsState()
    var input by remember { mutableStateOf("") }
    var settings by remember { mutableStateOf(false) }
    var url by remember(config) { mutableStateOf(config?.baseUrl.orEmpty()) }
    var token by remember(config) { mutableStateOf(config?.appToken.orEmpty()) }
    var error by remember { mutableStateOf<String?>(null) }

    Column(Modifier.fillMaxSize().background(Dark).padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("ULTRON", color = Cyan, fontSize = 27.sp)
                Text("STUDENT EDITION • MONTHS 1–6", color = Color.LightGray, fontSize = 10.sp)
            }
            IconButton(onClick = { settings = true }) { Icon(Icons.Default.Settings, "Settings", tint = Cyan) }
        }
        Spacer(Modifier.height(12.dp))
        Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF0C2031))) {
            Column(Modifier.padding(14.dp)) {
                Text("STUDENT WORKSPACE", color = Cyan)
                Text("Explain topics • Analyse papers • Make notes • Plan revision", color = Color.White, fontSize = 12.sp)
                Text("Selected AI: $provider", color = Color.LightGray, fontSize = 11.sp)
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
            IconButton(onClick = { onListen { input = it } }) { Icon(Icons.Default.Mic, "Voice input", tint = Cyan) }
            IconButton(onClick = { vm.send(input); input = "" }) { Icon(Icons.Default.Send, "Send", tint = Cyan) }
        }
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
                    Text("Provider API keys must stay on the backend. This device stores only the gateway token encrypted.", color = Color.LightGray, fontSize = 11.sp)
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
