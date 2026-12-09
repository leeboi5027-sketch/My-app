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

@Immutable
data class SoloFitColors(
    val cyan: Color = SystemCyan,
    val violet: Color = ShadowViolet,
    val gold: Color = HunterGold,
    val emerald: Color = QuestEmerald,
    val crimson: Color = BossCrimson,
    val cardElevated: Color = CardElevated,
    val border: Color = SystemBorder,
    val textMuted: Color = TextMuted
)

val LocalSoloFitColors = staticCompositionLocalOf { SoloFitColors() }

private val SoloFitDarkColorScheme = darkColorScheme(
    primary = SystemCyan,
    onPrimary = ObsidianBg,
    primaryContainer = Color(0xFF003B47),
    onPrimaryContainer = SystemCyan,
    secondary = ShadowViolet,
    onSecondary = TextPrimary,
    secondaryContainer = Color(0xFF2E1E59),
    onSecondaryContainer = ShadowVioletBright,
    tertiary = HunterGold,
    onTertiary = ObsidianBg,
    tertiaryContainer = Color(0xFF3E2906),
    onTertiaryContainer = HunterGold,
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = SlateSurface,
    onSurface = TextPrimary,
    surfaceVariant = CardSurface,
    onSurfaceVariant = TextSecondary,
    outline = SystemBorder,
    error = BossCrimson,
    onError = TextPrimary
)

private val SoloFitShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp)
)

@Composable
fun SoloFitTheme(
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(LocalSoloFitColors provides SoloFitColors()) {
        MaterialTheme(
            colorScheme = SoloFitDarkColorScheme,
            typography = SoloFitTypography,
            shapes = SoloFitShapes,
            content = content
        )
    }
}
