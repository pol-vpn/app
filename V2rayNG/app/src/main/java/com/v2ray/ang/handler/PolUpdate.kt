package com.v2ray.ang.handler

import android.os.Build
import com.v2ray.ang.BuildConfig
import com.v2ray.ang.util.HttpUtil

/**
 * Tells customers about a newer Pol release. It reads where GitHub's "latest release" page
 * redirects to, not the GitHub API: the API allows 60 requests an hour per IP address, and
 * connected customers all share the address of the VPN server.
 */
object PolUpdate {
    const val RELEASES_URL = "https://github.com/pol-vpn/app/releases"
    private const val KEY_VERSION = "pol_update_version"
    private const val KEY_TIME = "pol_update_checked_at"
    private const val INTERVAL_MS = 6 * 60 * 60 * 1000L

    /** The newer version known from the last check, or null. */
    fun known(): String? = MmkvManager.decodeSettingsString(KEY_VERSION)
        ?.takeIf { isNewer(it, BuildConfig.VERSION_NAME) }

    /** Checks at most every six hours; a failed check is tried again next time. Blocking. */
    fun check(isRunning: Boolean): String? {
        val now = System.currentTimeMillis()
        val age = now - MmkvManager.decodeSettingsLong(KEY_TIME, 0L)
        if (age in 0 until INTERVAL_MS) return known()
        fetch(isRunning)
        return known()
    }

    sealed interface Result {
        data class Available(val version: String) : Result
        data object UpToDate : Result
        data object Failed : Result
    }

    /** Checks right away, for the "check for update" button. Blocking. */
    fun checkNow(isRunning: Boolean): Result {
        if (!runCatching { fetch(isRunning) }.getOrDefault(false)) return Result.Failed
        return known()?.let { Result.Available(it) } ?: Result.UpToDate
    }

    /** Asks GitHub for the latest version and stores it; false when it could not be read. */
    private fun fetch(isRunning: Boolean): Boolean {
        val latest = "$RELEASES_URL/latest"
        var location = HttpUtil.getRedirectLocation(latest, 8000)
        if (location == null && isRunning) {
            location = HttpUtil.getRedirectLocation(
                latest, 10000,
                SettingsManager.getHttpPort(),
                SettingsManager.getSocksUsername(),
                SettingsManager.getSocksPassword()
            )
        }
        val version = versionFrom(location) ?: return false
        MmkvManager.encodeSettings(KEY_VERSION, version)
        MmkvManager.encodeSettings(KEY_TIME, System.currentTimeMillis())
        return true
    }

    fun downloadUrl(): String {
        val file = if ("arm64-v8a" in Build.SUPPORTED_ABIS) "Pol_VPN.apk" else "Pol_VPN_old-phones.apk"
        return "$RELEASES_URL/latest/download/$file"
    }

    fun versionFrom(location: String?): String? =
        location?.let { Regex("^https://github\\.com/pol-vpn/app/releases/tag/v(\\d+(?:\\.\\d+)+)$").find(it) }
            ?.groupValues?.get(1)

    fun isNewer(candidate: String, current: String): Boolean {
        val a = candidate.split('.').map { it.toIntOrNull() ?: return false }
        val b = current.split('.').map { it.toIntOrNull() ?: return false }
        for (i in 0 until maxOf(a.size, b.size)) {
            val d = a.getOrElse(i) { 0 } - b.getOrElse(i) { 0 }
            if (d != 0) return d > 0
        }
        return false
    }
}
