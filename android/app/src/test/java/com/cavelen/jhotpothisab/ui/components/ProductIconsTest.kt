package com.cavelen.jhotpothisab.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ProductIconsTest {
    @Test
    fun sameProductMatchesInBanglaEnglishAndTransliteration() {
        for (name in listOf("ডিম", "dim", "EGG", "Farm eggs")) {
            assertEquals(name, "🥚", ProductIcons.find(name))
        }
        assertEquals("🥛", ProductIcons.find("গুঁড়া দুধ"))
        assertNull(ProductIcons.find("Acme ZX900"))
    }
}
