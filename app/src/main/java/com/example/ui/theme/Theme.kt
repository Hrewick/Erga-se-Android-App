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
data class SystemColors(
    val backgroundTop: Color,
    val backgroundBottom: Color,
    val panel: Color,
    val panelElevated: Color,
    val border: Color,
    val accent: Color,
    val purple: Color,
    val gold: Color,
    val danger: Color,
    val success: Color,
    val textPrimary: Color,
    val textMuted: Color,
    val penaltyMode: Boolean
)

val NormalSystemColors = SystemColors(
    backgroundTop = SysBgTop,
    backgroundBottom = SysBg,
    panel = SysPanel,
    panelElevated = SysPanelElevated,
    border = SysBorder,
    accent = SysAccent,
    purple = SysPurple,
    gold = SysGold,
    danger = SysRed,
    success = SysGreen,
    textPrimary = SysTextPrimary,
    textMuted = SysTextMuted,
    penaltyMode = false
)

val PenaltySystemColors = SystemColors(
    backgroundTop = PenaltyBgTop,
    backgroundBottom = PenaltyBg,
    panel = PenaltyPanel,
    panelElevated = PenaltyPanelElevated,
    border = PenaltyBorder,
    accent = SysRed,
    purple = SysPurple,
    gold = SysGold,
    danger = SysRed,
    success = SysGreen,
    textPrimary = SysTextPrimary,
    textMuted = Color(0xFFFCA5A5).copy(alpha = 0.78f),
    penaltyMode = true
)

val LocalSystemColors = staticCompositionLocalOf { NormalSystemColors }

private val NormalColorScheme = darkColorScheme(
    primary = SysAccent,
    onPrimary = Color(0xFF04111F),
    primaryContainer = Color(0xFF0C2A4D),
    onPrimaryContainer = Color(0xFFBAE6FD),
    secondary = SysPurple,
    onSecondary = Color(0xFF140524),
    secondaryContainer = Color(0xFF2B104A),
    onSecondaryContainer = Color(0xFFE9D5FF),
    tertiary = SysGold,
    onTertiary = Color(0xFF221A00),
    background = SysBg,
    onBackground = SysTextPrimary,
    surface = SysPanel,
    onSurface = SysTextPrimary,
    surfaceVariant = SysPanelElevated,
    onSurfaceVariant = SysTextMuted,
    outline = SysBorder,
    error = SysRed,
    onError = Color.White
)

private val PenaltyColorScheme = darkColorScheme(
    primary = SysRed,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF450A0A),
    onPrimaryContainer = Color(0xFFFECACA),
    secondary = SysPurple,
    onSecondary = Color(0xFF140524),
    tertiary = SysGold,
    onTertiary = Color(0xFF221A00),
    background = PenaltyBg,
    onBackground = SysTextPrimary,
    surface = PenaltyPanel,
    onSurface = SysTextPrimary,
    surfaceVariant = PenaltyPanelElevated,
    onSurfaceVariant = Color(0xFFFCA5A5),
    outline = PenaltyBorder,
    error = SysRed,
    onError = Color.White
)

val AppShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(22.dp)
)

@Composable
fun ErgaSeTheme(
    penaltyMode: Boolean = false,
    content: @Composable () -> Unit
) {
    val systemColors = if (penaltyMode) PenaltySystemColors else NormalSystemColors
    val colorScheme = if (penaltyMode) PenaltyColorScheme else NormalColorScheme

    CompositionLocalProvider(LocalSystemColors provides systemColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = AppShapes,
            content = content
        )
    }
}
