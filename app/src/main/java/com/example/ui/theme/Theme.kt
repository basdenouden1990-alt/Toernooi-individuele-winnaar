package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val CiosLightColorScheme =
  lightColorScheme(
    primary = CiosCyan,
    onPrimary = Color.White,
    primaryContainer = CiosIceBlue,
    onPrimaryContainer = CiosTextPrimary,
    secondary = CiosCyanDark,
    onSecondary = Color.White,
    secondaryContainer = CiosIceBlue,
    onSecondaryContainer = CiosTextPrimary,
    tertiary = CiosHeaderBlack,
    onTertiary = Color.White,
    background = CiosBackground,
    onBackground = CiosTextPrimary,
    surface = CiosSurface,
    onSurface = CiosTextPrimary,
    surfaceVariant = CiosSurfaceVariant,
    onSurfaceVariant = CiosTextSecondary,
    outline = CiosBorder,
    outlineVariant = CiosBorder,
    error = CiosError,
    onError = Color.White,
    errorContainer = CiosErrorContainer,
    onErrorContainer = CiosError,
  )

val CiosShapes =
  Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
  )

@Composable
fun ToernooiPlannerTheme(content: @Composable () -> Unit) {
  MaterialTheme(
    colorScheme = CiosLightColorScheme,
    typography = AppTypography,
    shapes = CiosShapes,
    content = content,
  )
}
