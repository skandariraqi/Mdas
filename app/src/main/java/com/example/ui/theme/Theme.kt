package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.data.local.AccentPalette

private fun buildLightScheme(palette: AccentPalette, highContrast: Boolean): ColorScheme {
    val (primary, container, onContainer) = when (palette) {
        AccentPalette.EMERALD -> Triple(EmeraldPrimaryLight, EmeraldContainerLight, OnEmeraldContainerLight)
        AccentPalette.OCEAN -> Triple(OceanPrimaryLight, OceanContainerLight, OnOceanContainerLight)
        AccentPalette.VIOLET -> Triple(VioletPrimaryLight, VioletContainerLight, OnVioletContainerLight)
        AccentPalette.AMBER -> Triple(AmberPalettePrimaryLight, AmberPaletteContainerLight, OnAmberPaletteContainerLight)
        AccentPalette.ROSE -> Triple(RosePrimaryLight, RoseContainerLight, OnRoseContainerLight)
    }
    return lightColorScheme(
        primary = primary,
        onPrimary = Color.White,
        primaryContainer = container,
        onPrimaryContainer = onContainer,
        secondary = AmberSecondaryLight,
        onSecondary = OnAmberSecondaryLight,
        secondaryContainer = AmberContainerLight,
        onSecondaryContainer = OnAmberContainerLight,
        tertiary = SapphireTertiaryLight,
        onTertiary = OnSapphireTertiaryLight,
        tertiaryContainer = SapphireContainerLight,
        onTertiaryContainer = OnSapphireTertiaryContainerLight,
        background = if (highContrast) Color.White else BackgroundLight,
        onBackground = if (highContrast) Color.Black else OnSurfaceLight,
        surface = SurfaceLight,
        onSurface = if (highContrast) Color.Black else OnSurfaceLight,
        surfaceVariant = SurfaceVariantLight,
        onSurfaceVariant = if (highContrast) Color(0xFF1A2522) else OnSurfaceVariantLight,
        surfaceContainerLow = SurfaceContainerLowLight,
        surfaceContainerHigh = SurfaceContainerHighLight,
        outline = if (highContrast) Color(0xFF2B3A36) else OutlineLight,
        outlineVariant = if (highContrast) Color(0xFF72837E) else OutlineVariantLight,
        error = ErrorLight
    )
}

private fun buildDarkScheme(palette: AccentPalette, highContrast: Boolean): ColorScheme {
    val (primary, onPrimary, container, onContainer) = when (palette) {
        AccentPalette.EMERALD -> listOf(EmeraldPrimaryDark, OnEmeraldPrimaryDark, EmeraldContainerDark, OnEmeraldContainerDark)
        AccentPalette.OCEAN -> listOf(OceanPrimaryDark, OnOceanPrimaryDark, OceanContainerDark, OceanContainerLight)
        AccentPalette.VIOLET -> listOf(VioletPrimaryDark, OnVioletPrimaryDark, VioletContainerDark, VioletContainerLight)
        AccentPalette.AMBER -> listOf(AmberPalettePrimaryDark, OnAmberPalettePrimaryDark, AmberPaletteContainerDark, AmberPaletteContainerLight)
        AccentPalette.ROSE -> listOf(RosePrimaryDark, OnRosePrimaryDark, RoseContainerDark, RoseContainerLight)
    }
    return darkColorScheme(
        primary = primary,
        onPrimary = onPrimary,
        primaryContainer = container,
        onPrimaryContainer = onContainer,
        secondary = AmberSecondaryDark,
        onSecondary = OnAmberSecondaryDark,
        secondaryContainer = AmberContainerDark,
        onSecondaryContainer = OnAmberContainerDark,
        tertiary = SapphireTertiaryDark,
        onTertiary = OnSapphireTertiaryDark,
        tertiaryContainer = SapphireContainerDark,
        onTertiaryContainer = OnSapphireTertiaryContainerDark,
        background = if (highContrast) Color.Black else BackgroundDark,
        onBackground = if (highContrast) Color.White else OnSurfaceDark,
        surface = if (highContrast) Color(0xFF0A0F0E) else SurfaceDark,
        onSurface = if (highContrast) Color.White else OnSurfaceDark,
        surfaceVariant = SurfaceVariantDark,
        onSurfaceVariant = if (highContrast) Color(0xFFD5E3DF) else OnSurfaceVariantDark,
        surfaceContainerLow = SurfaceContainerLowDark,
        surfaceContainerHigh = SurfaceContainerHighDark,
        outline = if (highContrast) Color(0xFFA7BCB6) else OutlineDark,
        outlineVariant = if (highContrast) Color(0xFF5D736D) else OutlineVariantDark,
        error = ErrorDark
    )
}

val LiqaaShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun LiqaaTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    accentPalette: AccentPalette = AccentPalette.EMERALD,
    fontScale: Float = 1.0f,
    highContrast: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) {
        buildDarkScheme(accentPalette, highContrast)
    } else {
        buildLightScheme(accentPalette, highContrast)
    }
    val currentDensity = LocalDensity.current
    val adjustedDensity = Density(
        density = currentDensity.density,
        fontScale = (currentDensity.fontScale * fontScale).coerceIn(0.85f, 1.5f)
    )

    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl,
        LocalDensity provides adjustedDensity
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = LiqaaShapes,
            content = content
        )
    }
}
