package com.v2ray.ang

import com.v2ray.ang.ui.mobile.main.component.PolReferral
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class PolReferralTest {
    @Test fun codes() {
        assertEquals("HOORYA", PolReferral.codeFrom("reality-1-Hoorya|📊∞|⏳28D"))
        assertEquals("HAMED-EMAMI", PolReferral.codeFrom("reality-1-Hamed Emami"))
        assertEquals("POL-002", PolReferral.codeFrom("reality-1-Pol-002"))
        assertNull(PolReferral.codeFrom("reality-1-Trial-001"))
        assertNull(PolReferral.codeFrom("reality-1-رضا"))
        assertNull(PolReferral.codeFrom("some other server"))
        assertNull(PolReferral.codeFrom(null))
    }
}
