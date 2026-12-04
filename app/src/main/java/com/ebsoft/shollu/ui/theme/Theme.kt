package com.ebsoft.shollu.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.ebsoft.shollu.data.model.ThemeMode

/**
 * Effective darkness of the resolved [ColorScheme] for [themeMode] given the system dark setting.
 * AMOLED is always dark; every other mode follows the system (NAVY dark mirrors Emerald dark;
 * DYNAMIC below SDK 31 falls back to Emerald). Pure so the JVM suite pins the same contract the
 * Compose root and the fullscreen alarm rely on for icon-appearance decisions.
 */
fun isDarkColorScheme(themeMode: ThemeMode, isSystemDark: Boolean): Boolean =
    isSystemDark || themeMode == ThemeMode.AMOLED

private val EmeraldLightColorScheme = lightColorScheme(
    primary = EmeraldPrimary,
    onPrimary = EmeraldOnPrimary,
    primaryContainer = EmeraldPrimaryContainer,
    onPrimaryContainer = EmeraldOnPrimaryContainer,
    inversePrimary = EmeraldInversePrimary,
    secondary = EmeraldSecondary,
    onSecondary = EmeraldOnSecondary,
    secondaryContainer = EmeraldSecondaryContainer,
    onSecondaryContainer = EmeraldOnSecondaryContainer,
    tertiary = EmeraldGold,
    onTertiary = GoldOnTertiary,
    tertiaryContainer = EmeraldTertiaryContainer,
    onTertiaryContainer = EmeraldOnTertiaryContainer,
    background = EmeraldBackground,
    onBackground = EmeraldOnBackground,
    surface = EmeraldSurface,
    onSurface = EmeraldOnSurface,
    surfaceVariant = EmeraldSurfaceVariant,
    onSurfaceVariant = EmeraldOnSurfaceVariant,
    surfaceTint = EmeraldPrimary,
    inverseSurface = EmeraldInverseSurface,
    inverseOnSurface = EmeraldInverseOnSurface,
    error = LightError,
    onError = LightOnError,
    errorContainer = LightErrorContainer,
    onErrorContainer = LightOnErrorContainer,
    outline = EmeraldOutline,
    outlineVariant = EmeraldOutlineVariant,
    scrim = Color.Black,
    surfaceBright = EmeraldSurfaceBright,
    surfaceDim = EmeraldSurfaceDim,
    surfaceContainer = EmeraldSurfaceContainer,
    surfaceContainerHigh = EmeraldSurfaceContainerHigh,
    surfaceContainerHighest = EmeraldSurfaceContainerHighest,
    surfaceContainerLow = EmeraldSurfaceContainerLow,
    surfaceContainerLowest = EmeraldSurfaceContainerLowest
)

private val EmeraldDarkColorScheme = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = DarkOnPrimary,
    primaryContainer = DarkPrimaryContainer,
    onPrimaryContainer = DarkOnPrimaryContainer,
    inversePrimary = DarkInversePrimary,
    secondary = DarkSecondary,
    onSecondary = DarkOnSecondary,
    secondaryContainer = DarkSecondaryContainer,
    onSecondaryContainer = DarkOnSecondaryContainer,
    tertiary = EmeraldGold,
    onTertiary = GoldOnTertiary,
    tertiaryContainer = DarkTertiaryContainer,
    onTertiaryContainer = DarkOnTertiaryContainer,
    background = DarkBackground,
    onBackground = DarkOnBackground,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    surfaceTint = DarkPrimary,
    inverseSurface = DarkInverseSurface,
    inverseOnSurface = DarkInverseOnSurface,
    error = DarkError,
    onError = DarkOnError,
    errorContainer = DarkErrorContainer,
    onErrorContainer = DarkOnErrorContainer,
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant,
    scrim = Color.Black,
    surfaceBright = DarkSurfaceBright,
    surfaceDim = DarkSurfaceDim,
    surfaceContainer = DarkSurfaceContainer,
    surfaceContainerHigh = DarkSurfaceContainerHigh,
    surfaceContainerHighest = DarkSurfaceContainerHighest,
    surfaceContainerLow = DarkSurfaceContainerLow,
    surfaceContainerLowest = DarkSurfaceContainerLowest
)

