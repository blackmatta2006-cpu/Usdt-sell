package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class SwapDeskExtendedColors(
    val gold: Color,
    val goldContainer: Color,
    val info: Color,
    val infoContainer: Color,
    val success: Color,
    val successContainer: Color,
    val surfaceElevated: Color
)

val LocalSwapDeskColors = staticCompositionLocalOf {
    SwapDeskExtendedColors(
        gold = GoldAccent,
        goldContainer = GoldContainer,
        info = SkyInfo,
        infoContainer = SkyContainer,
        success = EmeraldPrimary,
        successContainer = EmeraldContainer,
        surfaceElevated = ObsidianSurfaceElevated
    )
}

private val SwapDeskDarkColorScheme = darkColorScheme(
    primary = EmeraldPrimary,
    onPrimary = OnEmerald,
    primaryContainer = EmeraldContainer,
    onPrimaryContainer = EmeraldBright,
    secondary = GoldAccent,
    onSecondary = OnGold,
    secondaryContainer = GoldContainer,
    onSecondaryContainer = GoldBright,
    tertiary = SkyInfo,
    onTertiary = ObsidianBg,
    tertiaryContainer = SkyContainer,
    onTertiaryContainer = SkyInfo,
    background = ObsidianBg,
    onBackground = InkPrimary,
    surface = ObsidianSurface,
    onSurface = InkPrimary,
    surfaceVariant = ObsidianSurfaceElevated,
    onSurfaceVariant = InkSecondary,
    surfaceContainerLowest = ObsidianBg,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianSurfaceElevated,
    surfaceContainerHigh = ObsidianSurfaceBright,
    outline = ObsidianOutline,
    outlineVariant = ObsidianSurfaceBright,
    error = CrimsonError,
    onError = Color.White,
    errorContainer = CrimsonContainer,
    onErrorContainer = Color(0xFFFFB4C2)
)

private val SwapDeskLightColorScheme = lightColorScheme(
    primary = EmeraldDeep,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD1FAE5),
    onPrimaryContainer = Color(0xFF064E3B),
    secondary = Color(0xFFB45309),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFEF3C7),
    onSecondaryContainer = Color(0xFF78350F),
    background = LightBg,
    onBackground = LightInk,
    surface = LightSurface,
    onSurface = LightInk,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightInkSecondary,
    outline = Color(0xFFCBD5E1),
    error = Color(0xFFBE123C),
    onError = Color.White,
    errorContainer = Color(0xFFFFE4E6),
    onErrorContainer = Color(0xFF881337)
)

private val SwapDeskShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun SwapDeskTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) SwapDeskDarkColorScheme else SwapDeskLightColorScheme
    val extendedColors = if (darkTheme) {
        SwapDeskExtendedColors(
            gold = GoldBright,
            goldContainer = GoldContainer,
            info = SkyInfo,
            infoContainer = SkyContainer,
            success = EmeraldBright,
            successContainer = EmeraldContainer,
            surfaceElevated = ObsidianSurfaceElevated
        )
    } else {
        SwapDeskExtendedColors(
            gold = Color(0xFFB45309),
            goldContainer = Color(0xFFFEF3C7),
            info = Color(0xFF0284C7),
            infoContainer = Color(0xFFE0F2FE),
            success = EmeraldDeep,
            successContainer = Color(0xFFD1FAE5),
            surfaceElevated = LightSurfaceVariant
        )
    }

    CompositionLocalProvider(LocalSwapDeskColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = SwapDeskShapes,
            content = content
        )
    }
}
