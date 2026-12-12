package com.pixora.app.core.design

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Brand Core Tokens (from PIXORA Stitch Design System)
val PixoraBrandBlue = Color(0xFF2563EB)
val PixoraBrandViolet = Color(0xFF7C3AED)
val PixoraBrandNavy = Color(0xFF0B1120)
val PixoraOnBrandGradient = Color(0xFFFFFFFF)

// Semantic Success Tokens (from Stitch Toasts & Restore Success Modals)
val PixoraToastSuccessContainer = Color(0xFF134E3A)
val PixoraToastSuccessOnContainer = Color(0xFF6EE7B7)
val PixoraRestoreSuccessContainer = Color(0xFF064E3B)
val PixoraRestoreSuccessAccent = Color(0xFF047857)

// Dynamic Welcome Card Time-of-Day Palettes
// Morning (05:00 - 11:59)
val WelcomeMorningStart = Color(0xFF2563EB)
val WelcomeMorningMid = Color(0xFF4F46E5)
val WelcomeMorningEnd = Color(0xFF7C3AED)

// Afternoon (12:00 - 16:59)
val WelcomeAfternoonStart = Color(0xFF1D4ED8)
val WelcomeAfternoonMid = Color(0xFF6366F1)
val WelcomeAfternoonEnd = Color(0xFF8B5CF6)

// Evening (17:00 - 20:59)
val WelcomeEveningStart = Color(0xFF312E81)
val WelcomeEveningMid = Color(0xFF6D28D9)
val WelcomeEveningEnd = Color(0xFF9333EA)

// Night (21:00 - 04:59)
val WelcomeNightStart = Color(0xFF0F172A)
val WelcomeNightMid = Color(0xFF1E1B4B)
val WelcomeNightEnd = Color(0xFF4C1D95)

// Storage Manager Pie / Donut Chart Harmonious Palette
val StorageChartBlue = Color(0xFF2563EB)
val StorageChartViolet = Color(0xFF7C3AED)
val StorageChartIndigo = Color(0xFF4F46E5)
val StorageChartCyan = Color(0xFF06B6D4)
val StorageChartTeal = Color(0xFF14B8A6)
val StorageChartOrchid = Color(0xFFA855F7)
val StorageChartSky = Color(0xFF3B82F6)
val StorageChartFuchsia = Color(0xFFD946EF)
val StorageChartUncategorized = Color(0xFF6366F1)
val StorageChartAppData = Color(0xFF64748B)

val PixoraStorageChartPalette: List<Color> = listOf(
    StorageChartBlue,
    StorageChartViolet,
    StorageChartCyan,
    StorageChartIndigo,
    StorageChartTeal,
    StorageChartOrchid,
    StorageChartSky,
    StorageChartFuchsia,
)

// Developer Info Dynamic Button Gradient Tokens
val DeveloperGitHubStart = Color(0xFF1E293B)   // Deep Obsidian Slate
val DeveloperGitHubMid = Color(0xFF312E81)     // Carbon Indigo
val DeveloperGitHubEnd = Color(0xFF0F172A)     // Midnight Zinc

val DeveloperLinkTreeStart = Color(0xFF059669) // Emerald Green
val DeveloperLinkTreeMid = Color(0xFF10B981)   // Vibrant Mint-Teal
val DeveloperLinkTreeEnd = Color(0xFF0D9488)   // Deep Teal-Cyan

