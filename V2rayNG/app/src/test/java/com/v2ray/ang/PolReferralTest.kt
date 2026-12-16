package com.v2ray.ang

import com.v2ray.ang.ui.mobile.main.component.PolReferral
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class PolReferralTest {
    @Test fun codes() {
        assertEquals("HOORYA", PolReferral.codeFrom("reality-1-Hoorya|📊∞|⏳28D"))
        assertEquals("NAME-FAMILY", PolReferral.codeFrom("reality-1-Name Family"))
        assertEquals("POL-002", PolReferral.codeFrom("reality-1-Pol-002"))
        assertNull(PolReferral.codeFrom("reality-1-Trial-001"))
        assertNull(PolReferral.codeFrom("reality-1-Pol-003-Test|📊2GB"))
        assertEquals("POL-004-NAME", PolReferral.codeFrom("reality-1-Pol-004-Name|📊∞"))
        assertEquals("Pol-004-Name", PolReferral.displayName("reality-1-Pol-004-Name|📊∞|⏳28D"))
        assertEquals("my server", PolReferral.displayName("my server"))
        assertEquals("", PolReferral.displayName(null))
        assertNull(PolReferral.codeFrom("reality-1-رضا"))
        assertNull(PolReferral.codeFrom("some other server"))
        assertNull(PolReferral.codeFrom(null))
    }
}
