package com.safeguard.blocker.core

import android.content.Context
import java.security.MessageDigest

class LockManager(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    companion object {
        private const val PREFS_NAME = "safeguard_lock_prefs"
        private const val KEY_PIN_HASH = "pin_hash"
        private const val KEY_UNLOCK_UNTIL = "unlock_until_ms"
        private const val KEY_STRICT_LOCK_UNTIL = "strict_lock_until_ms"
        private const val KEY_LAST_KNOWN_TIME = "last_known_time_ms"
        private const val DEFAULT_UNLOCK_DURATION_MS = 3 * 60 * 1000L
    }

    fun hasPin(): Boolean = !prefs.getString(KEY_PIN_HASH, null).isNullOrBlank()

    fun setPin(pin: String) {
        if (pin.isBlank()) {
            prefs.edit().remove(KEY_PIN_HASH).apply()
        } else {
            prefs.edit().putString(KEY_PIN_HASH, sha256(pin)).apply()
        }
    }

    fun verifyPin(pin: String): Boolean {
        val saved = prefs.getString(KEY_PIN_HASH, null) ?: return false
        return saved == sha256(pin)
    }

    fun startStrictLock(hours: Long) {
        val now = safeCurrentTimeMillis()
        val newUntil = now + (hours * 60L * 60L * 1000L)
        val currentUntil = prefs.getLong(KEY_STRICT_LOCK_UNTIL, 0L)
        if (newUntil > currentUntil) {
            prefs.edit()
                .putLong(KEY_STRICT_LOCK_UNTIL, newUntil)
                .putLong(KEY_UNLOCK_UNTIL, 0L)
                .apply()
        }
    }

    fun isStrictLockActive(): Boolean {
        val until = prefs.getLong(KEY_STRICT_LOCK_UNTIL, 0L)
        return safeCurrentTimeMillis() < until
    }

    fun getStrictLockRemainingMs(): Long {
        val until = prefs.getLong(KEY_STRICT_LOCK_UNTIL, 0L)
        return (until - safeCurrentTimeMillis()).coerceAtLeast(0L)
    }

    fun unlockTemporarily(durationMs: Long = DEFAULT_UNLOCK_DURATION_MS): Boolean {
        if (isStrictLockActive()) return false
        val until = safeCurrentTimeMillis() + durationMs
        prefs.edit().putLong(KEY_UNLOCK_UNTIL, until).apply()
        return true
    }

    fun isSettingsLocked(): Boolean {
        if (isStrictLockActive()) return true
        if (!hasPin()) return false
        val unlockUntil = prefs.getLong(KEY_UNLOCK_UNTIL, 0L)
        return safeCurrentTimeMillis() >= unlockUntil
    }

    fun lockNow() {
        prefs.edit().putLong(KEY_UNLOCK_UNTIL, 0L).apply()
    }

    private fun safeCurrentTimeMillis(): Long {
        val sysNow = System.currentTimeMillis()
        val lastKnown = prefs.getLong(KEY_LAST_KNOWN_TIME, 0L)
        val effectiveNow = maxOf(sysNow, lastKnown)
        if (effectiveNow > lastKnown) {
            prefs.edit().putLong(KEY_LAST_KNOWN_TIME, effectiveNow).apply()
        }
        return effectiveNow
    }

    private fun sha256(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val bytes = digest.digest("sg_salt_$input".toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }
}