private val NavyLightColorScheme = lightColorScheme(
    primary = NavyPrimary,
    onPrimary = NavyOnPrimary,
    primaryContainer = NavyPrimaryContainer,
    onPrimaryContainer = NavyOnPrimaryContainer,
    inversePrimary = NavyInversePrimary,
    secondary = NavySecondary,
    onSecondary = NavyOnSecondary,
    secondaryContainer = NavySecondaryContainer,
    onSecondaryContainer = NavyOnSecondaryContainer,
    tertiary = NavyGold,
    onTertiary = GoldOnTertiary,
    tertiaryContainer = NavyTertiaryContainer,
    onTertiaryContainer = NavyOnTertiaryContainer,
    background = NavyBackground,
    onBackground = NavyOnBackground,
    surface = NavySurface,
    onSurface = NavyOnSurface,
    surfaceVariant = NavySurfaceVariant,
    onSurfaceVariant = NavyOnSurfaceVariant,
    surfaceTint = NavyPrimary,
    inverseSurface = NavyInverseSurface,
    inverseOnSurface = NavyInverseOnSurface,
    error = LightError,
    onError = LightOnError,
    errorContainer = LightErrorContainer,
    onErrorContainer = LightOnErrorContainer,
    outline = NavyOutline,
    outlineVariant = NavyOutlineVariant,
    scrim = Color.Black,
    surfaceBright = NavySurfaceBright,
    surfaceDim = NavySurfaceDim,
    surfaceContainer = NavySurfaceContainer,
    surfaceContainerHigh = NavySurfaceContainerHigh,
    surfaceContainerHighest = NavySurfaceContainerHighest,
    surfaceContainerLow = NavySurfaceContainerLow,
    surfaceContainerLowest = NavySurfaceContainerLowest
)

private val AmoledDarkColorScheme = darkColorScheme(
    primary = AmoledPrimary,
    onPrimary = Color.Black,
    primaryContainer = AmoledPrimaryContainer,
    onPrimaryContainer = AmoledOnPrimaryContainer,
    inversePrimary = AmoledInversePrimary,
    secondary = AmoledSecondary,
    onSecondary = AmoledOnSecondary,
    secondaryContainer = AmoledSecondaryContainer,
    onSecondaryContainer = AmoledOnSecondaryContainer,
    tertiary = AmoledAccentGold,
    onTertiary = GoldOnTertiary,
    tertiaryContainer = AmoledTertiaryContainer,
    onTertiaryContainer = AmoledOnTertiaryContainer,
    background = AmoledBackground,
    onBackground = AmoledOnBackground,
    surface = AmoledSurface,
    onSurface = AmoledOnSurface,
    surfaceVariant = AmoledSurfaceCard,
    onSurfaceVariant = AmoledOnSurfaceVariant,
    surfaceTint = AmoledPrimary,
    inverseSurface = AmoledInverseSurface,
    inverseOnSurface = AmoledInverseOnSurface,
    error = DarkError,
    onError = DarkOnError,
    errorContainer = DarkErrorContainer,
    onErrorContainer = DarkOnErrorContainer,
    outline = AmoledOutline,
    outlineVariant = AmoledOutlineVariant,
    scrim = Color.Black,
    surfaceBright = AmoledSurfaceBright,
    surfaceDim = AmoledSurfaceDim,
    surfaceContainer = AmoledSurfaceContainer,
    surfaceContainerHigh = AmoledSurfaceContainerHigh,
    surfaceContainerHighest = AmoledSurfaceContainerHighest,
    surfaceContainerLow = AmoledSurfaceContainerLow,
    surfaceContainerLowest = AmoledSurfaceContainerLowest
)

/**
 * App theme root. Color roles in [Color.kt]; motion policy in [Motion.kt];
 * shape scale in [Shape.kt] (`SholluShapes`).
 *
 * Confinement policy (issue #15): still-experimental Expressive APIs keep their
 * `@OptIn` inside `ui/theme/Expressive.kt`, never sprayed across screens.
 *
 * Nested-theme exception (issue #15): fullscreen alarm content may pin
 * [MotionScheme.standard()] through the [motionScheme] param — same colors/shapes/type.
 */
@Composable
fun SholluTheme(
    themeMode: ThemeMode = ThemeMode.EMERALD,
    darkTheme: Boolean = isSystemInDarkTheme(),
    motionScheme: MotionScheme? = null,
    systemBarsBackgroundDark: Boolean? = null,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val darkScheme = isDarkColorScheme(themeMode, darkTheme)
    val colorScheme = when (themeMode) {
        ThemeMode.EMERALD -> if (darkScheme) EmeraldDarkColorScheme else EmeraldLightColorScheme
        ThemeMode.NAVY -> if (darkScheme) EmeraldDarkColorScheme else NavyLightColorScheme
        ThemeMode.AMOLED -> AmoledDarkColorScheme
        ThemeMode.DYNAMIC -> {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (darkScheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            } else {
                if (darkScheme) EmeraldDarkColorScheme else EmeraldLightColorScheme
            }
        }
    }

    val resolvedMotion = motionScheme ?: motionSchemeFor(rememberAnimatorDurationScale())

    val barsDark = systemBarsBackgroundDark ?: darkScheme
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            (view.context as? Activity)?.window?.let { window ->
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !barsDark
                controller.isAppearanceLightNavigationBars = !barsDark
            }
        }
    }

    MaterialExpressiveTheme(
        colorScheme = colorScheme,
        motionScheme = resolvedMotion,
        shapes = SholluShapes,
        typography = Typography,
        content = content
    )
}
