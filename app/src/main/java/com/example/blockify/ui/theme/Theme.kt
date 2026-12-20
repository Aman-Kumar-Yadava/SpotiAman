package com.example.blockify.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val BlockifyDarkColorScheme = darkColorScheme(
    primary = BlockifyMint,
    onPrimary = BlockifyObsidian,
    primaryContainer = BlockifySurfaceHigh,
    onPrimaryContainer = BlockifyMint,
    secondary = BlockifyAqua,
    onSecondary = BlockifyObsidian,
    secondaryContainer = BlockifySurfaceElevated,
    onSecondaryContainer = BlockifyTextPrimary,
    tertiary = BlockifyGlowYellow,
    onTertiary = BlockifyObsidian,
    background = BlockifyObsidian,
    onBackground = BlockifyTextPrimary,
    surface = BlockifySurface,
    onSurface = BlockifyTextPrimary,
    surfaceVariant = BlockifySurfaceElevated,
    onSurfaceVariant = BlockifyTextSecondary,
    outline = BlockifyBorder,
    outlineVariant = BlockifyBorderSubtle,
    error = BlockifyCoral,
    onError = BlockifyObsidian
)

val BlockifyShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun BlockifyTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = BlockifyDarkColorScheme,
        typography = BlockifyTypography,
        shapes = BlockifyShapes,
        content = content
    )
}
