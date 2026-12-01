package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val StudioDarkColorScheme = darkColorScheme(
    primary = ElectricMint,
    onPrimary = OnElectricMint,
    primaryContainer = ElectricMintContainer,
    onPrimaryContainer = ElectricMint,
    secondary = WarmCoral,
    onSecondary = OnWarmCoral,
    secondaryContainer = WarmCoralContainer,
    onSecondaryContainer = WarmCoral,
    tertiary = StudioBlue,
    onTertiary = IceWhite,
    tertiaryContainer = StudioBlueContainer,
    onTertiaryContainer = StudioBlue,
    background = StudioBackground,
    onBackground = IceWhite,
    surface = StudioSurface,
    onSurface = IceWhite,
    surfaceVariant = StudioSurfaceElevated,
    onSurfaceVariant = SlateSilver,
    surfaceContainerLow = StudioSurface,
    surfaceContainer = StudioSurfaceElevated,
    surfaceContainerHigh = StudioSurfaceHighlight,
    outline = StudioOutline,
    outlineVariant = StudioOutlineSubtle,
    error = ErrorCrimson,
    onError = IceWhite,
    errorContainer = ErrorContainerDark,
    onErrorContainer = ErrorCrimson
)

val StudioShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun ClipShiftTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = StudioDarkColorScheme,
        typography = Typography,
        shapes = StudioShapes,
        content = content
    )
}
