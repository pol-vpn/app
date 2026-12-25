package com.v2ray.ang.handler

import com.v2ray.ang.dto.entities.ProfileItem
import com.v2ray.ang.enums.EConfigType

/**
 * Pol: picks the best server of the customer's subscription by itself.
 *
 * Every server of the same subscription is measured with v2rayNG's real-delay test (a whole
 * request through that server, from this app, outside the tunnel). The working one with the
 * lowest delay wins. A server the customer chose by hand in the advanced list is kept as long
 * as it still answers. The decisions are plain functions so they can be tested without Android.
 */
object PolAutoPick {

    /** The server the customer chose by hand: "subscriptionId\nremarks" (guids change on update). */
    private const val KEY_MANUAL = "pol_manual_server"

    /** Overall wait for the measurements before connecting with what we have. */
    const val DEADLINE_MS = 9000L

    /** After the first server answers, how much longer the others get. */
    const val GRACE_MS = 1500L

    /** Keep the current server when it is at most this much slower than the best one. */
    const val STICKY_MS = 150L

    /** No second automatic switch within this time, so a bad network cannot cause a loop. */
    const val FAILOVER_COOLDOWN_MS = 90_000L

    enum class Route { FAST, RELIABLE }

    /** Reality and Hysteria go straight to the server ("fast"); the rest go through the CDN ("reliable"). */
    fun routeOf(configType: EConfigType, security: String?): Route = when {
        configType == EConfigType.HYSTERIA2 -> Route.FAST
        security.equals("reality", ignoreCase = true) -> Route.FAST
        else -> Route.RELIABLE
    }

    fun routeOf(profile: ProfileItem): Route = routeOf(profile.configType, profile.security)

    /**
     * Whether to stop waiting: every server answered, or one answered and the others had
     * [GRACE_MS] more, or the whole [DEADLINE_MS] has passed.
     */
    fun isSettled(
        total: Int,
        answered: Int,
        startedAt: Long,
        firstSuccessAt: Long?,
        now: Long,
    ): Boolean = when {
        answered >= total -> true
        firstSuccessAt != null && now - firstSuccessAt >= GRACE_MS -> true
        else -> now - startedAt >= DEADLINE_MS
    }

    /** How long to wait for the next result before [isSettled] can become true by time alone. */
    fun waitLeft(startedAt: Long, firstSuccessAt: Long?, now: Long): Long {
        val byDeadline = startedAt + DEADLINE_MS - now
        val byGrace = firstSuccessAt?.let { it + GRACE_MS - now } ?: Long.MAX_VALUE
        return minOf(byDeadline, byGrace).coerceAtLeast(0L)
    }

    /**
     * The server to use, or null to leave the current one (nothing answered).
     *
     * @param current the server selected now
     * @param order the subscription's servers in their list order (ties go to the earlier one)
     * @param delays real-delay results in milliseconds; missing or <= 0 means it did not answer
     * @param manual the customer chose [current] by hand
     */
    fun choose(current: String?, order: List<String>, delays: Map<String, Long>, manual: Boolean): String? {
        val working = order.filter { (delays[it] ?: -1L) > 0L }
        if (working.isEmpty()) return null
        val best = working.minBy { delays.getValue(it) } // minBy keeps the first of equal values
        val currentDelay = current?.let { delays[it] } ?: -1L
        if (currentDelay > 0L) {
            if (manual) return current
            if (currentDelay - delays.getValue(best) <= STICKY_MS) return current
        }
        return best
    }

    fun failoverAllowed(lastFailoverAt: Long, now: Long): Boolean =
        lastFailoverAt <= 0L || now - lastFailoverAt >= FAILOVER_COOLDOWN_MS

    /** The servers to compare: the selected one's subscription, when it has two or more. */
    fun candidates(selectedGuid: String?): List<String> {
        val profile = selectedGuid?.let { MmkvManager.decodeServerConfig(it) } ?: return emptyList()
        val subId = profile.subscriptionId
        if (subId.isEmpty() || MmkvManager.decodeSubscription(subId)?.url.isNullOrBlank()) return emptyList()
        val list = MmkvManager.decodeServerList(subId).filter { guid ->
            MmkvManager.decodeServerConfig(guid)?.configType?.let { it != EConfigType.CUSTOM && it != EConfigType.POLICYGROUP } == true
        }
        return if (list.size >= 2) list else emptyList()
    }

    fun manualKey(subscriptionId: String, remarks: String): String = "$subscriptionId\n$remarks"

    fun isManual(guid: String?): Boolean {
        val profile = guid?.let { MmkvManager.decodeServerConfig(it) } ?: return false
        return MmkvManager.decodeSettingsString(KEY_MANUAL) == manualKey(profile.subscriptionId, profile.remarks)
    }

    fun markManual(guid: String) {
        val profile = MmkvManager.decodeServerConfig(guid) ?: return
        MmkvManager.encodeSettings(KEY_MANUAL, manualKey(profile.subscriptionId, profile.remarks))
    }

    fun clearManual() {
        MmkvManager.encodeSettings(KEY_MANUAL, "")
    }
}
