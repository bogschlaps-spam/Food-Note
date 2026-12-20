package com.foodnote.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Palette : terre cuite (cuisson), basilic (fraîcheur), crème (papier d'un carnet).
private val FoodNoteColors = lightColorScheme(
    primary = Color(0xFFC8461A),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFDDD0),
    onPrimaryContainer = Color(0xFF3A0F00),
    secondary = Color(0xFF4F7F4B),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD3E8CC),
    onSecondaryContainer = Color(0xFF0B2008),
    tertiary = Color(0xFFB07A00),
    background = Color(0xFFFFF8F3),
    onBackground = Color(0xFF2A1A12),
    surface = Color.White,
    onSurface = Color(0xFF2A1A12),
    surfaceVariant = Color(0xFFF6E7DE),
    onSurfaceVariant = Color(0xFF5A463B),
    outline = Color(0xFF9A8478),
)

@Composable
fun FoodNoteTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = FoodNoteColors, content = content)
}
