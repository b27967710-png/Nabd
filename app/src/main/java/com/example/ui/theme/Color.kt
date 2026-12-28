package com.example.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

enum class WaslPalette(val key: String, val labelAr: String, val swatch: Color, val accentSwatch: Color) {
    ROYAL_INDIGO("indigo", "نيلي ملكي", Color(0xFF4338CA), Color(0xFFFF6B4A)),
    MIDNIGHT_VIOLET("violet", "بنفسجي ساحر", Color(0xFF7C3AED), Color(0xFFF59E0B)),
    OCEAN_SAPPHIRE("sapphire", "أزرق محيطي", Color(0xFF0284C7), Color(0xFFF43F5E)),
    SUNSET_CORAL("coral", "مرجاني دافئ", Color(0xFFE11D48), Color(0xFF4F46E5))
}

data class WaslExtendedColors(
    val incomingBubble: Color,
    val outgoingBubble: Color,
    val outgoingText: Color,
    val incomingText: Color,
    val unreadBadge: Color,
    val onlineDot: Color,
    val coralHighlight: Color,
    val tealAccent: Color,
    val chatCanvas: Color,
    val pinnedBanner: Color,
    val storyRingStart: Color,
    val storyRingEnd: Color
)

val StatusGradients: List<Pair<Color, Color>> = listOf(
    Color(0xFF312E81) to Color(0xFF6366F1),
    Color(0xFF7C3AED) to Color(0xFFEC4899),
    Color(0xFF0F766E) to Color(0xFF14B8A6),
    Color(0xFFEA580C) to Color(0xFFF43F5E),
    Color(0xFF0369A1) to Color(0xFF38BDF8),
    Color(0xFF1E1B4B) to Color(0xFFFF6B4A)
)

