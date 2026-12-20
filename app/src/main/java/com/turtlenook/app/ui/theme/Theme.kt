package com.turtlenook.app.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.turtlenook.app.domain.CalmPalette

/*
 * Autism-friendly design choices:
 *  - Low-saturation colours, no pure red, no neon, no high-contrast flashing.
 *  - Dynamic (wallpaper) colour is deliberately NOT used, so the app always looks the same
 *    (predictability matters more than personalisation by wallpaper).
 *  - Large, rounded type with generous line height.
 */

private val ParentScheme = lightColorScheme(
    primary = Color(0xFF3F6E7B),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD5E8EC),
    onPrimaryContainer = Color(0xFF16343C),
    secondary = Color(0xFF6B6F9A),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE3E3F4),
    onSecondaryContainer = Color(0xFF26294A),
    tertiary = Color(0xFF8C6A3F),
    tertiaryContainer = Color(0xFFF6E6CF),
    background = Color(0xFFF6F8F8),
    surface = Color(0xFFF6F8F8),
    surfaceVariant = Color(0xFFE4ECEE),
    onSurfaceVariant = Color(0xFF41494B),
    error = Color(0xFFA2544A),
    errorContainer = Color(0xFFF7E0DB),
)

/*
 * Child palettes set their own muted error colours. Without them Material falls back to its
 * bright red (#B3261E), which can feel alarming to a child. Both pass 4.5:1 on their backgrounds.
 */
private val SoftError = Color(0xFF9A4F45)
private val SoftErrorContainer = Color(0xFFF3DED9)

fun childScheme(palette: CalmPalette): ColorScheme = when (palette) {
    CalmPalette.SOFT_SKY -> lightColorScheme(
        primary = Color(0xFF4F7C8A), onPrimary = Color.White,
        primaryContainer = Color(0xFFD8EAF0), onPrimaryContainer = Color(0xFF1C3A44),
        secondaryContainer = Color(0xFFE7E5F3), onSecondaryContainer = Color(0xFF2E2C4A),
        tertiaryContainer = Color(0xFFF5E9D6), onTertiaryContainer = Color(0xFF45341C),
        background = Color(0xFFF3F7F9), surface = Color(0xFFF3F7F9),
        surfaceVariant = Color(0xFFE3EDF1), onSurfaceVariant = Color(0xFF3E4B50),
        error = SoftError, onError = Color.White, errorContainer = SoftErrorContainer, onErrorContainer = Color(0xFF3E1C17),
    )
    CalmPalette.GENTLE_GREEN -> lightColorScheme(
        primary = Color(0xFF557A5E), onPrimary = Color.White,
        primaryContainer = Color(0xFFDCEBDD), onPrimaryContainer = Color(0xFF1E3524),
        secondaryContainer = Color(0xFFE8EEDC), onSecondaryContainer = Color(0xFF30381F),
        tertiaryContainer = Color(0xFFF1EBD9), onTertiaryContainer = Color(0xFF3F3720),
        background = Color(0xFFF4F7F2), surface = Color(0xFFF4F7F2),
        surfaceVariant = Color(0xFFE4ECE2), onSurfaceVariant = Color(0xFF414B42),
        error = SoftError, onError = Color.White, errorContainer = SoftErrorContainer, onErrorContainer = Color(0xFF3E1C17),
    )
    CalmPalette.WARM_SAND -> lightColorScheme(
        primary = Color(0xFF8A6A4A), onPrimary = Color.White,
        primaryContainer = Color(0xFFF2E4D3), onPrimaryContainer = Color(0xFF3C2A16),
        secondaryContainer = Color(0xFFEDE4DC), onSecondaryContainer = Color(0xFF3B2F25),
        tertiaryContainer = Color(0xFFE2EAE6), onTertiaryContainer = Color(0xFF26352E),
        background = Color(0xFFFAF6F1), surface = Color(0xFFFAF6F1),
        surfaceVariant = Color(0xFFF0E8DF), onSurfaceVariant = Color(0xFF4E453C),
        error = SoftError, onError = Color.White, errorContainer = SoftErrorContainer, onErrorContainer = Color(0xFF3E1C17),
    )
    CalmPalette.LOW_LIGHT -> darkColorScheme(
        primary = Color(0xFF9DB8C0), onPrimary = Color(0xFF15282E),
        primaryContainer = Color(0xFF2B3D43), onPrimaryContainer = Color(0xFFCFDDE1),
        secondaryContainer = Color(0xFF2F3040), onSecondaryContainer = Color(0xFFD3D3E3),
        tertiaryContainer = Color(0xFF3B3326), onTertiaryContainer = Color(0xFFE6D9C3),
        background = Color(0xFF15191B), surface = Color(0xFF15191B),
        surfaceVariant = Color(0xFF23292C), onSurfaceVariant = Color(0xFFB7C1C4),
        onBackground = Color(0xFFD5DBDD), onSurface = Color(0xFFD5DBDD),
        error = Color(0xFFE0A79C), onError = Color(0xFF3E1C17),
        errorContainer = Color(0xFF4A2C27), onErrorContainer = Color(0xFFF3DAD5),
    )
}

private val CalmTypography = Typography().let { base ->
    base.copy(
        displaySmall = base.displaySmall.copy(fontWeight = FontWeight.SemiBold),
        headlineMedium = base.headlineMedium.copy(fontWeight = FontWeight.SemiBold),
        headlineSmall = base.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
        titleLarge = base.titleLarge.copy(fontWeight = FontWeight.SemiBold),
        bodyLarge = TextStyle(fontSize = 18.sp, lineHeight = 26.sp),
        bodyMedium = TextStyle(fontSize = 16.sp, lineHeight = 23.sp),
    )
}

@Composable
fun ParentTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = ParentScheme, typography = CalmTypography, content = content)
}

@Composable
fun ChildTheme(palette: CalmPalette, content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = childScheme(palette), typography = CalmTypography, content = content)
}

/** Soft, distinct tints for the eight feelings (used as card backgrounds, never as warnings). */
object FeelingColors {
    val happy = Color(0xFFF6E7B8)
    val calm = Color(0xFFCFE6DA)
    val sad = Color(0xFFCCDAEC)
    val angry = Color(0xFFEBCFC6)
    val scared = Color(0xFFDDD3EA)
    val frustrated = Color(0xFFEFDCC4)
    val tired = Color(0xFFD9DDE2)
    val overwhelmed = Color(0xFFE3D6DE)
    val faceStroke = Color(0xFF3A4245)
}
