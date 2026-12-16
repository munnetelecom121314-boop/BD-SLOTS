package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val BdSlotsColorScheme = darkColorScheme(
    primary = RoyalGold,
    onPrimary = DarkInk,
    primaryContainer = DeepAmber,
    onPrimaryContainer = GoldShimmer,
    secondary = DhakaTeal,
    onSecondary = DarkInk,
    secondaryContainer = EmeraldElevated,
    onSecondaryContainer = IvoryText,
    tertiary = BengalRuby,
    onTertiary = IvoryText,
    tertiaryContainer = Color(0xFF4F1118),
    onTertiaryContainer = Color(0xFFFFD9DC),
    background = EmeraldAbyss,
    onBackground = IvoryText,
    surface = EmeraldVelvet,
    onSurface = IvoryText,
    surfaceVariant = EmeraldCard,
    onSurfaceVariant = MutedMint,
    outline = EmeraldBorder,
    outlineVariant = Color(0xFF194B38),
    error = BengalRubyGlow,
    onError = IvoryText
)

private val BdSlotsShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun BdSlotsTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = BdSlotsColorScheme,
        typography = BdSlotsTypography,
        shapes = BdSlotsShapes,
        content = content
    )
}
