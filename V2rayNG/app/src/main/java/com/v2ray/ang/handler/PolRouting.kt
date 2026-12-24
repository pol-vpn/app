package com.v2ray.ang.handler

/**
 * Pol's routing defaults: sites and IPs inside Iran go direct, everything else through Pol.
 * Iranian banks, shops and government sites often refuse foreign IPs, so sending them
 * through the server in Helsinki made them fail to open.
 */
object PolRouting {
    /** Set once the Iran preset has been applied on this phone. */
    const val KEY_IRAN_PRESET = "pol_routing_iran_v1"

    /**
     * Whether the Iran preset should be written now: on a new install (no rules yet),
     * or once on an older install that still has the upstream China preset.
     */
    fun needsIranPreset(noRulesYet: Boolean, alreadyApplied: Boolean): Boolean =
        noRulesYet || !alreadyApplied
}
