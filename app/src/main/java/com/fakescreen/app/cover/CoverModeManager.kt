package com.fakescreen.app.cover

import android.content.Context
import com.fakescreen.app.core.AppLog
import com.fakescreen.app.shizuku.ShizukuManager

/**
 * Optional integration with the vendor "flip cover / 皮套模式" switch.
 *
 * There is no public Android API for this. On HONOR / MagicOS the setting is a
 * vendor flag stored in one of the Settings namespaces, and the exact key name
 * differs between ROM versions. Instead of hard-coding a guess, the manager
 * *probes* the device: it dumps the three Settings namespaces through the
 * Shizuku shell service and looks for keys that clearly refer to a cover.
 *
 * Nothing here is required for the core app. When Shizuku is missing, not
 * authorised, or no plausible key exists, [setEnabled] returns a failure and
 * the caller keeps the session working without touching the cover mode.
 */
class CoverModeManager(
    context: Context,
    private val shizuku: ShizukuManager,
) {

    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    data class CoverKey(val namespace: String, val key: String) {
        val qualified: String get() = "$namespace/$key"
    }

    sealed interface Result {
        data class Ok(val coverKey: CoverKey) : Result
        /** Shizuku is installed but not usable right now. */
        data object ShizukuUnavailable : Result
        /** Shizuku works, but this ROM exposes no recognisable cover switch. */
        data object KeyNotFound : Result
        /** The key exists but the write did not stick. */
        data class WriteFailed(val coverKey: CoverKey) : Result
    }

    /** Key discovered during this process, cached on disk across restarts. */
    var resolved: CoverKey? = readStored()
        private set

    /**
     * Reads the current cover-mode value.
     * Returns null when the switch is not available on this device.
     */
    suspend fun isEnabled(): Boolean? {
        if (!shizuku.isReady()) return null
        val key = resolved ?: probe() ?: return null
        val raw = shizuku.getSetting(key.namespace, key.key) ?: return null
        return parse(raw)
    }

    /**
     * Toggles the vendor cover switch.
     *
     * The value is read back after writing: some ROMs accept `1` while others
     * only accept `true`, so a failed read-back is retried with the other
     * representation instead of pretending success.
     */
    suspend fun setEnabled(enabled: Boolean): Result {
        if (!shizuku.isReady()) return Result.ShizukuUnavailable
        val key = resolved ?: probe() ?: return Result.KeyNotFound

        val attempts = if (enabled) listOf("1", "true") else listOf("0", "false")
        for (value in attempts) {
            if (!shizuku.putSetting(key.namespace, key.key, value)) continue
            val readBack = shizuku.getSetting(key.namespace, key.key)
            if (readBack != null && parse(readBack) == enabled) {
                AppLog.i("Cover mode set to $enabled via ${key.qualified}")
                return Result.Ok(key)
            }
        }
        AppLog.w("Cover mode write did not stick for ${key.qualified}")
        return Result.WriteFailed(key)
    }

    /** Dumps the namespaces once and keeps the first plausible cover key. */
    suspend fun probe(): CoverKey? {
        if (!shizuku.isReady()) return null
        for (namespace in NAMESPACES) {
            val dump = runCatching { shizuku.listSettings(namespace) }.getOrDefault("")
            if (dump.isBlank()) continue
            val candidates = dump.lineSequence()
                .mapNotNull { line ->
                    val name = line.substringBefore('=').trim()
                    if (name.isNotEmpty() && isCoverKey(name)) name else null
                }
                .toList()
            val best = candidates.sortedByDescending { priority(it) }.firstOrNull() ?: continue
            val key = CoverKey(namespace, best)
            store(key)
            AppLog.i("Cover mode key discovered: ${key.qualified}")
            return key
        }
        AppLog.i("No cover mode key found on this device")
        return null
    }

    fun forget() {
        resolved = null
        prefs.edit().remove(KEY_NAMESPACE).remove(KEY_NAME).apply()
    }

    private fun readStored(): CoverKey? {
        val namespace = prefs.getString(KEY_NAMESPACE, null) ?: return null
        val name = prefs.getString(KEY_NAME, null) ?: return null
        return CoverKey(namespace, name)
    }

    private fun store(key: CoverKey) {
        resolved = key
        prefs.edit()
            .putString(KEY_NAMESPACE, key.namespace)
            .putString(KEY_NAME, key.key)
            .apply()
    }

    private fun parse(raw: String): Boolean? = when (raw.trim().lowercase()) {
        "1", "true", "on", "yes", "enabled" -> true
        "0", "false", "off", "no", "disabled" -> false
        else -> null
    }

    private fun isCoverKey(name: String): Boolean =
        COVER_TOKENS.any { token -> name.contains(token, ignoreCase = true) }

    /** Prefers the most specific names so a generic "cover" key loses. */
    private fun priority(name: String): Int = when {
        name.contains("flip_cover", true) -> 100
        name.contains("cover_mode", true) -> 90
        name.contains("smart_cover", true) -> 80
        name.contains("hw_cover", true) -> 70
        name.contains("magic_cover", true) -> 60
        name.contains("cover", true) -> 40
        else -> 10
    }

    private companion object {
        const val PREFS_NAME = "fakescreen_cover_mode"
        const val KEY_NAMESPACE = "cover_namespace"
        const val KEY_NAME = "cover_key"

        val NAMESPACES = listOf("secure", "global", "system")

        val COVER_TOKENS = listOf("cover", "flip", "holster", "leather")
    }
}
