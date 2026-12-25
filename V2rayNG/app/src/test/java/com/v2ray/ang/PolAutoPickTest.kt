package com.v2ray.ang

import com.v2ray.ang.enums.EConfigType
import com.v2ray.ang.handler.PolAutoPick
import com.v2ray.ang.handler.PolAutoPick.Route
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class PolAutoPickTest {

    // The account's two ways, in subscription order: CDN first, Reality second.
    private val cdn = "cdn"
    private val reality = "reality"
    private val order = listOf(cdn, reality)

    @Test
    fun `Reality and Hysteria are the fast way, the CDN is the reliable way`() {
        assertEquals(Route.FAST, PolAutoPick.routeOf(EConfigType.VLESS, "reality"))
        assertEquals(Route.FAST, PolAutoPick.routeOf(EConfigType.HYSTERIA2, "tls"))
        assertEquals(Route.RELIABLE, PolAutoPick.routeOf(EConfigType.VLESS, "tls"))
        assertEquals(Route.RELIABLE, PolAutoPick.routeOf(EConfigType.VLESS, null))
    }

    @Test
    fun `the working server with the lowest delay wins`() {
        // Hamed: both answer, Reality is much faster.
        assertEquals(reality, PolAutoPick.choose(cdn, order, mapOf(cdn to 900L, reality to 250L), manual = false))
    }

    @Test
    fun `a server that does not answer is never chosen`() {
        // Zohreh: Reality connects but passes no data, so its test fails.
        assertEquals(cdn, PolAutoPick.choose(reality, order, mapOf(cdn to 700L, reality to -1L), manual = false))
        assertEquals(cdn, PolAutoPick.choose(reality, order, mapOf(cdn to 700L), manual = false))
    }

    @Test
    fun `nothing answers - keep the current server`() {
        assertNull(PolAutoPick.choose(cdn, order, mapOf(cdn to -1L, reality to -1L), manual = false))
        assertNull(PolAutoPick.choose(cdn, order, emptyMap(), manual = false))
    }

    @Test
    fun `the current server stays when it is only a little slower`() {
        assertEquals(cdn, PolAutoPick.choose(cdn, order, mapOf(cdn to 400L, reality to 300L), manual = false))
        assertEquals(reality, PolAutoPick.choose(cdn, order, mapOf(cdn to 500L, reality to 300L), manual = false))
    }

    @Test
    fun `a hand-picked server is kept while it works, and left when it stops`() {
        assertEquals(cdn, PolAutoPick.choose(cdn, order, mapOf(cdn to 1400L, reality to 200L), manual = true))
        assertEquals(reality, PolAutoPick.choose(cdn, order, mapOf(cdn to -1L, reality to 200L), manual = true))
    }

    @Test
    fun `equal delays go to the earlier server of the list`() {
        assertEquals(cdn, PolAutoPick.choose(null, order, mapOf(cdn to 300L, reality to 300L), manual = false))
    }

    @Test
    fun `waiting ends when all answered, after the grace time, or at the deadline`() {
        val start = 1_000L
        assertTrue(PolAutoPick.isSettled(2, 2, start, start + 200, start + 300))
        assertFalse(PolAutoPick.isSettled(2, 1, start, null, start + 3000))
        assertFalse(PolAutoPick.isSettled(2, 1, start, start + 500, start + 500 + PolAutoPick.GRACE_MS - 1))
        assertTrue(PolAutoPick.isSettled(2, 1, start, start + 500, start + 500 + PolAutoPick.GRACE_MS))
        assertTrue(PolAutoPick.isSettled(2, 0, start, null, start + PolAutoPick.DEADLINE_MS))
    }

    @Test
    fun `wait time is the nearer of grace and deadline, never negative`() {
        val start = 0L
        assertEquals(PolAutoPick.DEADLINE_MS, PolAutoPick.waitLeft(start, null, start))
        assertEquals(PolAutoPick.GRACE_MS, PolAutoPick.waitLeft(start, 1000L, 1000L))
        assertEquals(0L, PolAutoPick.waitLeft(start, null, start + PolAutoPick.DEADLINE_MS + 5))
    }

    @Test
    fun `no second automatic switch inside the cooldown`() {
        assertTrue(PolAutoPick.failoverAllowed(0L, 5_000L))
        assertFalse(PolAutoPick.failoverAllowed(10_000L, 10_000L + PolAutoPick.FAILOVER_COOLDOWN_MS - 1))
        assertTrue(PolAutoPick.failoverAllowed(10_000L, 10_000L + PolAutoPick.FAILOVER_COOLDOWN_MS))
    }

    @Test
    fun `a hand choice is remembered by account and name, not by the id that changes on update`() {
        assertEquals("sub1\nپل-ریلیتی", PolAutoPick.manualKey("sub1", "پل-ریلیتی"))
    }
}
