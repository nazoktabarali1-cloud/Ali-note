package com.note.app.data

import android.content.Context
import java.security.MessageDigest

enum class AppLanguage(val code: String) {
    FA("fa"),
    EN("en");

    companion object {
        fun fromCode(code: String?): AppLanguage = if (code == EN.code) EN else FA
    }
}

enum class AppThemeMode(val key: String) {
    SYSTEM("system"),
    LIGHT("light"),
    DARK("dark");

    companion object {
        fun fromKey(key: String?): AppThemeMode = entries.firstOrNull { it.key == key } ?: SYSTEM
    }
}

class PreferencesManager(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getLanguage(): AppLanguage = AppLanguage.fromCode(prefs.getString(KEY_LANGUAGE, AppLanguage.FA.code))
    fun setLanguage(language: AppLanguage) { prefs.edit().putString(KEY_LANGUAGE, language.code).apply() }

    fun getThemeMode(): AppThemeMode = AppThemeMode.fromKey(prefs.getString(KEY_THEME_MODE, AppThemeMode.SYSTEM.key))
    fun setThemeMode(mode: AppThemeMode) { prefs.edit().putString(KEY_THEME_MODE, mode.key).apply() }

    fun isPinEnabled(): Boolean = !prefs.getString(KEY_PIN_HASH, null).isNullOrBlank()
    fun setPin(pin: String) { prefs.edit().putString(KEY_PIN_HASH, hashPin(pin)).apply() }
    fun clearPin() { prefs.edit().remove(KEY_PIN_HASH).apply() }
    fun verifyPin(pin: String): Boolean {
        val stored = prefs.getString(KEY_PIN_HASH, null) ?: return false
        return stored == hashPin(pin)
    }

    fun getSyncServerUrl(): String {
        val saved = prefs.getString(KEY_SYNC_SERVER_URL, null).orEmpty().trim()
        return saved.ifBlank { DEFAULT_SERVER_URL }
    }
    fun setSyncServerUrl(url: String) {
        val cleaned = url.trim().trimEnd('/').ifBlank { DEFAULT_SERVER_URL }
        prefs.edit().putString(KEY_SYNC_SERVER_URL, cleaned).apply()
    }

    fun getSyncApiKey(): String = prefs.getString(KEY_SYNC_API_KEY, "").orEmpty()
    fun setSyncApiKey(apiKey: String) { prefs.edit().putString(KEY_SYNC_API_KEY, apiKey.trim()).apply() }

    fun getSyncUserId(): String = prefs.getString(KEY_SYNC_USER_ID, DEFAULT_USER_ID).orEmpty().ifBlank { DEFAULT_USER_ID }
    fun setSyncUserId(userId: String) { prefs.edit().putString(KEY_SYNC_USER_ID, userId.trim().ifBlank { DEFAULT_USER_ID }).apply() }

    fun getLastSyncAt(): Long = prefs.getLong(KEY_LAST_SYNC_AT, 0L)
    fun setLastSyncAt(timestamp: Long) { prefs.edit().putLong(KEY_LAST_SYNC_AT, timestamp).apply() }

    fun isAutoSyncEnabled(): Boolean = prefs.getBoolean(KEY_AUTO_SYNC, false)
    fun setAutoSyncEnabled(enabled: Boolean) { prefs.edit().putBoolean(KEY_AUTO_SYNC, enabled).apply() }

    fun isGridView(): Boolean = prefs.getBoolean(KEY_IS_GRID_VIEW, false)
    fun setGridView(isGrid: Boolean) { prefs.edit().putBoolean(KEY_IS_GRID_VIEW, isGrid).apply() }

    fun getFontScale(): Float = prefs.getFloat(KEY_FONT_SCALE, 1.0f).coerceIn(0.85f, 1.45f)
    fun setFontScale(scale: Float) { prefs.edit().putFloat(KEY_FONT_SCALE, scale.coerceIn(0.85f, 1.45f)).apply() }

    fun getAutoLockMinutes(): Int = prefs.getInt(KEY_AUTO_LOCK_MINUTES, 0)
    fun setAutoLockMinutes(minutes: Int) { prefs.edit().putInt(KEY_AUTO_LOCK_MINUTES, minutes).apply() }

    private fun hashPin(pin: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val bytes = digest.digest(pin.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }

    companion object {
        private const val PREFS_NAME = "note_app_prefs"
        private const val KEY_LANGUAGE = "language"
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_PIN_HASH = "pin_hash"
        private const val KEY_SYNC_SERVER_URL = "sync_server_url"
        private const val KEY_SYNC_API_KEY = "sync_api_key"
        private const val KEY_SYNC_USER_ID = "sync_user_id"
        private const val KEY_LAST_SYNC_AT = "last_sync_at"
        private const val KEY_AUTO_SYNC = "auto_sync_enabled"
        private const val KEY_IS_GRID_VIEW = "is_grid_view"
        private const val KEY_FONT_SCALE = "font_scale"
        private const val KEY_AUTO_LOCK_MINUTES = "auto_lock_minutes"
        private const val DEFAULT_SERVER_URL = "https://ali-office.onrender.com"
        private const val DEFAULT_USER_ID = "ali"
    }
}
