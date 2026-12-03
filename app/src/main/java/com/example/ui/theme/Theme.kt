package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val TerminalDarkColorScheme = darkColorScheme(
    primary = ElectricEmerald,
    onPrimary = ObsidianBackground,
    primaryContainer = ElectricEmeraldContainer,
    onPrimaryContainer = ElectricEmerald,
    secondary = MutedSlate,
    onSecondary = ObsidianBackground,
    secondaryContainer = GraphiteSurfaceVariant,
    onSecondaryContainer = CrispOffWhite,
    tertiary = TerminalAmber,
    onTertiary = ObsidianBackground,
    background = ObsidianBackground,
    onBackground = CrispOffWhite,
    surface = CharcoalSurface,
    onSurface = CrispOffWhite,
    surfaceVariant = GraphiteSurfaceVariant,
    onSurfaceVariant = MutedSlate,
    outline = TerminalBorder,
    outlineVariant = TerminalGridLine,
    error = SignalCrimson,
    onError = CrispOffWhite,
    errorContainer = SignalCrimsonContainer,
    onErrorContainer = SignalCrimson,
)

private val TerminalShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
)

@Composable
fun EsPulseTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = TerminalDarkColorScheme,
        typography = Typography,
        shapes = TerminalShapes,
        content = content,
    )
}

@Composable
fun MyApplicationTheme(
    content: @Composable () -> Unit,
) {
    EsPulseTheme(content = content)
}