// Light Theme Tokens (exact hex match from Stitch HTML)
val LightPrimary = Color(0xFF0037B0)
val LightOnPrimary = Color(0xFFFFFFFF)
val LightPrimaryContainer = Color(0xFF1D4ED8)
val LightOnPrimaryContainer = Color(0xFFCAD3FF)
val LightSecondary = Color(0xFF712EDD)
val LightOnSecondary = Color(0xFFFFFFFF)
val LightSecondaryContainer = Color(0xFF8B4EF7)
val LightOnSecondaryContainer = Color(0xFFFFFBFF)
val LightTertiary = Color(0xFF7F2500)
val LightOnTertiary = Color(0xFFFFFFFF)
val LightTertiaryContainer = Color(0xFFA73400)
val LightOnTertiaryContainer = Color(0xFFFFC9B7)
val LightError = Color(0xFFBA1A1A)
val LightOnError = Color(0xFFFFFFFF)
val LightErrorContainer = Color(0xFFFFDAD6)
val LightOnErrorContainer = Color(0xFF93000A)
val LightBackground = Color(0xFFFBF8FF)
val LightOnBackground = Color(0xFF141937)
val LightSurface = Color(0xFFFBF8FF)
val LightSurfaceDim = Color(0xFFD3D8FF)
val LightSurfaceBright = Color(0xFFFBF8FF)
val LightSurfaceContainerLowest = Color(0xFFFFFFFF)
val LightSurfaceContainerLow = Color(0xFFF3F2FF)
val LightSurfaceContainer = Color(0xFFECECFF)
val LightSurfaceContainerHigh = Color(0xFFE5E6FF)
val LightSurfaceContainerHighest = Color(0xFFDEE1FF)
val LightOnSurface = Color(0xFF141937)
val LightSurfaceVariant = Color(0xFFE0E1F4)
val LightOnSurfaceVariant = Color(0xFF434655)
val LightOutline = Color(0xFF747686)
val LightOutlineVariant = Color(0xFFC4C5D7)
val LightInverseSurface = Color(0xFF292E4D)
val LightInverseOnSurface = Color(0xFFF0EFFF)
val LightInversePrimary = Color(0xFFB7C4FF)

// Dark Theme Tokens (Default Obsidian Navy — exact hex match from Stitch HTML)
val DarkPrimary = Color(0xFF93C5FD)
val DarkOnPrimary = Color(0xFF0B1120)
val DarkPrimaryContainer = Color(0xFF3B82F6)
val DarkOnPrimaryContainer = Color(0xFFF8FAFC)
val DarkSecondary = Color(0xFFC4B5FD)
val DarkOnSecondary = Color(0xFF0B1120)
val DarkSecondaryContainer = Color(0xFF8B5CF6)
val DarkOnSecondaryContainer = Color(0xFFF8FAFC)
val DarkTertiary = Color(0xFFFDBA74)
val DarkOnTertiary = Color(0xFF431407)
val DarkTertiaryContainer = Color(0xFF9A3412)
val DarkOnTertiaryContainer = Color(0xFFFFEDD5)
val DarkError = Color(0xFFFCA5A5)
val DarkOnError = Color(0xFF450A0A)
val DarkErrorContainer = Color(0xFF7F1D1D)
val DarkOnErrorContainer = Color(0xFFFEE2E2)
val DarkBackground = Color(0xFF0B1120)
val DarkOnBackground = Color(0xFFF8FAFC)
val DarkSurface = Color(0xFF0B1120)
val DarkSurfaceDim = Color(0xFF070B16)
val DarkSurfaceBright = Color(0xFF1E293B)
val DarkSurfaceContainerLowest = Color(0xFF0F172A)
val DarkSurfaceContainerLow = Color(0xFF162032)
val DarkSurfaceContainer = Color(0xFF1E293B)
val DarkSurfaceContainerHigh = Color(0xFF263349)
val DarkSurfaceContainerHighest = Color(0xFF334155)
val DarkOnSurface = Color(0xFFF8FAFC)
val DarkSurfaceVariant = Color(0xFF1E293B)
val DarkOnSurfaceVariant = Color(0xFF94A3B8)
val DarkOutline = Color(0xFF64748B)
val DarkOutlineVariant = Color(0xFF2A374C)
val DarkInverseSurface = Color(0xFFF8FAFC)
val DarkInverseOnSurface = Color(0xFF0F172A)
val DarkInversePrimary = Color(0xFF3B82F6)

