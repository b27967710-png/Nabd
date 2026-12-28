package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.dp

val LocalWaslColors = staticCompositionLocalOf {
    buildExtendedColors(WaslPalette.ROYAL_INDIGO, dark = false)
}

val WaslShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun WaslTheme(
    palette: WaslPalette = WaslPalette.ROYAL_INDIGO,
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = buildColorScheme(palette, darkTheme)
    val extendedColors = buildExtendedColors(palette, darkTheme)

    CompositionLocalProvider(LocalWaslColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = WaslShapes,
            content = content
        )
    }
}
