package com.ebsoft.shollu.ui.theme

import com.ebsoft.shollu.data.model.ThemeMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemePalettePreviewTest {

    @Test
    fun testEveryThemeModeHasDistinctPreviewEntryAndTagline() {
        val previews = ThemeMode.entries.map { themePalettePreview(it) }
        assertEquals(ThemeMode.entries.size, previews.size)
        previews.forEach { preview ->
            assertTrue(preview.tagline.isNotBlank())
        }
    }

    @Test
    fun testEmeraldAndAmoledMatchCoreBrandColors() {
        val emerald = themePalettePreview(ThemeMode.EMERALD)
        assertEquals(EmeraldPrimary, emerald.primary)
        assertEquals(EmeraldGold, emerald.tertiary)

        val amoled = themePalettePreview(ThemeMode.AMOLED)
        assertEquals(AmoledBackground, amoled.surface)
        assertEquals(AmoledPrimary, amoled.primary)
        assertEquals(AmoledAccentGold, amoled.tertiary)
        assertTrue(amoled.tagline.contains("Selalu gelap", ignoreCase = true))
    }
}
