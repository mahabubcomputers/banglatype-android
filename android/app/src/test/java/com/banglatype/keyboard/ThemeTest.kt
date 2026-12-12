package com.banglatype.keyboard

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeTest {
    @Test
    fun textIsReadableOnEveryKeyColour() {
        for ((id, p) in Themes.PALETTES) {
            for ((name, bg) in listOf("key" to p.key, "keyDown" to p.keyDown, "special" to p.special,
                "specialDown" to p.specialDown, "bg" to p.bg)) {
                assertTrue("$id: text on $name", Themes.contrast(p.text, bg) >= 4.5)
            }
            assertTrue("$id: hint on bg", Themes.contrast(p.hint, p.bg) >= 4.5)
        }
    }

    @Test
    fun systemFollowsThePhoneAndUnknownFallsBack() {
        assertEquals("dark", Themes.palette(Themes.SYSTEM, true).id)
        assertEquals("light", Themes.palette(Themes.SYSTEM, false).id)
        assertEquals("green", Themes.palette("green", true).id)
        assertEquals("light", Themes.palette("nonsense", true).id)
        assertEquals(6, Themes.IDS.size)
    }
}
