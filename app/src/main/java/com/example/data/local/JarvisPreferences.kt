package com.example.data.local

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.security.MessageDigest
import java.security.SecureRandom
import android.util.Base64

data class AssistantSettings(
    val autoSpeak: Boolean = true,
    val injectMoodContext: Boolean = true,
    val speechRate: Float = 1.0f,
    val speechPitch: Float = 1.02f,
    val darkTheme: Boolean = true,
    val isPinConfigured: Boolean = false,
)

class JarvisPreferences(context: Context) {
    private val prefs: SharedPreferences = context.applicationContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE,
    )

    private val _settings = MutableStateFlow(loadSettings())
    val settings: StateFlow<AssistantSettings> = _settings.asStateFlow()

    private fun loadSettings(): AssistantSettings {
        return AssistantSettings(
            autoSpeak = prefs.getBoolean(KEY_AUTO_SPEAK, true),
            injectMoodContext = prefs.getBoolean(KEY_INJECT_MOOD, true),
            speechRate = prefs.getFloat(KEY_SPEECH_RATE, 1.0f).coerceIn(0.6f, 1.6f),
            speechPitch = prefs.getFloat(KEY_SPEECH_PITCH, 1.02f).coerceIn(0.7f, 1.4f),
            darkTheme = prefs.getBoolean(KEY_DARK_THEME, true),
            isPinConfigured = !prefs.getString(KEY_PIN_HASH, null).isNullOrBlank(),
        )
    }

    fun setAutoSpeak(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AUTO_SPEAK, enabled).apply()
        _settings.value = _settings.value.copy(autoSpeak = enabled)
    }

    fun setInjectMoodContext(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_INJECT_MOOD, enabled).apply()
        _settings.value = _settings.value.copy(injectMoodContext = enabled)
    }

    fun setSpeechRate(rate: Float) {
        val clamped = rate.coerceIn(0.6f, 1.6f)
        prefs.edit().putFloat(KEY_SPEECH_RATE, clamped).apply()
        _settings.value = _settings.value.copy(speechRate = clamped)
    }

    fun setSpeechPitch(pitch: Float) {
        val clamped = pitch.coerceIn(0.7f, 1.4f)
        prefs.edit().putFloat(KEY_SPEECH_PITCH, clamped).apply()
        _settings.value = _settings.value.copy(speechPitch = clamped)
    }

    fun setDarkTheme(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_DARK_THEME, enabled).apply()
        _settings.value = _settings.value.copy(darkTheme = enabled)
    }

    fun saveSecurityPin(pin: String): Boolean {
        if (!pin.matches(Regex("^\\d{4}$"))) return false
        val salt = ByteArray(16)
        SecureRandom().nextBytes(salt)
        val saltB64 = Base64.encodeToString(salt, Base64.NO_WRAP)
        val hashB64 = hashPin(pin, salt)
        prefs.edit()
            .putString(KEY_PIN_SALT, saltB64)
            .putString(KEY_PIN_HASH, hashB64)
            .commit()
        _settings.value = _settings.value.copy(isPinConfigured = true)
        return true
    }

    fun verifySecurityPin(pin: String): Boolean {
        if (!pin.matches(Regex("^\\d{4}$"))) return false
        val saltB64 = prefs.getString(KEY_PIN_SALT, null) ?: return false
        val expectedHashB64 = prefs.getString(KEY_PIN_HASH, null) ?: return false
        val salt = Base64.decode(saltB64, Base64.NO_WRAP)
        val actualHashB64 = hashPin(pin, salt)
        return MessageDigest.isEqual(
            expectedHashB64.toByteArray(Charsets.UTF_8),
            actualHashB64.toByteArray(Charsets.UTF_8),
        )
    }

    fun clearSecurityPin() {
        prefs.edit()
            .remove(KEY_PIN_SALT)
            .remove(KEY_PIN_HASH)
            .commit()
        _settings.value = _settings.value.copy(isPinConfigured = false)
    }

    private fun hashPin(pin: String, salt: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256")
        // Simple iterative salted SHA-256 hardening
        var hash = salt + pin.toByteArray(Charsets.UTF_8)
        repeat(4096) {
            hash = digest.digest(hash + salt)
        }
        return Base64.encodeToString(hash, Base64.NO_WRAP)
    }

    companion object {
        private const val PREFS_NAME = "jarvis_preferences"
        private const val KEY_AUTO_SPEAK = "auto_speak"
        private const val KEY_INJECT_MOOD = "inject_mood"
        private const val KEY_SPEECH_RATE = "speech_rate"
        private const val KEY_SPEECH_PITCH = "speech_pitch"
        private const val KEY_DARK_THEME = "dark_theme"
        private const val KEY_PIN_SALT = "pin_salt"
        private const val KEY_PIN_HASH = "pin_hash"
    }
}
