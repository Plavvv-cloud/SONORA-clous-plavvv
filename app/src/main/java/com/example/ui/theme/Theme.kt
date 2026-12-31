package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val SonoraColorScheme = darkColorScheme(
    primary = SonoraCoral,
    onPrimary = SonoraVoid,
    primaryContainer = SonoraCoralDark,
    onPrimaryContainer = SonoraTextPrimary,
    secondary = SonoraViolet,
    onSecondary = SonoraTextPrimary,
    secondaryContainer = SonoraSurfaceHighlight,
    onSecondaryContainer = SonoraVioletSoft,
    tertiary = SonoraMint,
    onTertiary = SonoraVoid,
    background = SonoraVoid,
    onBackground = SonoraTextPrimary,
    surface = SonoraSurface,
    onSurface = SonoraTextPrimary,
    surfaceVariant = SonoraSurfaceElevated,
    onSurfaceVariant = SonoraTextSecondary,
    surfaceContainerLowest = SonoraVoid,
    surfaceContainerLow = SonoraSurface,
    surfaceContainer = SonoraSurfaceElevated,
    surfaceContainerHigh = SonoraSurfaceHighlight,
    surfaceContainerHighest = ColorHelper.surfaceHighest,
    outline = SonoraOutline,
    outlineVariant = ColorHelper.outlineVariant,
    error = SonoraError,
    onError = SonoraVoid,
)

private object ColorHelper {
    val surfaceHighest = androidx.compose.ui.graphics.Color(0xFF2F2F45)
    val outlineVariant = androidx.compose.ui.graphics.Color(0xFF1F1F30)
}

val SonoraShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun SonoraTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = SonoraColorScheme,
        typography = SonoraTypography,
        shapes = SonoraShapes,
        content = content
    )
}
