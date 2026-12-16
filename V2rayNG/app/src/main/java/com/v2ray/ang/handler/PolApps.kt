package com.v2ray.ang.handler

import com.v2ray.ang.AppConfig

/** Which apps go through Pol. Stored in v2rayNG's own per-app settings, which the service reads. */
enum class PolAppsMode { ALL, ONLY, EXCEPT }

object PolApps {
    // Each mode remembers its own list, so switching modes never turns a selection inside out.
    private const val KEY_ONLY = "pol_apps_only"
    private const val KEY_EXCEPT = "pol_apps_except"

    fun mode(): PolAppsMode = when {
        !MmkvManager.decodeSettingsBool(AppConfig.PREF_PER_APP_PROXY, false) -> PolAppsMode.ALL
        MmkvManager.decodeSettingsBool(AppConfig.PREF_BYPASS_APPS, false) -> PolAppsMode.EXCEPT
        else -> PolAppsMode.ONLY
    }

    fun selection(mode: PolAppsMode): Set<String> {
        if (mode == PolAppsMode.ALL) return emptySet()
        // The active list is the one the service uses; the advanced screen may have changed it.
        val key = if (mode == mode()) AppConfig.PREF_PER_APP_PROXY_SET else keyOf(mode)
        return MmkvManager.decodeSettingsStringSet(key)?.toSet().orEmpty()
    }

    fun save(mode: PolAppsMode, selection: Set<String>) {
        if (mode != PolAppsMode.ALL) {
            MmkvManager.encodeSettings(keyOf(mode), selection.toMutableSet())
            MmkvManager.encodeSettings(AppConfig.PREF_PER_APP_PROXY_SET, selection.toMutableSet())
            MmkvManager.encodeSettings(AppConfig.PREF_BYPASS_APPS, mode == PolAppsMode.EXCEPT)
        }
        MmkvManager.encodeSettings(AppConfig.PREF_PER_APP_PROXY, mode != PolAppsMode.ALL)
    }

    private fun keyOf(mode: PolAppsMode) = if (mode == PolAppsMode.EXCEPT) KEY_EXCEPT else KEY_ONLY

    /** Installed apps worth pre-selecting: blocked services for ONLY, Iranian apps for EXCEPT. */
    fun suggested(mode: PolAppsMode, installed: Collection<String>): Set<String> = when (mode) {
        PolAppsMode.ALL -> emptySet()
        PolAppsMode.ONLY -> installed.filterTo(mutableSetOf()) { it in BLOCKED_IN_IRAN }
        PolAppsMode.EXCEPT -> installed.filterTo(mutableSetOf(), ::isIranian)
    }

    fun isIranian(packageName: String): Boolean =
        packageName in IRANIAN || IRANIAN_PREFIXES.any { packageName.startsWith(it) }

    private val BLOCKED_IN_IRAN = setOf(
        "com.instagram.android", "com.instagram.barcelona",
        "org.telegram.messenger", "org.telegram.messenger.web", "org.telegram.plus",
        "org.thunderdog.challegram",
        "com.whatsapp", "com.whatsapp.w4b",
        "com.google.android.youtube", "com.google.android.apps.youtube.music",
        "com.google.android.apps.bard", "com.google.android.apps.tachyon",
        "com.google.android.gms", "com.android.vending", "com.android.chrome",
        "com.twitter.android", "com.facebook.katana", "com.facebook.lite", "com.facebook.orca",
        "com.zhiliaoapp.musically", "com.ss.android.ugc.trill",
        "com.snapchat.android", "com.pinterest", "com.reddit.frontpage", "com.linkedin.android",
        "com.discord", "org.thoughtcrime.securesms", "com.viber.voip", "com.imo.android.imoim",
        "com.spotify.music", "com.soundcloud.android", "com.netflix.mediaclient",
        "com.openai.chatgpt", "com.anthropic.claude",
    )

    private val IRANIAN_PREFIXES = listOf(
        "ir.", "cab.snapp.", "taxi.tap30.", "com.adpdigital.", "com.farazpardazan.",
        "com.sadadpsp.", "com.tosan.", "com.isc.", "com.digikala", "com.aparat",
    )

    private val IRANIAN = setOf("com.farsitel.bazaar", "com.sheypoor.mobile", "mobi.mmdt.ottplus")
}
