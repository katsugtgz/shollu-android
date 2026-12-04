package com.ebsoft.shollu.ui.theme

import androidx.compose.ui.graphics.Color
import com.ebsoft.shollu.data.model.ThemeMode

/** Visual swatch preview metadata for one [ThemeMode] card in the theme picker sheet. */
data class ThemePalettePreview(
    val mode: ThemeMode,
    val primary: Color,
    val secondary: Color,
    val tertiary: Color,
    val surface: Color,
    val tagline: String
)

/** Returns representative swatch colors and a short Indonesian tagline for [mode]. */
fun themePalettePreview(mode: ThemeMode, darkTheme: Boolean = false): ThemePalettePreview = when (mode) {
    ThemeMode.EMERALD -> if (darkTheme) {
        ThemePalettePreview(
            mode = mode,
            primary = DarkPrimary,
            secondary = DarkSecondaryContainer,
            tertiary = EmeraldGold,
            surface = DarkSurface,
            tagline = "Zamrud klasik dengan aksen emas"
        )
    } else {
        ThemePalettePreview(
            mode = mode,
            primary = EmeraldPrimary,
            secondary = EmeraldSecondaryContainer,
            tertiary = EmeraldGold,
            surface = EmeraldSurface,
            tagline = "Zamrud klasik dengan aksen emas"
        )
    }
    ThemeMode.NAVY -> if (darkTheme) {
        ThemePalettePreview(
            mode = mode,
            primary = DarkPrimary,
            secondary = DarkSecondaryContainer,
            tertiary = EmeraldGold,
            surface = DarkSurface,
            tagline = "Biru malam elegan & emas kerajaan"
        )
    } else {
        ThemePalettePreview(
            mode = mode,
            primary = NavyPrimary,
            secondary = NavySecondaryContainer,
            tertiary = NavyGold,
            surface = NavySurface,
            tagline = "Biru malam elegan & emas kerajaan"
        )
    }
    ThemeMode.AMOLED -> ThemePalettePreview(
        mode = mode,
        primary = AmoledPrimary,
        secondary = AmoledSecondaryContainer,
        tertiary = AmoledAccentGold,
        surface = AmoledBackground,
        tagline = "Selalu gelap · hemat layar OLED"
    )
    ThemeMode.DYNAMIC -> if (darkTheme) {
        ThemePalettePreview(
            mode = mode,
            primary = DarkPrimary,
            secondary = DarkPrimaryContainer,
            tertiary = EmeraldGold,
            surface = DarkSurfaceContainerHigh,
            tagline = "Mengikuti warna wallpaper Android"
        )
    } else {
        ThemePalettePreview(
            mode = mode,
            primary = EmeraldPrimary,
            secondary = EmeraldPrimaryContainer,
            tertiary = EmeraldTertiary,
            surface = EmeraldSurfaceContainerHigh,
            tagline = "Mengikuti warna wallpaper Android"
        )
    }
}
