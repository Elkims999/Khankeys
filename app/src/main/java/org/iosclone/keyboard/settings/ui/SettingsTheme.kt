package org.iosclone.keyboard.settings.ui

import android.app.Activity
import android.graphics.Color as AndroidColor
import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

/** Explicit app-wide dark/light override provided by [IOSSettingsTheme]. */
val LocalAppDarkTheme = staticCompositionLocalOf<Boolean?> { null }

/** Returns the active app UI theme, respecting user's persisted Sun/Moon toggle first. */
@Composable
fun isAppDarkTheme(): Boolean = LocalAppDarkTheme.current ?: isSystemInDarkTheme()

/** Resolves stored preference ("system", "light", "dark") against system dark theme. */
fun resolveAppDarkMode(mode: String, systemDark: Boolean): Boolean = when (mode) {
    "dark" -> true
    "light" -> false
    else -> systemDark
}

val IOSGreen = Color(0xFF34C759)
/**
 * Liquid Glass Settings accent: crisp iOS green (#34C759) matching the reference toggle switches.
 */
val IOSBlue = Color(0xFF34C759)
val IOSBlueDark = Color(0xFF30D158)

/** Accent for active switches, selected controls, and primary buttons. */
fun glassAccent(dark: Boolean): Color = if (dark) IOSBlueDark else IOSBlue

/** Frosted translucent Liquid Glass card surfaces matching both reference designs. */
fun glassCard(dark: Boolean): Color = if (dark) Color(0xCC1B1B24) else Color(0xECFFFFFF)
fun glassEdge(dark: Boolean): Color = if (dark) Color(0x2EFFFFFF) else Color(0xFFFFFFFF)
fun glassCapsule(dark: Boolean): Color = if (dark) Color(0x30787880) else Color(0x16000000)

val IOSLightBackground = Color(0xFFF3F3F8)
val IOSLightCardBackground = Color(0xECFFFFFF)
val IOSLightSeparator = Color(0xFFE2E2EA)
val IOSLightText = Color(0xFF141418)
val IOSLightTextSecondary = Color(0xFF6B6B78)

val IOSDarkBackground = Color(0xFF0A0A0F)
val IOSDarkCardBackground = Color(0xCC1B1B24)
val IOSDarkSeparator = Color(0xFF2E2E3A)
val IOSDarkText = Color(0xFFFFFFFF)
val IOSDarkTextSecondary = Color(0xFFA2A2B4)

@Composable
fun IOSSettingsTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val animSpec = tween<Color>(durationMillis = 360, easing = FastOutSlowInEasing)
    val primary by animateColorAsState(if (darkTheme) IOSBlueDark else IOSBlue, animSpec, label = "themePrimary")
    val bg by animateColorAsState(if (darkTheme) IOSDarkBackground else IOSLightBackground, animSpec, label = "themeBg")
    val surface by animateColorAsState(if (darkTheme) IOSDarkCardBackground else IOSLightCardBackground, animSpec, label = "themeSurface")
    val onBg by animateColorAsState(if (darkTheme) IOSDarkText else IOSLightText, animSpec, label = "themeOnBg")

    val colorScheme = if (darkTheme) {
        darkColorScheme(
            primary = primary,
            background = bg,
            surface = surface,
            onPrimary = Color.White,
            onBackground = onBg,
            onSurface = onBg
        )
    } else {
        lightColorScheme(
            primary = primary,
            background = bg,
            surface = surface,
            onPrimary = Color.White,
            onBackground = onBg,
            onSurface = onBg
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !darkTheme
            controller.isAppearanceLightNavigationBars = !darkTheme
            // Ensure edge-to-edge transparency on Android 8–14 without deprecated calls on API 35+
            if (Build.VERSION.SDK_INT < 35) {
                @Suppress("DEPRECATION")
                window.statusBarColor = AndroidColor.TRANSPARENT
                @Suppress("DEPRECATION")
                window.navigationBarColor = AndroidColor.TRANSPARENT
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                window.isNavigationBarContrastEnforced = false
            }
        }
    }

    CompositionLocalProvider(LocalAppDarkTheme provides darkTheme) {
        MaterialTheme(
            colorScheme = colorScheme,
            content = content
        )
    }
}