val PixoraLightColorScheme = lightColorScheme(
    primary = LightPrimary,
    onPrimary = LightOnPrimary,
    primaryContainer = LightPrimaryContainer,
    onPrimaryContainer = LightOnPrimaryContainer,
    secondary = LightSecondary,
    onSecondary = LightOnSecondary,
    secondaryContainer = LightSecondaryContainer,
    onSecondaryContainer = LightOnSecondaryContainer,
    tertiary = LightTertiary,
    onTertiary = LightOnTertiary,
    tertiaryContainer = LightTertiaryContainer,
    onTertiaryContainer = LightOnTertiaryContainer,
    error = LightError,
    onError = LightOnError,
    errorContainer = LightErrorContainer,
    onErrorContainer = LightOnErrorContainer,
    background = LightBackground,
    onBackground = LightOnBackground,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    surfaceTint = LightPrimary,
    inverseSurface = LightInverseSurface,
    inverseOnSurface = LightInverseOnSurface,
    inversePrimary = LightInversePrimary,
    outline = LightOutline,
    outlineVariant = LightOutlineVariant,
    surfaceDim = LightSurfaceDim,
    surfaceBright = LightSurfaceBright,
    surfaceContainerLowest = LightSurfaceContainerLowest,
    surfaceContainerLow = LightSurfaceContainerLow,
    surfaceContainer = LightSurfaceContainer,
    surfaceContainerHigh = LightSurfaceContainerHigh,
    surfaceContainerHighest = LightSurfaceContainerHighest,
)

val PixoraDarkColorScheme = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = DarkOnPrimary,
    primaryContainer = DarkPrimaryContainer,
    onPrimaryContainer = DarkOnPrimaryContainer,
    secondary = DarkSecondary,
    onSecondary = DarkOnSecondary,
    secondaryContainer = DarkSecondaryContainer,
    onSecondaryContainer = DarkOnSecondaryContainer,
    tertiary = DarkTertiary,
    onTertiary = DarkOnTertiary,
    tertiaryContainer = DarkTertiaryContainer,
    onTertiaryContainer = DarkOnTertiaryContainer,
    error = DarkError,
    onError = DarkOnError,
    errorContainer = DarkErrorContainer,
    onErrorContainer = DarkOnErrorContainer,
    background = DarkBackground,
    onBackground = DarkOnBackground,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    surfaceTint = DarkPrimary,
    inverseSurface = DarkInverseSurface,
    inverseOnSurface = DarkInverseOnSurface,
    inversePrimary = DarkInversePrimary,
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant,
    surfaceDim = DarkSurfaceDim,
    surfaceBright = DarkSurfaceBright,
    surfaceContainerLowest = DarkSurfaceContainerLowest,
    surfaceContainerLow = DarkSurfaceContainerLow,
    surfaceContainer = DarkSurfaceContainer,
    surfaceContainerHigh = DarkSurfaceContainerHigh,
    surfaceContainerHighest = DarkSurfaceContainerHighest,
)

@Immutable
data class PixoraExtendedColors(
    val brandBlue: Color = PixoraBrandBlue,
    val brandViolet: Color = PixoraBrandViolet,
    val brandNavy: Color = PixoraBrandNavy,
    val onBrandGradient: Color = PixoraOnBrandGradient,
    val welcomeEndStop: Color = DarkSecondaryContainer,
    val toastSuccessContainer: Color = PixoraToastSuccessContainer,
    val toastSuccessOnContainer: Color = PixoraToastSuccessOnContainer,
    val restoreSuccessContainer: Color = PixoraRestoreSuccessContainer,
    val restoreSuccessAccent: Color = PixoraRestoreSuccessAccent,
    val cardAccentBorder: Color = PixoraBrandBlue.copy(alpha = 0.35f),
    val navPillBorder: Color = PixoraBrandBlue.copy(alpha = 0.30f),
    val isDark: Boolean = true,
)

val LightPixoraExtendedColors = PixoraExtendedColors(
    welcomeEndStop = LightSecondaryContainer,
    isDark = false,
)

val DarkPixoraExtendedColors = PixoraExtendedColors(
    welcomeEndStop = DarkSecondaryContainer,
    isDark = true,
)

val LocalPixoraExtendedColors = staticCompositionLocalOf { DarkPixoraExtendedColors }
