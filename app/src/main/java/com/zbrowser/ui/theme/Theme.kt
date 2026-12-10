package com.zbrowser.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val ZBg = Color(0xFFEEF1F5)
val ZSurface = Color(0xFFFFFFFF)
val ZSurfaceVariant = Color(0xFFE4E8EE)
val ZOutline = Color(0xFFD3D9E1)
val ZInk = Color(0xFF14171C)
val ZInkSecondary = Color(0xFF5A6472)
val ZDisabled = Color(0xFFA9B1BC)
val ZAccent = Color(0xFF1F5EFF)
val ZOnAccent = Color(0xFFFFFFFF)
val ZAccentContainer = Color(0xFFE1EAFF)
val ZAccentPressed = Color(0xFF1747C4)
val ZDanger = Color(0xFFC62828)
val ZDangerContainer = Color(0xFFFBE4E4)

private val ZColorScheme = lightColorScheme(
    primary = ZAccent,
    onPrimary = ZOnAccent,
    primaryContainer = ZAccentContainer,
    onPrimaryContainer = ZAccentPressed,
    inversePrimary = ZAccentContainer,
    secondary = ZInkSecondary,
    onSecondary = ZOnAccent,
    secondaryContainer = ZSurfaceVariant,
    onSecondaryContainer = ZInk,
    tertiary = ZInkSecondary,
    onTertiary = ZOnAccent,
    tertiaryContainer = ZSurfaceVariant,
    onTertiaryContainer = ZInk,
    background = ZBg,
    onBackground = ZInk,
    surface = ZSurface,
    onSurface = ZInk,
    surfaceVariant = ZSurfaceVariant,
    onSurfaceVariant = ZInkSecondary,
    surfaceTint = ZSurface,
    inverseSurface = ZInk,
    inverseOnSurface = ZSurface,
    error = ZDanger,
    onError = ZOnAccent,
    errorContainer = ZDangerContainer,
    onErrorContainer = ZDanger,
    outline = ZInkSecondary,
    outlineVariant = ZOutline,
    scrim = Color(0xFF000000),
    surfaceBright = ZSurface,
    surfaceDim = ZBg,
    surfaceContainerLowest = ZSurface,
    surfaceContainerLow = ZSurface,
    surfaceContainer = ZSurface,
    surfaceContainerHigh = ZSurfaceVariant,
    surfaceContainerHighest = ZSurfaceVariant,
)

private fun style(size: Int, weight: FontWeight, lineHeight: Int = size + 6) =
    TextStyle(fontSize = size.sp, fontWeight = weight, lineHeight = lineHeight.sp, letterSpacing = 0.sp)

private val ZTypography = Typography(
    displayLarge = style(26, FontWeight.SemiBold),
    displayMedium = style(26, FontWeight.SemiBold),
    displaySmall = style(26, FontWeight.SemiBold),
    headlineLarge = style(26, FontWeight.SemiBold),
    headlineMedium = style(26, FontWeight.SemiBold),
    headlineSmall = style(26, FontWeight.SemiBold, 32),
    titleLarge = style(22, FontWeight.SemiBold, 28),
    titleMedium = style(20, FontWeight.SemiBold, 26),
    titleSmall = style(16, FontWeight.Medium, 22),
    bodyLarge = style(16, FontWeight.Medium, 22),
    bodyMedium = style(14, FontWeight.Normal, 20),
    bodySmall = style(12, FontWeight.Medium, 16),
    labelLarge = style(14, FontWeight.SemiBold, 20),
    labelMedium = style(12, FontWeight.Medium, 16),
    labelSmall = style(12, FontWeight.Medium, 16),
)

@Composable
fun ZBrowserTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = ZColorScheme, typography = ZTypography, content = content)
}
