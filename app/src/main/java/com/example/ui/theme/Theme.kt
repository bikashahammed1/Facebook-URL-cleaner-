package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.domain.AppThemePreset

@Immutable
data class CosmicPalette(
    val preset: AppThemePreset,
    val background: Color,
    val cardBg: Color,
    val cardElevated: Color,
    val inputBg: Color,
    val primary: Color,
    val secondary: Color,
    val accent: Color,
    val borderStart: Color,
    val borderEnd: Color,
    val navBarBg: Color,
    val gradientStart: Color,
    val gradientMid: Color,
    val gradientEnd: Color,
    val textPrimary: Color = CosmicTextPrimary,
    val textSecondary: Color = CosmicTextSecondary,
    val textMuted: Color = CosmicTextMuted,
    val success: Color = StatusSuccess,
    val failed: Color = StatusFailed,
    val duplicate: Color = StatusDuplicate,
    val glowIntensity: Float = 0.75f,
    val wallpaperOpacity: Float = 0.8f,
    val animationsEnabled: Boolean = true,
)

fun paletteFor(
    preset: AppThemePreset,
    wallpaperOpacity: Float = 0.8f,
    glowIntensity: Float = 0.75f,
    animationsEnabled: Boolean = true,
): CosmicPalette {
    val base = when (preset) {
        AppThemePreset.DARK_COSMIC -> CosmicPalette(
            preset = preset,
            background = CosmicBg,
            cardBg = CosmicCardBg,
            cardElevated = CosmicCardElevated,
            inputBg = CosmicInputBg,
            primary = CosmicBlue,
            secondary = CosmicPurple,
            accent = CosmicCyan,
            borderStart = CosmicPurple,
            borderEnd = CosmicCyan,
            navBarBg = Color(0xE807091E),
            gradientStart = Color(0xFF9333EA),
            gradientMid = Color(0xFF3B82F6),
            gradientEnd = Color(0xFF00E5FF),
        )
        AppThemePreset.PURPLE_GALAXY -> CosmicPalette(
            preset = preset,
            background = PurpleGalaxyBg,
            cardBg = PurpleGalaxyCard,
            cardElevated = Color(0xD9231048),
            inputBg = Color(0xD9120628),
            primary = PurpleGalaxyPrimary,
            secondary = PurpleGalaxySecondary,
            accent = PurpleGalaxyAccent,
            borderStart = PurpleGalaxySecondary,
            borderEnd = PurpleGalaxyAccent,
            navBarBg = Color(0xE80E0521),
            gradientStart = Color(0xFF7E22CE),
            gradientMid = Color(0xFFA855F7),
            gradientEnd = Color(0xFFE879F9),
        )
        AppThemePreset.BLUE_NEBULA -> CosmicPalette(
            preset = preset,
            background = BlueNebulaBg,
            cardBg = BlueNebulaCard,
            cardElevated = Color(0xD90E224C),
            inputBg = Color(0xD9061026),
            primary = BlueNebulaPrimary,
            secondary = BlueNebulaSecondary,
            accent = BlueNebulaAccent,
            borderStart = BlueNebulaSecondary,
            borderEnd = BlueNebulaAccent,
            navBarBg = Color(0xE8050D22),
            gradientStart = Color(0xFF1D4ED8),
            gradientMid = Color(0xFF2563EB),
            gradientEnd = Color(0xFF38BDF8),
        )
        AppThemePreset.CYAN_NEON -> CosmicPalette(
            preset = preset,
            background = CyanNeonBg,
            cardBg = CyanNeonCard,
            cardElevated = Color(0xD90B2C3B),
            inputBg = Color(0xD904161E),
            primary = CyanNeonPrimary,
            secondary = CyanNeonSecondary,
            accent = CyanNeonAccent,
            borderStart = CyanNeonSecondary,
            borderEnd = CyanNeonPrimary,
            navBarBg = Color(0xE8041218),
            gradientStart = Color(0xFF0284C7),
            gradientMid = Color(0xFF00BBF9),
            gradientEnd = Color(0xFF00F5D4),
        )
        AppThemePreset.AMOLED_BLACK -> CosmicPalette(
            preset = preset,
            background = AmoledBg,
            cardBg = AmoledCard,
            cardElevated = AmoledElevated,
            inputBg = Color(0xF507080D),
            primary = CosmicCyan,
            secondary = CosmicBlue,
            accent = CosmicPurple,
            borderStart = Color(0xFF3B82F6),
            borderEnd = Color(0xFF00E5FF),
            navBarBg = Color(0xFA030306),
            gradientStart = Color(0xFF2563EB),
            gradientMid = Color(0xFF3B82F6),
            gradientEnd = Color(0xFF00E5FF),
        )
    }
    return base.copy(
        wallpaperOpacity = wallpaperOpacity.coerceIn(0f, 1f),
        glowIntensity = glowIntensity.coerceIn(0f, 1f),
        animationsEnabled = animationsEnabled,
    )
}

val LocalCosmicPalette = staticCompositionLocalOf { paletteFor(AppThemePreset.DARK_COSMIC) }

private val CosmicShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun FacebookUrlCleanerTheme(
    preset: AppThemePreset = AppThemePreset.DARK_COSMIC,
    wallpaperOpacity: Float = 0.8f,
    glowIntensity: Float = 0.75f,
    animationsEnabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    val cosmicPalette = paletteFor(preset, wallpaperOpacity, glowIntensity, animationsEnabled)
    val colorScheme = darkColorScheme(
        primary = cosmicPalette.primary,
        onPrimary = Color.White,
        primaryContainer = cosmicPalette.cardElevated,
        onPrimaryContainer = cosmicPalette.textPrimary,
        secondary = cosmicPalette.secondary,
        onSecondary = Color.White,
        tertiary = cosmicPalette.accent,
        onTertiary = Color(0xFF031018),
        background = cosmicPalette.background,
        onBackground = cosmicPalette.textPrimary,
        surface = cosmicPalette.cardBg,
        onSurface = cosmicPalette.textPrimary,
        surfaceVariant = cosmicPalette.cardElevated,
        onSurfaceVariant = cosmicPalette.textSecondary,
        outline = cosmicPalette.borderStart.copy(alpha = 0.5f),
        error = StatusFailed,
        onError = Color.White,
    )

    CompositionLocalProvider(LocalCosmicPalette provides cosmicPalette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = CosmicShapes,
            content = content,
        )
    }
}
