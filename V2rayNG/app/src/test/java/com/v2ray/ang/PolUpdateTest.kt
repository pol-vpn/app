package com.v2ray.ang

import com.v2ray.ang.handler.PolUpdate
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test

class PolUpdateTest {
    @Test fun versions() {
        assertTrue(PolUpdate.isNewer("1.0.5", "1.0.4"))
        assertTrue(PolUpdate.isNewer("1.0.10", "1.0.9"))
        assertTrue(PolUpdate.isNewer("1.1", "1.0.9"))
        assertTrue(PolUpdate.isNewer("1.1.1", "1.0.10"))
        assertTrue(PolUpdate.isNewer("1.2.0", "1.1.9"))
        assertFalse(PolUpdate.isNewer("1.0.5", "1.0.5"))
        assertFalse(PolUpdate.isNewer("1.0.4", "1.0.5"))
        assertFalse(PolUpdate.isNewer("junk", "1.0.5"))
    }
    @Test fun location() {
        assertEquals("1.0.4", PolUpdate.versionFrom("https://github.com/pol-vpn/app/releases/tag/v1.0.4"))
        assertNull(PolUpdate.versionFrom("https://example.com/releases/tag/v9.9.9"))
        assertNull(PolUpdate.versionFrom("https://github.com/pol-vpn/app/releases"))
        assertNull(PolUpdate.versionFrom(null))
    }
}
