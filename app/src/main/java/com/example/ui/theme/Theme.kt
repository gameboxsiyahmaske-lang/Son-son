package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

enum class RaksDesignStyle(
    val title: String,
    val subtitle: String
) {
    OBSIDIAN_GOLD(
        title = "1 · Obsidian & Liquid Gold",
        subtitle = "Koyu mat atölye, berber salonu atmosferi ve ışıldayan altın detaylar"
    ),
    EMERALD_HERITAGE(
        title = "2 · Zümrüt & Krem Heritage",
        subtitle = "Klasik berber şeridi, zümrüt yeşili, fildişi kartlar ve pirinç dokunuşlar"
    ),
    NEO_STUDIO(
        title = "3 · Neo-Barber Studio",
        subtitle = "Cesur siyah-bakır kontrast, 2 sütunlu büyük hizmet kutuları ve modern çizgi"
    )
}

@Immutable
data class RaksPalette(
    val isDark: Boolean,
    val background: Color,
    val card: Color,
    val cardAlt: Color,
    val border: Color,
    val accent: Color,
    val accentBright: Color,
    val accentSoft: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val heroBg: Color,
    val heroCard: Color,
    val heroText: Color,
    val selectedCardBg: Color,
    val selectedCardText: Color,
    val selectedCardSubtext: Color,
    val selectedCardBorder: Color,
    val primaryButtonBg: Color,
    val primaryButtonText: Color,
    val navBarBg: Color,
    val navIndicator: Color,
    val success: Color,
    val successSoft: Color,
    val danger: Color,
    val dangerSoft: Color
)

val ObsidianGoldPalette = RaksPalette(
    isDark = true,
    background = Color(0xFF090807),
    card = Color(0xFF14120E),
    cardAlt = Color(0xFF1E1A14),
    border = Color(0xFF3A2D1A),
    accent = Color(0xFFD8A444),
    accentBright = Color(0xFFF3CE7A),
    accentSoft = Color(0xFF261E11),
    textPrimary = Color(0xFFF8F4EC),
    textSecondary = Color(0xFFA99E8C),
    heroBg = Color(0xFF090807),
    heroCard = Color(0xFF1A1610),
    heroText = Color(0xFFF8F4EC),
    selectedCardBg = Color(0xFF231B0F),
    selectedCardText = Color(0xFFF8F4EC),
    selectedCardSubtext = Color(0xFFF3CE7A),
    selectedCardBorder = Color(0xFFF3CE7A),
    primaryButtonBg = Color(0xFFD8A444),
    primaryButtonText = Color(0xFF120F0A),
    navBarBg = Color(0xFF0E0D0A),
    navIndicator = Color(0xFF2A2112),
    success = Color(0xFF4ADE80),
    successSoft = Color(0xFF13291B),
    danger = Color(0xFFF87171),
    dangerSoft = Color(0xFF2D1616)
)

val EmeraldHeritagePalette = RaksPalette(
    isDark = false,
    background = Color(0xFFF7F3EB),
    card = Color(0xFFFFFFFF),
    cardAlt = Color(0xFFEFE9DC),
    border = Color(0xFFDFD7C6),
    accent = Color(0xFFC0852B),
    accentBright = Color(0xFFD89D3E),
    accentSoft = Color(0xFFF6EEDF),
    textPrimary = Color(0xFF16241D),
    textSecondary = Color(0xFF5A655E),
    heroBg = Color(0xFF15382A),
    heroCard = Color(0xFF1E4938),
    heroText = Color(0xFFF7F3EB),
    selectedCardBg = Color(0xFF15382A),
    selectedCardText = Color(0xFFF7F3EB),
    selectedCardSubtext = Color(0xFFE2B35A),
    selectedCardBorder = Color(0xFFC0852B),
    primaryButtonBg = Color(0xFF15382A),
    primaryButtonText = Color(0xFFF7F3EB),
    navBarBg = Color(0xFFFFFFFF),
    navIndicator = Color(0xFFE5EFEA),
    success = Color(0xFF1E6F47),
    successSoft = Color(0xFFE7F4ED),
    danger = Color(0xFFA12B24),
    dangerSoft = Color(0xFFFAEBEA)
)

