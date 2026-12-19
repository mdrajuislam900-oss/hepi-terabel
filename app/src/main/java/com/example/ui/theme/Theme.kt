package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val HepiColorScheme = lightColorScheme(
    primary = BrandYellow,
    onPrimary = BrandBlack,
    primaryContainer = BrandYellowSoft,
    onPrimaryContainer = BrandBlack,
    secondary = BrandBlack,
    onSecondary = BrandYellow,
    secondaryContainer = SurfaceVariantLight,
    onSecondaryContainer = BrandBlack,
    tertiary = StatusGreen,
    onTertiary = SurfaceCard,
    tertiaryContainer = StatusGreenSoft,
    onTertiaryContainer = StatusGreen,
    background = SurfacePage,
    onBackground = BrandBlack,
    surface = SurfaceCard,
    onSurface = BrandBlack,
    surfaceVariant = SurfaceVariantLight,
    onSurfaceVariant = BrandSlate,
    outline = OutlineLight,
    outlineVariant = BrandSubtle,
    error = StatusRed,
    onError = SurfaceCard,
    errorContainer = StatusRedSoft,
    onErrorContainer = StatusRed
)

val HepiShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun HepiTerabelTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = HepiColorScheme,
        typography = HepiTypography,
        shapes = HepiShapes,
        content = content
    )
}
