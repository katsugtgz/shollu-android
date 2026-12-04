package com.ebsoft.shollu.ui.theme

import com.ebsoft.shollu.data.model.ThemeMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemePalettePreviewTest {

    @Test
    fun testEveryThemeModeHasDistinctPreviewEntryAndTagline() {
        ThemeMode.entries.forEach { mode ->
            val light = themePalettePreview(mode, darkTheme = false)
            assertEquals(mode, light.mode)
            assertTrue(light.tagline.isNotBlank())

            val dark = themePalettePreview(mode, darkTheme = true)
            assertEquals(mode, dark.mode)
            assertTrue(dark.tagline.isNotBlank())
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

    @Test
    fun testNavyDarkThemePreviewsEmeraldDarkColorSchemeWhilePreservingLightMode() {
        val navyLight = themePalettePreview(ThemeMode.NAVY, darkTheme = false)
        assertEquals(NavyPrimary, navyLight.primary)
        assertEquals(NavySecondaryContainer, navyLight.secondary)
        assertEquals(NavyGold, navyLight.tertiary)
        assertEquals(NavySurface, navyLight.surface)

        val navyDark = themePalettePreview(ThemeMode.NAVY, darkTheme = true)
        val emeraldDark = themePalettePreview(ThemeMode.EMERALD, darkTheme = true)
        assertEquals(ThemeMode.NAVY, navyDark.mode)
        assertEquals(DarkPrimary, navyDark.primary)
        assertEquals(DarkSecondaryContainer, navyDark.secondary)
        assertEquals(EmeraldGold, navyDark.tertiary)
        assertEquals(DarkSurface, navyDark.surface)
        assertEquals(emeraldDark.primary, navyDark.primary)
        assertEquals(emeraldDark.secondary, navyDark.secondary)
        assertEquals(emeraldDark.tertiary, navyDark.tertiary)
        assertEquals(emeraldDark.surface, navyDark.surface)
    }
}
