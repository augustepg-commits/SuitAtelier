package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val GiuliaLightColorScheme = lightColorScheme(
    primary = GiuliaPrimaryLight,
    onPrimary = GiuliaOnPrimaryLight,
    primaryContainer = GiuliaPrimaryContainerLight,
    onPrimaryContainer = GiuliaOnPrimaryContainerLight,
    secondary = GiuliaSecondaryLight,
    onSecondary = GiuliaOnSecondaryLight,
    secondaryContainer = GiuliaSecondaryContainerLight,
    onSecondaryContainer = GiuliaOnSecondaryContainerLight,
    tertiary = GiuliaTertiaryLight,
    onTertiary = GiuliaOnTertiaryLight,
    tertiaryContainer = GiuliaTertiaryContainerLight,
    onTertiaryContainer = GiuliaOnTertiaryContainerLight,
    background = GiuliaBackgroundLight,
    onBackground = GiuliaOnBackgroundLight,
    surface = GiuliaSurfaceLight,
    onSurface = GiuliaOnBackgroundLight,
    surfaceVariant = GiuliaSurfaceVariantLight,
    onSurfaceVariant = GiuliaOnSurfaceVariantLight,
    surfaceContainerLowest = GiuliaSurfaceLight,
    surfaceContainerLow = GiuliaBackgroundLight,
    surfaceContainer = GiuliaSurfaceVariantLight,
    surfaceContainerHigh = GiuliaSurfaceHighLight,
    outline = GiuliaOutlineLight,
    outlineVariant = GiuliaOutlineVariantLight
)

private val GiuliaDarkColorScheme = darkColorScheme(
    primary = GiuliaPrimaryDark,
    onPrimary = GiuliaOnPrimaryDark,
    primaryContainer = GiuliaPrimaryContainerDark,
    onPrimaryContainer = GiuliaOnPrimaryContainerDark,
    secondary = GiuliaSecondaryDark,
    onSecondary = GiuliaOnSecondaryDark,
    secondaryContainer = GiuliaSecondaryContainerDark,
    onSecondaryContainer = GiuliaOnSecondaryContainerDark,
    tertiary = GiuliaTertiaryDark,
    onTertiary = GiuliaOnTertiaryDark,
    tertiaryContainer = GiuliaTertiaryContainerDark,
    onTertiaryContainer = GiuliaOnTertiaryContainerDark,
    background = GiuliaBackgroundDark,
    onBackground = GiuliaOnBackgroundDark,
    surface = GiuliaSurfaceDark,
    onSurface = GiuliaOnBackgroundDark,
    surfaceVariant = GiuliaSurfaceVariantDark,
    onSurfaceVariant = GiuliaOnSurfaceVariantDark,
    surfaceContainerLowest = GiuliaBackgroundDark,
    surfaceContainerLow = GiuliaSurfaceDark,
    surfaceContainer = GiuliaSurfaceVariantDark,
    surfaceContainerHigh = GiuliaSurfaceHighDark,
    outline = GiuliaOutlineDark,
    outlineVariant = GiuliaOutlineVariantDark
)

val TallerShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun TallerSastreTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) GiuliaDarkColorScheme else GiuliaLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = TallerTypography,
        shapes = TallerShapes,
        content = content
    )
}
