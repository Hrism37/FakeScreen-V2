package com.fakescreen.app.shizuku

import android.app.Service
import android.content.Intent
import android.os.IBinder
import android.os.Process
import com.fakescreen.app.core.AppLog
import java.util.concurrent.TimeUnit

/**
 * Runs in the Shizuku-managed shell process (uid 2000), not in the app process.
 *
 * It is intentionally tiny: the privileged actions are "press the power key"
 * and "read/write one system setting". No shell strings are accepted from the
 * app, so a compromised app process cannot turn this into a general purpose
 * root/shell bridge: the namespace must be one of system/secure/global, and
 * both key and value are validated against a strict character set.
 */
class ScreenOffUserService : Service() {

    private val binder = object : IScreenOffService.Stub() {
        override fun destroy() {
            stopSelf()
        }

        override fun turnScreenOff(): Boolean {
            return try {
                val process = Runtime.getRuntime().exec(
                    arrayOf("/system/bin/input", "keyevent", "26")
                )
                val finished = process.waitFor(5, TimeUnit.SECONDS)
                if (!finished) {
                    process.destroy()
                    false
                } else {
                    process.exitValue() == 0
                }
            } catch (t: Throwable) {
                AppLog.w("Shizuku user service could not press power", t)
                false
            }
        }

        override fun shellUid(): Int = Process.myUid()

        override fun getSetting(namespace: String, key: String): String {
            if (!isValidNamespace(namespace) || !KEY_PATTERN.matches(key)) return NULL_VALUE
            return try {
                val output = execCapture(arrayOf("/system/bin/settings", "get", namespace, key))
                val value = output?.trim().orEmpty()
                if (value.isEmpty() || value == "null") NULL_VALUE else value
            } catch (t: Throwable) {
                AppLog.w("Shizuku getSetting failed", t)
                NULL_VALUE
            }
        }

        override fun putSetting(namespace: String, key: String, value: String): Boolean {
            if (!isValidNamespace(namespace) || !KEY_PATTERN.matches(key)) return false
            if (!VALUE_PATTERN.matches(value)) return false
            return try {
                val process = Runtime.getRuntime().exec(
                    arrayOf("/system/bin/settings", "put", namespace, key, value)
                )
                val finished = process.waitFor(5, TimeUnit.SECONDS)
                if (!finished) {
                    process.destroy()
                    false
                } else {
                    process.exitValue() == 0
                }
            } catch (t: Throwable) {
                AppLog.w("Shizuku putSetting failed", t)
                false
            }
        }

        override fun listSettings(namespace: String): String {
            if (!isValidNamespace(namespace)) return ""
            return execCapture(arrayOf("/system/bin/settings", "list", namespace)).orEmpty()
        }
    }

    private fun execCapture(command: Array<String>): String? = try {
        val process = Runtime.getRuntime().exec(command)
        val text = process.inputStream.bufferedReader().use { it.readText() }
        process.waitFor(5, TimeUnit.SECONDS)
        text
    } catch (t: Throwable) {
        AppLog.w("Shizuku settings command failed", t)
        null
    }

    private fun isValidNamespace(namespace: String): Boolean =
        namespace == "system" || namespace == "secure" || namespace == "global"

    override fun onBind(intent: Intent?): IBinder = binder

    private companion object {
        const val NULL_VALUE = "null"
        val KEY_PATTERN = Regex("[A-Za-z0-9_.]{1,64}")
        val VALUE_PATTERN = Regex("[A-Za-z0-9_.-]{0,32}")
    }
}
