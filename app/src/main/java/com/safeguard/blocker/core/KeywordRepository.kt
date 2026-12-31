package com.safeguard.blocker.core

import android.content.Context

class KeywordRepository(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    companion object {
        private const val PREFS_NAME = "safeguard_prefs"
        private const val KEY_KEYWORDS = "blocked_keywords"
        private const val KEY_EXCLUDED_APPS = "excluded_apps"
        private const val KEY_ENABLED = "protection_enabled"
        private const val KEY_SETTINGS_GUARD = "settings_guard_enabled"

        private val DEFAULT_KEYWORDS = setOf(
            "محتوى غير لائق",
            "adultcontent",
            "porg",
            "pornography",
            "xxx"
        )

        private val DEFAULT_EXCLUDED_APPS = setOf(
            "com.android.systemui",
            "com.miui.home",
            "com.google.android.inputmethod.latin",
            "com.android.inputmethod.latin",
            "com.safeguard.blocker"
        )
    }

    fun isProtectionEnabled(): Boolean = prefs.getBoolean(KEY_ENABLED, true)

    fun setProtectionEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_ENABLED, enabled).apply()
    }

    fun isSettingsGuardEnabled(): Boolean = prefs.getBoolean(KEY_SETTINGS_GUARD, true)

    fun setSettingsGuardEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_SETTINGS_GUARD, enabled).apply()
    }

    fun getKeywords(): Set<String> {
        val stored = prefs.getStringSet(KEY_KEYWORDS, null)
        val rawSet = stored ?: DEFAULT_KEYWORDS
        return rawSet.map { TextNormalizer.normalize(it) }.filter { it.isNotBlank() }.toSet()
    }

    fun getOriginalKeywords(): Set<String> {
        return prefs.getStringSet(KEY_KEYWORDS, null) ?: DEFAULT_KEYWORDS
    }

    fun addKeyword(word: String) {
        val normalized = TextNormalizer.normalize(word)
        if (normalized.isBlank()) return
        val updated = getOriginalKeywords().toMutableSet()
        updated.add(word.trim())
        prefs.edit().putStringSet(KEY_KEYWORDS, updated).apply()
    }

    fun removeKeyword(word: String) {
        val updated = getOriginalKeywords().toMutableSet()
        updated.remove(word)
        // Also remove by normalized match if present
        val normTarget = TextNormalizer.normalize(word)
        val toRemove = updated.filter { TextNormalizer.normalize(it) == normTarget }
        updated.removeAll(toRemove.toSet())
        prefs.edit().putStringSet(KEY_KEYWORDS, updated).apply()
    }

    fun getExcludedApps(): Set<String> {
        val stored = prefs.getStringSet(KEY_EXCLUDED_APPS, null)
        return (stored ?: DEFAULT_EXCLUDED_APPS)
    }

    fun setExcludedApps(packages: Set<String>) {
        prefs.edit().putStringSet(KEY_EXCLUDED_APPS, packages).apply()
    }
}
