package com.example.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Available Theme IDs
const val THEME_STANDARD_DARK = "standard_dark"
const val THEME_STANDARD_LIGHT = "standard_light"
const val THEME_BIMETALLIC_PEARL = "bimetallic_pearl"

data class AppThemeInfo(
    val id: String,
    val name: String,
    val isPremium: Boolean = false,
    val colorScheme: ColorScheme
)

val AvailableThemes = listOf(
    AppThemeInfo(
        id = THEME_STANDARD_DARK,
        name = "Estándar Oscuro",
        isPremium = false,
        colorScheme = darkColorScheme(
            primary = LuxuryGold,
            onPrimary = LuxuryBlack,
            primaryContainer = Color(0xFF4A3C00),
            onPrimaryContainer = LuxuryGold,
            secondary = LuxuryPurple,
            onSecondary = Color.White,
            secondaryContainer = LuxuryDeepPurple,
            onSecondaryContainer = Color.White,
            tertiary = LuxurySilver,
            onTertiary = LuxuryBlack,
            background = LuxuryBlack,
            onBackground = TextSilver,
            surface = Color(0xFF1A1A1A),
            onSurface = TextWhite,
            surfaceVariant = Color(0xFF2D2D2D),
            onSurfaceVariant = TextSilver,
            error = Color(0xFFCF6679)
        )
    ),
    AppThemeInfo(
        id = THEME_STANDARD_LIGHT,
        name = "Estándar Claro",
        isPremium = false,
        colorScheme = lightColorScheme(
            primary = LuxuryGold,
            onPrimary = LuxuryBlack,
            secondary = LuxuryPurple,
            onSecondary = Color.White,
            tertiary = LuxurySilver,
            onTertiary = LuxuryBlack,
            background = Color(0xFFF2F2F2),
            onBackground = LuxuryBlack,
            surface = Color.White,
            onSurface = LuxuryBlack,
            surfaceVariant = Color(0xFFE0E0E0),
            onSurfaceVariant = Color(0xFF424242)
        )
    ),
    AppThemeInfo(
        id = THEME_BIMETALLIC_PEARL,
        name = "Bimetálico Real Perla",
        isPremium = true,
        colorScheme = darkColorScheme(
            primary = Color(0xFFE5E4E2), // Platinum/Pearl
            onPrimary = Color(0xFF2B2D2F),
            primaryContainer = Color(0xFF3E4144),
            onPrimaryContainer = Color(0xFFE5E4E2),
            secondary = Color(0xFFD4AF37), // Metallic Gold
            onSecondary = Color.Black,
            secondaryContainer = Color(0xFF5D4E12),
            onSecondaryContainer = Color(0xFFD4AF37),
            tertiary = Color(0xFF800080), // Deep Purple
            onTertiary = Color.White,
            background = Color(0xFF0F0F0F),
            onBackground = Color(0xFFF5F5F5),
            surface = Color(0xFF1C1C1C),
            onSurface = Color(0xFFEAEAEA),
            surfaceVariant = Color(0xFF333333),
            onSurfaceVariant = Color(0xFFCCCCCC)
        )
    )
)

@Composable
fun MyApplicationTheme(
    themeId: String = THEME_STANDARD_DARK,
    content: @Composable () -> Unit
) {
    val themeInfo = AvailableThemes.find { it.id == themeId } ?: AvailableThemes[0]
    
    MaterialTheme(
        colorScheme = themeInfo.colorScheme,
        typography = Typography,
        content = content
    )
}
