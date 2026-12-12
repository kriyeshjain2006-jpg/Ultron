package com.ultron.assistant

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class AssistantViewModel(application: Application) : AndroidViewModel(application) {
    private val vault = BackendConfigVault(application)
    private val gateway = AiGatewayClient()
    private val _messages = MutableStateFlow(vault.loadChatHistory() ?: emptyList())
    val messages = _messages.asStateFlow()
    private val _busy = MutableStateFlow(false)
    val busy = _busy.asStateFlow()
    private val _provider = MutableStateFlow("OpenAI")
    val provider = _provider.asStateFlow()
    private val _config = MutableStateFlow(vault.load())
    val config = _config.asStateFlow()

    fun setProvider(name: String) {
        if (name in setOf("OpenAI", "Gemini", "Claude")) _provider.value = name
    }
    fun saveConfig(url: String, token: String) {
        vault.save(url, token)
        _config.value = vault.load()
    }
    fun clearConfig() {
        vault.clear()
        _config.value = null
    }
    fun clearMemory() {
        vault.clearChatHistory()
        _messages.value = emptyList()
    }
    fun send(text: String) {
        val prompt = text.trim()
        if (prompt.isEmpty() || _busy.value) return
        _messages.value = _messages.value + ChatMessage(prompt, true)
        vault.saveChatHistory(_messages.value)
        val config = _config.value
        if (config == null) {
            _messages.value = _messages.value + ChatMessage("Live AI is not configured. Add your HTTPS gateway URL and app token in Settings. Do not enter provider API keys in the app.", false)
            vault.saveChatHistory(_messages.value)
            return
        }
        viewModelScope.launch {
            _busy.value = true
            try {
                // Keep provider model IDs current with their official API catalogues.
                val model = when (_provider.value) {
                    "OpenAI" -> "gpt-6.2-astra"
                    "Gemini" -> "gemini-3.8-flash"
                    else -> "claude-sonnet-5-5"
                }
                val reply = gateway.chat(config, _provider.value, model, _messages.value)
                _messages.value = _messages.value + ChatMessage(reply, false)
                vault.saveChatHistory(_messages.value)
            } catch (e: Exception) {
                _messages.value = _messages.value + ChatMessage("AI connection failed: ${e.message ?: "Check the gateway and provider configuration."}", false)
                vault.saveChatHistory(_messages.value)
            } finally { _busy.value = false }
        }
    }
}
