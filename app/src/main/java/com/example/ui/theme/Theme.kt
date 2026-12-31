package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val TecSellerLightColorScheme = lightColorScheme(
    primary = AgroForest,
    onPrimary = Color.White,
    primaryContainer = AgroForestContainer,
    onPrimaryContainer = AgroOnForestContainer,
    secondary = AgroHarvestAmber,
    onSecondary = Color.White,
    secondaryContainer = AgroHarvestContainer,
    onSecondaryContainer = AgroOnHarvestContainer,
    tertiary = AgroTeal,
    onTertiary = Color.White,
    tertiaryContainer = AgroTealContainer,
    onTertiaryContainer = AgroOnTealContainer,
    background = AgroPaperBg,
    onBackground = AgroInk,
    surface = AgroSurface,
    onSurface = AgroInk,
    surfaceVariant = AgroSurfaceVariant,
    onSurfaceVariant = AgroInkMuted,
    outline = AgroOutline,
    outlineVariant = AgroOutlineVariant,
    error = AgroAlertRed,
    onError = Color.White,
    errorContainer = AgroAlertRedBg,
    onErrorContainer = AgroOnAlertRedBg,
)

private val TecSellerShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
)

@Composable
fun TecSellerTheme(
    content: @Composable () -> Unit,
) {
    // Alto contraste claro agro como padrão intencional para leitura no balcão e em campo
    MaterialTheme(
        colorScheme = TecSellerLightColorScheme,
        typography = TecSellerTypography,
        shapes = TecSellerShapes,
        content = content,
    )
}
