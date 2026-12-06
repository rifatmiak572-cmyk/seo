package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val KawsarDarkColorScheme = darkColorScheme(
    primary = ElectricBlue,
    onPrimary = TextPrimary,
    primaryContainer = ElectricBlueContainer,
    onPrimaryContainer = ElectricBlueBright,
    secondary = NeonPurple,
    onSecondary = TextPrimary,
    secondaryContainer = NeonPurpleContainer,
    onSecondaryContainer = NeonPurpleBright,
    tertiary = VerifiedEmerald,
    onTertiary = NavyVoid,
    tertiaryContainer = VerifiedEmeraldBg,
    onTertiaryContainer = VerifiedEmerald,
    background = NavyVoid,
    onBackground = TextPrimary,
    surface = NavyBase,
    onSurface = TextPrimary,
    surfaceVariant = NavySurface,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLow = NavyBase,
    surfaceContainer = NavySurface,
    surfaceContainerHigh = NavySurfaceElevated,
    outline = NavyBorder,
    outlineVariant = NavyBorderBright,
    error = ErrorRose,
    onError = TextPrimary,
    errorContainer = ErrorRoseBg,
    onErrorContainer = ErrorRose
)

val KawsarShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun KawsarSeoTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = KawsarDarkColorScheme,
        typography = KawsarTypography,
        shapes = KawsarShapes,
        content = content
    )
}
