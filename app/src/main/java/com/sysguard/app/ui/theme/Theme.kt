package com.sysguard.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import com.sysguard.app.data.AppThemeMode

// Reactive iOS Cupertino palette — switches EVERY screen immediately between Light & Dark
var BgDark by mutableStateOf(Color(0xFF000000))
var SurfaceDark by mutableStateOf(Color(0xFF1C1C1E))
var SurfaceVariantDark by mutableStateOf(Color(0xFF2C2C2E))
var BorderDark by mutableStateOf(Color(0xFF38383A))
var AccentCyan by mutableStateOf(Color(0xFF0A84FF))   // iOS System Blue
var AccentGreen by mutableStateOf(Color(0xFF30D158))  // iOS System Green
var AccentAmber by mutableStateOf(Color(0xFFFF9F0A))  // iOS System Orange
var AccentRed by mutableStateOf(Color(0xFFFF453A))    // iOS System Red
var AccentPurple by mutableStateOf(Color(0xFFBF5AF2)) // iOS System Purple
var TextPrimary by mutableStateOf(Color(0xFFFFFFFF))
var TextSecondary by mutableStateOf(Color(0xFF8E8E93))
var BarBackground by mutableStateOf(Color(0xFF121214))

private fun applyDarkPalette() {
    BgDark = Color(0xFF000000)
    SurfaceDark = Color(0xFF1C1C1E)
    SurfaceVariantDark = Color(0xFF2C2C2E)
    BorderDark = Color(0xFF38383A)
    AccentCyan = Color(0xFF0A84FF)
    AccentGreen = Color(0xFF30D158)
    AccentAmber = Color(0xFFFF9F0A)
    AccentRed = Color(0xFFFF453A)
    AccentPurple = Color(0xFFBF5AF2)
    TextPrimary = Color(0xFFFFFFFF)
    TextSecondary = Color(0xFF8E8E93)
    BarBackground = Color(0xFF121214)
}

private fun applyLightPalette() {
    BgDark = Color(0xFFF2F2F7)
    SurfaceDark = Color(0xFFFFFFFF)
    SurfaceVariantDark = Color(0xFFE5E5EA)
    BorderDark = Color(0xFFC6C6C8)
    AccentCyan = Color(0xFF007AFF)
    AccentGreen = Color(0xFF28CD41)
    AccentAmber = Color(0xFFFF9500)
    AccentRed = Color(0xFFFF3B30)
    AccentPurple = Color(0xFFAF52DE)
    TextPrimary = Color(0xFF000000)
    TextSecondary = Color(0xFF6E6E73)
    BarBackground = Color(0xFFF9F9FB)
}

@Composable
fun SysGuardTheme(
    themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        AppThemeMode.DARK -> true
        AppThemeMode.LIGHT -> false
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    if (isDark) applyDarkPalette() else applyLightPalette()

    val scheme = if (isDark) {
        darkColorScheme(
            primary = AccentCyan,
            onPrimary = Color.White,
            secondary = AccentPurple,
            onSecondary = Color.White,
            background = BgDark,
            onBackground = TextPrimary,
            surface = SurfaceDark,
            onSurface = TextPrimary,
            surfaceVariant = SurfaceVariantDark,
            onSurfaceVariant = TextSecondary,
            error = AccentRed,
            onError = Color.White,
            outline = BorderDark
        )
    } else {
        lightColorScheme(
            primary = AccentCyan,
            onPrimary = Color.White,
            secondary = AccentPurple,
            onSecondary = Color.White,
            background = BgDark,
            onBackground = TextPrimary,
            surface = SurfaceDark,
            onSurface = TextPrimary,
            surfaceVariant = SurfaceVariantDark,
            onSurfaceVariant = TextSecondary,
            error = AccentRed,
            onError = Color.White,
            outline = BorderDark
        )
    }

    MaterialTheme(
        colorScheme = scheme,
        content = content
    )
}
