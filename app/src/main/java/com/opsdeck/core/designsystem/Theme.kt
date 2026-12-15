package com.opsdeck.core.designsystem

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val Background = Color(0xFF0B0F14)
val Surface = Color(0xFF101923)
val SurfaceHigh = Color(0xFF17222F)
val SurfaceHighest = Color(0xFF1F2C3B)
val OutlineColor = Color(0xFF2A3A4D)
val TextPrimary = Color(0xFFE8F0F8)
val TextSecondary = Color(0xFF8FA3B8)
val Accent = Color(0xFF4C9AFF)
val AccentDim = Color(0xFF1D3A5F)
val Success = Color(0xFF3DDC97)
val Warning = Color(0xFFF5B84D)
val Danger = Color(0xFFF87171)

private val OpsColorScheme = darkColorScheme(
    primary = Accent,
    onPrimary = Color(0xFF06121F),
    primaryContainer = AccentDim,
    onPrimaryContainer = TextPrimary,
    secondary = Success,
    onSecondary = Color(0xFF04140D),
    tertiary = Warning,
    background = Background,
    onBackground = TextPrimary,
    surface = Surface,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceHigh,
    onSurfaceVariant = TextSecondary,
    surfaceContainer = Surface,
    surfaceContainerHigh = SurfaceHigh,
    surfaceContainerHighest = SurfaceHighest,
    surfaceContainerLow = Surface,
    outline = OutlineColor,
    outlineVariant = OutlineColor,
    error = Danger,
    onError = Color(0xFF1A0606),
)

private val BaseTypography = Typography()

val OpsTypography = BaseTypography.copy(
    headlineSmall = BaseTypography.headlineSmall.copy(fontWeight = FontWeight.SemiBold, fontSize = 24.sp),
    titleLarge = BaseTypography.titleLarge.copy(fontWeight = FontWeight.SemiBold, fontSize = 18.sp),
    titleMedium = BaseTypography.titleMedium.copy(fontWeight = FontWeight.SemiBold, fontSize = 15.sp),
    bodyMedium = BaseTypography.bodyMedium.copy(fontSize = 14.sp, lineHeight = 20.sp),
    bodySmall = BaseTypography.bodySmall.copy(fontSize = 12.sp, lineHeight = 16.sp),
    labelSmall = BaseTypography.labelSmall.copy(fontWeight = FontWeight.Medium, fontSize = 11.sp),
)

val MonoStyle = TextStyle(
    fontFamily = FontFamily.Monospace,
    fontSize = 12.sp,
    lineHeight = 16.sp,
    color = TextSecondary,
)

val LabelCapsStyle = TextStyle(
    fontFamily = FontFamily.Monospace,
    fontSize = 11.sp,
    letterSpacing = 1.2.sp,
    fontWeight = FontWeight.Medium,
    color = TextSecondary,
)

@Composable
fun OpsDeckTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = OpsColorScheme,
        typography = OpsTypography,
        content = content,
    )
}