fun buildColorScheme(palette: WaslPalette, dark: Boolean): ColorScheme = when (palette) {
    WaslPalette.ROYAL_INDIGO -> if (dark) darkColorScheme(
        primary = Color(0xFF93A0FF),
        onPrimary = Color(0xFF130F5E),
        primaryContainer = Color(0xFF2B2475),
        onPrimaryContainer = Color(0xFFE0E4FF),
        secondary = Color(0xFFFF8A70),
        onSecondary = Color(0xFF4A1308),
        secondaryContainer = Color(0xFF5D2114),
        onSecondaryContainer = Color(0xFFFFDAD2),
        tertiary = Color(0xFF2DD4BF),
        onTertiary = Color(0xFF003731),
        background = Color(0xFF0B0A18),
        onBackground = Color(0xFFECEBFA),
        surface = Color(0xFF121024),
        onSurface = Color(0xFFECEBFA),
        surfaceVariant = Color(0xFF1E1B36),
        onSurfaceVariant = Color(0xFFB7B3D6),
        outlineVariant = Color(0xFF2D294D)
    ) else lightColorScheme(
        primary = Color(0xFF4338CA),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFE0E7FF),
        onPrimaryContainer = Color(0xFF1E1B4B),
        secondary = Color(0xFFFF6B4A),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFFFE5DF),
        onSecondaryContainer = Color(0xFF5A1608),
        tertiary = Color(0xFF0D9488),
        onTertiary = Color.White,
        background = Color(0xFFF5F4FB),
        onBackground = Color(0xFF151329),
        surface = Color.White,
        onSurface = Color(0xFF151329),
        surfaceVariant = Color(0xFFECEAF7),
        onSurfaceVariant = Color(0xFF56517A),
        outlineVariant = Color(0xFFDAD6EE)
    )

    WaslPalette.MIDNIGHT_VIOLET -> if (dark) darkColorScheme(
        primary = Color(0xFFC4B5FD),
        onPrimary = Color(0xFF2E1065),
        primaryContainer = Color(0xFF4C1D95),
        onPrimaryContainer = Color(0xFFEDE9FE),
        secondary = Color(0xFFFBBF24),
        onSecondary = Color(0xFF451A03),
        secondaryContainer = Color(0xFF5C2804),
        onSecondaryContainer = Color(0xFFFEF3C7),
        tertiary = Color(0xFF34D399),
        background = Color(0xFF0E091A),
        onBackground = Color(0xFFF3EEFF),
        surface = Color(0xFF161026),
        onSurface = Color(0xFFF3EEFF),
        surfaceVariant = Color(0xFF241B3B),
        onSurfaceVariant = Color(0xFFC2B5DF),
        outlineVariant = Color(0xFF352854)
    ) else lightColorScheme(
        primary = Color(0xFF7C3AED),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFEDE9FE),
        onPrimaryContainer = Color(0xFF2E1065),
        secondary = Color(0xFFD97706),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFFEF3C7),
        onSecondaryContainer = Color(0xFF451A03),
        tertiary = Color(0xFF059669),
        background = Color(0xFFF8F5FF),
        onBackground = Color(0xFF1C132E),
        surface = Color.White,
        onSurface = Color(0xFF1C132E),
        surfaceVariant = Color(0xFFF0EBFA),
        onSurfaceVariant = Color(0xFF5E5278),
        outlineVariant = Color(0xFFDFD6F0)
    )

    WaslPalette.OCEAN_SAPPHIRE -> if (dark) darkColorScheme(
        primary = Color(0xFF7DD3FC),
        onPrimary = Color(0xFF082F49),
        primaryContainer = Color(0xFF0C4A6E),
        onPrimaryContainer = Color(0xFFE0F2FE),
        secondary = Color(0xFFFB7185),
        onSecondary = Color(0xFF4C0519),
        secondaryContainer = Color(0xFF6B1028),
        onSecondaryContainer = Color(0xFFFFE4E6),
        tertiary = Color(0xFF2DD4BF),
        background = Color(0xFF07111A),
        onBackground = Color(0xFFE6F3FA),
        surface = Color(0xFF0E1B28),
        onSurface = Color(0xFFE6F3FA),
        surfaceVariant = Color(0xFF182A3C),
        onSurfaceVariant = Color(0xFFA9C2D6),
        outlineVariant = Color(0xFF243B52)
    ) else lightColorScheme(
        primary = Color(0xFF0284C7),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFE0F2FE),
        onPrimaryContainer = Color(0xFF0C4A6E),
        secondary = Color(0xFFE11D48),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFFFE4E6),
        onSecondaryContainer = Color(0xFF4C0519),
        tertiary = Color(0xFF0D9488),
        background = Color(0xFFF2F8FC),
        onBackground = Color(0xFF0E2130),
        surface = Color.White,
        onSurface = Color(0xFF0E2130),
        surfaceVariant = Color(0xFFE4F0F7),
        onSurfaceVariant = Color(0xFF456275),
        outlineVariant = Color(0xFFCCE0EC)
    )

    WaslPalette.SUNSET_CORAL -> if (dark) darkColorScheme(
        primary = Color(0xFFFB7185),
        onPrimary = Color(0xFF4C0519),
        primaryContainer = Color(0xFF881337),
        onPrimaryContainer = Color(0xFFFFE4E6),
        secondary = Color(0xFFA5B4FC),
        onSecondary = Color(0xFF1E1B4B),
        secondaryContainer = Color(0xFF312E81),
        onSecondaryContainer = Color(0xFFE0E7FF),
        tertiary = Color(0xFF2DD4BF),
        background = Color(0xFF140910),
        onBackground = Color(0xFFFBEBEF),
        surface = Color(0xFF1E1019),
        onSurface = Color(0xFFFBEBEF),
        surfaceVariant = Color(0xFF2E1A27),
        onSurfaceVariant = Color(0xFFD0B2C1),
        outlineVariant = Color(0xFF422738)
    ) else lightColorScheme(
        primary = Color(0xFFE11D48),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFFFE4E6),
        onPrimaryContainer = Color(0xFF4C0519),
        secondary = Color(0xFF4F46E5),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFE0E7FF),
        onSecondaryContainer = Color(0xFF1E1B4B),
        tertiary = Color(0xFF0D9488),
        background = Color(0xFFFFF5F6),
        onBackground = Color(0xFF2B1119),
        surface = Color.White,
        onSurface = Color(0xFF2B1119),
        surfaceVariant = Color(0xFFFBE8EC),
        onSurfaceVariant = Color(0xFF704C57),
        outlineVariant = Color(0xFFEFD2D8)
    )
}

fun buildExtendedColors(palette: WaslPalette, dark: Boolean): WaslExtendedColors {
    val scheme = buildColorScheme(palette, dark)
    return if (dark) WaslExtendedColors(
        incomingBubble = scheme.surfaceVariant,
        outgoingBubble = scheme.primaryContainer,
        outgoingText = scheme.onPrimaryContainer,
        incomingText = scheme.onSurface,
        unreadBadge = scheme.secondary,
        onlineDot = Color(0xFF2DD4BF),
        coralHighlight = Color(0xFFFF8A70),
        tealAccent = Color(0xFF2DD4BF),
        chatCanvas = scheme.background,
        pinnedBanner = scheme.surfaceVariant.copy(alpha = 0.94f),
        storyRingStart = scheme.secondary,
        storyRingEnd = scheme.primary
    ) else WaslExtendedColors(
        incomingBubble = Color.White,
        outgoingBubble = scheme.primary,
        outgoingText = Color.White,
        incomingText = scheme.onSurface,
        unreadBadge = scheme.secondary,
        onlineDot = Color(0xFF10B981),
        coralHighlight = Color(0xFFFF6B4A),
        tealAccent = Color(0xFF0D9488),
        chatCanvas = Color(0xFFEFEFF9),
        pinnedBanner = scheme.primaryContainer.copy(alpha = 0.96f),
        storyRingStart = scheme.secondary,
        storyRingEnd = scheme.primary
    )
}