val NeoStudioPalette = RaksPalette(
    isDark = false,
    background = Color(0xFFF3F4F7),
    card = Color(0xFFFFFFFF),
    cardAlt = Color(0xFFE8EAEE),
    border = Color(0xFFD9DCE3),
    accent = Color(0xFFDF6B27),
    accentBright = Color(0xFFF17D38),
    accentSoft = Color(0xFFFCEDE4),
    textPrimary = Color(0xFF121316),
    textSecondary = Color(0xFF5D626E),
    heroBg = Color(0xFF121316),
    heroCard = Color(0xFF1E2025),
    heroText = Color(0xFFF9FAFB),
    selectedCardBg = Color(0xFF121316),
    selectedCardText = Color(0xFFFFFFFF),
    selectedCardSubtext = Color(0xFFF17D38),
    selectedCardBorder = Color(0xFFDF6B27),
    primaryButtonBg = Color(0xFFDF6B27),
    primaryButtonText = Color(0xFFFFFFFF),
    navBarBg = Color(0xFFFFFFFF),
    navIndicator = Color(0xFFFCEDE4),
    success = Color(0xFF1C7C54),
    successSoft = Color(0xFFE6F5EE),
    danger = Color(0xFFC53030),
    dangerSoft = Color(0xFFFDECEC)
)

fun paletteFor(style: RaksDesignStyle): RaksPalette = when (style) {
    RaksDesignStyle.OBSIDIAN_GOLD -> ObsidianGoldPalette
    RaksDesignStyle.EMERALD_HERITAGE -> EmeraldHeritagePalette
    RaksDesignStyle.NEO_STUDIO -> NeoStudioPalette
}

val LocalRaksPalette = staticCompositionLocalOf { ObsidianGoldPalette }
val LocalRaksStyle = staticCompositionLocalOf { RaksDesignStyle.OBSIDIAN_GOLD }

object RaksDesign {
    val palette: RaksPalette
        @Composable get() = LocalRaksPalette.current
    val style: RaksDesignStyle
        @Composable get() = LocalRaksStyle.current
}

val RaksShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp)
)

@Composable
fun RaksTheme(
    designStyle: RaksDesignStyle = RaksDesignStyle.OBSIDIAN_GOLD,
    content: @Composable () -> Unit
) {
    val palette = paletteFor(designStyle)
    val colorScheme = if (palette.isDark) {
        darkColorScheme(
            primary = palette.accent,
            onPrimary = palette.primaryButtonText,
            primaryContainer = palette.accentSoft,
            onPrimaryContainer = palette.textPrimary,
            secondary = palette.heroCard,
            onSecondary = palette.textPrimary,
            secondaryContainer = palette.cardAlt,
            onSecondaryContainer = palette.textPrimary,
            tertiary = palette.success,
            onTertiary = Color.Black,
            tertiaryContainer = palette.successSoft,
            onTertiaryContainer = palette.success,
            background = palette.background,
            onBackground = palette.textPrimary,
            surface = palette.card,
            onSurface = palette.textPrimary,
            surfaceVariant = palette.cardAlt,
            onSurfaceVariant = palette.textSecondary,
            outline = palette.border,
            outlineVariant = palette.border,
            error = palette.danger,
            onError = Color.Black,
            errorContainer = palette.dangerSoft,
            onErrorContainer = palette.danger
        )
    } else {
        lightColorScheme(
            primary = palette.accent,
            onPrimary = palette.primaryButtonText,
            primaryContainer = palette.accentSoft,
            onPrimaryContainer = palette.textPrimary,
            secondary = palette.heroBg,
            onSecondary = palette.heroText,
            secondaryContainer = palette.cardAlt,
            onSecondaryContainer = palette.textPrimary,
            tertiary = palette.success,
            onTertiary = Color.White,
            tertiaryContainer = palette.successSoft,
            onTertiaryContainer = palette.success,
            background = palette.background,
            onBackground = palette.textPrimary,
            surface = palette.card,
            onSurface = palette.textPrimary,
            surfaceVariant = palette.cardAlt,
            onSurfaceVariant = palette.textSecondary,
            outline = palette.border,
            outlineVariant = palette.border,
            error = palette.danger,
            onError = Color.White,
            errorContainer = palette.dangerSoft,
            onErrorContainer = palette.danger
        )
    }

    CompositionLocalProvider(
        LocalRaksPalette provides palette,
        LocalRaksStyle provides designStyle
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = RaksTypography,
            shapes = RaksShapes,
            content = content
        )
    }
}
