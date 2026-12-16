package com.v2ray.ang

import com.v2ray.ang.handler.PolApps
import com.v2ray.ang.handler.PolAppsMode
import com.v2ray.ang.handler.SubscriptionInfoParser
import com.v2ray.ang.ui.mobile.main.component.polContacts
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.util.Base64

class PolQuickAccessTest {
    private val telegram = "https://t.me/Polapp724"
    private val imo = "+31684285698"
    private val email = "mailto:polapp724@gmail.com"

    @Test
    fun `suggestions only contain installed apps of the right kind`() {
        val installed = listOf("com.instagram.android", "ir.divar", "cab.snapp.passenger", "com.example.notes")
        assertEquals(setOf("com.instagram.android"), PolApps.suggested(PolAppsMode.ONLY, installed))
        assertEquals(setOf("ir.divar", "cab.snapp.passenger"), PolApps.suggested(PolAppsMode.EXCEPT, installed))
        assertTrue(PolApps.suggested(PolAppsMode.ALL, installed).isEmpty())
        assertFalse(PolApps.isIranian("com.irobot.home"))
    }

    @Test
    fun `contacts default to Pol's own addresses`() {
        val contacts = polContacts(null, telegram, imo, email)
        assertEquals(listOf("@Polapp724", imo, "polapp724@gmail.com"), contacts.map { it.detail })
        assertEquals(listOf(telegram, "imo:$imo", email), contacts.map { it.url })
    }

    @Test
    fun `panel link replaces its own kind or is added`() {
        assertEquals("@other", polContacts("https://t.me/other/", telegram, imo, email).first().detail)
        assertEquals("@other", polContacts("tg://resolve?domain=other", telegram, imo, email).first().detail)
        assertEquals("a@b.com", polContacts("mailto:a@b.com", telegram, imo, email)[2].detail)
        assertEquals(4, polContacts("https://example.com/help", telegram, imo, email).size)
    }

    @Test
    fun `announcement is decoded and limited`() {
        val decode = { s: String -> String(Base64.getDecoder().decode(s)) }
        val header = "base64:" + Base64.getEncoder().encodeToString("سلام\nخبر تازه".toByteArray())
        assertEquals("سلام\nخبر تازه", SubscriptionInfoParser.parse(null, null, null, null, header, decode)?.announce)
        assertNull(SubscriptionInfoParser.parse(null, null, null, null, "  ", decode))
        assertEquals(500, SubscriptionInfoParser.parse(null, null, null, null, "x".repeat(900), decode)?.announce?.length)
    }
}
