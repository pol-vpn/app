package com.v2ray.ang.ui.mobile.main.component

import java.util.Locale

/** Referral code of an account. It is only the account name, so nothing has to be stored on the server. */
object PolReferral {
    private val inboundPrefix = Regex("^reality-\\d+-", RegexOption.IGNORE_CASE)
    private val invalid = Regex("[^A-Z0-9]+")

    /** "reality-1-Pol-004-Name|📊∞|⏳28D" -> "Pol-004-Name": what the customer should see. */
    fun displayName(profileName: String?): String =
        profileName.orEmpty().substringBefore('|').replace(inboundPrefix, "").trim()

    /**
     * "reality-1-Hoorya|📊41GB|⏳12D" -> "HOORYA". Returns null for trial accounts and for
     * names that do not come from the Pol panel or have no Latin letters.
     */
    fun codeFrom(profileName: String?): String? {
        val raw = profileName?.trim().orEmpty()
        if (!inboundPrefix.containsMatchIn(raw)) return null
        val code = raw.substringBefore('|').replace(inboundPrefix, "")
            .uppercase(Locale.US)
            .replace(invalid, "-")
            .trim('-')
        return code.takeIf { it.isNotEmpty() && !it.startsWith("TRIAL") && !it.endsWith("-TEST") }
    }
}
