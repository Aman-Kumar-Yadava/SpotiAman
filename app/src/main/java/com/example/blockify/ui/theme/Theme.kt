package com.example.blockify.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.blockify.data.AppThemeId

@Immutable
data class BlockifyPalette(
    val id: AppThemeId,
    val bg: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val surfaceHigh: Color,
    val primary: Color,
    val secondary: Color,
    val toggleEnd: Color,
    val cardRadius: Dp,
    val border: Color = Color(0x33FFFFFF),
    val borderSubtle: Color = Color(0x1EFFFFFF),
    val textPrimary: Color = Color.White,
    val textSecondary: Color = Color(0xFFCAD4D8),
    val textMuted: Color = Color(0xFF8C9BA3)
)

fun paletteFor(theme: AppThemeId): BlockifyPalette = when (theme) {
    AppThemeId.PIXEL -> BlockifyPalette(
        id = theme,
        bg = Color(0xFF111318),
        surface = Color(0xFF181B22),
        surfaceElevated = Color(0xFF1F232C),
        surfaceHigh = Color(0xFF292E3A),
        primary = Color(0xFFA8F5C8),
        secondary = Color(0xFFB4C5FF),
        toggleEnd = Color(0xFFD9FFE8),
        cardRadius = 22.dp,
        textSecondary = Color(0xFFC8D0DE),
        textMuted = Color(0xFF8D97A8)
    )

    AppThemeId.ONE_UI_9 -> BlockifyPalette(
        id = theme,
        bg = Color(0xFF050507),
        surface = Color(0xFF101116),
        surfaceElevated = Color(0xFF171921),
        surfaceHigh = Color(0xFF212531),
        primary = Color(0xFF3E91FF),
        secondary = Color(0xFF5CE1E6),
        toggleEnd = Color(0xFF7EC8FF),
        cardRadius = 26.dp,
        border = Color(0x333E91FF),
        textSecondary = Color(0xFFC9D4E8),
        textMuted = Color(0xFF8694AC)
    )

    AppThemeId.COLOR_OS_17 -> BlockifyPalette(
        id = theme,
        bg = Color(0xFF0B0D1A),
        surface = Color(0xFF131628),
        surfaceElevated = Color(0xFF1B1F36),
        surfaceHigh = Color(0xFF242947),
        primary = Color(0xFF22E4B5),
        secondary = Color(0xFF8C7BFF),
        toggleEnd = Color(0xFF9E91FF),
        cardRadius = 20.dp,
        border = Color(0x3322E4B5),
        textSecondary = Color(0xFFC9CEE5),
        textMuted = Color(0xFF8991B5)
    )

    AppThemeId.XIAOMI -> BlockifyPalette(
        id = theme,
        bg = Color(0xFF0D0E12),
        surface = Color(0xFF15171D),
        surfaceElevated = Color(0xFF1E2028),
        surfaceHigh = Color(0xFF282B36),
        primary = Color(0xFFFF7A18),
        secondary = Color(0xFFFFB74D),
        toggleEnd = Color(0xFFFFCF70),
        cardRadius = 18.dp,
        border = Color(0x33FF7A18),
        textSecondary = Color(0xFFD4D4DC),
        textMuted = Color(0xFF9294A0)
    )
}

val LocalBlockifyPalette = staticCompositionLocalOf { paletteFor(AppThemeId.PIXEL) }

@Composable
fun BlockifyTheme(
    themeId: AppThemeId = AppThemeId.PIXEL,
    content: @Composable () -> Unit
) {
    val palette = paletteFor(themeId)
    val colorScheme = darkColorScheme(
        primary = palette.primary,
        onPrimary = palette.bg,
        primaryContainer = palette.surfaceHigh,
        onPrimaryContainer = palette.primary,
        secondary = palette.secondary,
        onSecondary = palette.bg,
        secondaryContainer = palette.surfaceElevated,
        onSecondaryContainer = palette.textPrimary,
        tertiary = palette.toggleEnd,
        onTertiary = palette.bg,
        background = palette.bg,
        onBackground = palette.textPrimary,
        surface = palette.surface,
        onSurface = palette.textPrimary,
        surfaceVariant = palette.surfaceElevated,
        onSurfaceVariant = palette.textSecondary,
        outline = palette.border,
        outlineVariant = palette.borderSubtle,
        error = BlockifyCoral,
        onError = palette.bg
    )
    val shapes = Shapes(
        small = RoundedCornerShape((palette.cardRadius - 10.dp).coerceAtLeast(8.dp)),
        medium = RoundedCornerShape((palette.cardRadius - 4.dp).coerceAtLeast(12.dp)),
        large = RoundedCornerShape(palette.cardRadius),
        extraLarge = RoundedCornerShape(palette.cardRadius + 6.dp)
    )

    CompositionLocalProvider(LocalBlockifyPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = BlockifyTypography,
            shapes = shapes,
            content = content
        )
    }
}
