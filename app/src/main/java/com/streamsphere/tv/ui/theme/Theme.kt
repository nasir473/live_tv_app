package com.streamsphere.tv.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object TvColors {
    // Light-first palette matching StreamSphere web UI
    val Background = Color(0xFFF4F6FB)
    val Surface = Color(0xFFFFFFFF)
    val SurfaceElevated = Color(0xFFEEF2F7)
    val CardBg = Color(0xFFFFFFFF)

    // Keep channel logo boxes dark slate so white/transparent broadcaster logos stay crisp
    val LogoBoxStart = Color(0xFF253044)
    val LogoBoxEnd = Color(0xFF161E2E)

    val Accent = Color(0xFF4F46E5)
    val AccentBright = Color(0xFF4338CA)
    val AccentSoft = Color(0xFFE0E7FF)
    val AccentSoftText = Color(0xFF3730A3)

    val TextPrimary = Color(0xFF0F172A)
    val TextSecondary = Color(0xFF475569)
    val TextMuted = Color(0xFF64748B)

    val LiveGreen = Color(0xFF059669)
    val OfflineRed = Color(0xFFDC2626)
    val FavoritePink = Color(0xFFE11D48)
    val BorderSubtle = Color(0xFFE2E8F0)
    val BorderStrong = Color(0xFFCBD5E1)

    // Cinema-dark surfaces reserved for fullscreen video player & overlays
    val PlayerSurface = Color(0xFF0F172A)
    val PlayerCard = Color(0xFF151E30)
    val PlayerElevated = Color(0xFF1E293B)
    val PlayerBorder = Color(0xFF2A3955)
    val PlayerText = Color(0xFFF8FAFC)
    val PlayerTextSecondary = Color(0xFF94A3B8)
}

private val AppLightScheme = lightColorScheme(
    primary = TvColors.Accent,
    onPrimary = Color.White,
    primaryContainer = TvColors.AccentSoft,
    onPrimaryContainer = TvColors.AccentSoftText,
    secondary = Color(0xFF0284C7),
    onSecondary = Color.White,
    background = TvColors.Background,
    onBackground = TvColors.TextPrimary,
    surface = TvColors.Surface,
    onSurface = TvColors.TextPrimary,
    surfaceVariant = TvColors.SurfaceElevated,
    onSurfaceVariant = TvColors.TextSecondary,
    error = TvColors.OfflineRed,
)

@Composable
fun StreamSphereTvTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AppLightScheme,
        content = content,
    )
}
