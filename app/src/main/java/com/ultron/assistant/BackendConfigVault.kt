package com.ultron.assistant

import android.content.Context
import android.util.Base64
import org.json.JSONObject
import java.nio.charset.StandardCharsets
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

data class GatewayConfig(val baseUrl: String, val appToken: String)

class BackendConfigVault(context: Context) {
    private val prefs = context.getSharedPreferences("ultron_gateway_config", Context.MODE_PRIVATE)
    private val alias = "ultron_gateway_config_aes_key"

    fun load(): GatewayConfig? = runCatching {
        val value = prefs.getString("encrypted_config", null) ?: return null
        val json = JSONObject(decrypt(value))
        GatewayConfig(json.getString("baseUrl"), json.getString("appToken"))
    }.getOrNull()

    fun save(baseUrl: String, appToken: String) {
        require(baseUrl.startsWith("https://")) { "Use a secure HTTPS backend URL." }
        require(appToken.length >= 24) { "The backend token appears too short." }
        val json = JSONObject().put("baseUrl", baseUrl.trim().trimEnd('/')).put("appToken", appToken).toString()
        prefs.edit().putString("encrypted_config", encrypt(json)).apply()
    }

    fun clear() { prefs.edit().clear().apply() }

    private fun encrypt(value: String): String {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key())
        val bytes = cipher.doFinal(value.toByteArray(StandardCharsets.UTF_8))
        return Base64.encodeToString(cipher.iv + bytes, Base64.NO_WRAP)
    }

    private fun decrypt(value: String): String {
        val all = Base64.decode(value, Base64.NO_WRAP)
        val iv = all.copyOfRange(0, 12)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, iv))
        return String(cipher.doFinal(all.copyOfRange(12, all.size)), StandardCharsets.UTF_8)
    }

    private fun key(): SecretKey {
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (store.getKey(alias, null) as? SecretKey)?.let { return it }
        val generator = KeyGenerator.getInstance("AES", "AndroidKeyStore")
        generator.init(android.security.keystore.KeyGenParameterSpec.Builder(
            alias,
            android.security.keystore.KeyProperties.PURPOSE_ENCRYPT or android.security.keystore.KeyProperties.PURPOSE_DECRYPT
        ).setBlockModes(android.security.keystore.KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(android.security.keystore.KeyProperties.ENCRYPTION_PADDING_NONE)
            .setRandomizedEncryptionRequired(true).build())
        return generator.generateKey()
    }
}
