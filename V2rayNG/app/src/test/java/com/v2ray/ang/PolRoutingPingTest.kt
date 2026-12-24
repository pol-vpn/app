package com.v2ray.ang

import com.v2ray.ang.enums.RoutingType
import com.v2ray.ang.handler.PolRouting
import com.v2ray.ang.ui.mobile.main.component.PolPingLevel
import com.v2ray.ang.ui.mobile.main.component.polPingLevel
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.File

class PolRoutingPingTest {

    @Test
    fun `Iran preset is written on new installs and once on old ones`() {
        assertTrue(PolRouting.needsIranPreset(noRulesYet = true, alreadyApplied = false))
        assertTrue(PolRouting.needsIranPreset(noRulesYet = false, alreadyApplied = false))
        assertFalse(PolRouting.needsIranPreset(noRulesYet = false, alreadyApplied = true))
    }

    @Test
    fun `Iran preset sends Iranian domains and IPs direct`() {
        val file = listOf("src/main/assets", "app/src/main/assets")
            .map { File(it, RoutingType.WHITE_IRAN.fileName) }
            .first { it.exists() }
        val text = file.readText()
        assertTrue(text.contains("\"domain:ir\""))
        assertTrue(text.contains("\"geosite:category-ir\""))
        assertTrue(text.contains("\"geoip:ir\""))
        assertFalse(text.contains("geoip:cn"))
    }

    @Test
    fun `1_0_10 counts as newer than 1_0_9`() {
        assertTrue(com.v2ray.ang.handler.PolUpdate.isNewer("1.0.10", "1.0.9"))
        assertFalse(com.v2ray.ang.handler.PolUpdate.isNewer("1.0.9", "1.0.10"))
    }

    @Test
    fun `ping levels`() {
        assertEquals(PolPingLevel.GOOD, polPingLevel(350))
        assertEquals(PolPingLevel.GOOD, polPingLevel(800))
        assertEquals(PolPingLevel.OK, polPingLevel(801))
        assertEquals(PolPingLevel.OK, polPingLevel(1500))
        assertEquals(PolPingLevel.SLOW, polPingLevel(3000))
    }
}
