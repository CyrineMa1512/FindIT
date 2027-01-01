package com.example.findit.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.findit.R

data class FindItColors(
    val background: Color,
    val surface: Color,
    val textPrimary: Color,
    val textMuted: Color,
    val brandPink: Color,
    val brandDarkPink: Color,
    val brandYellow: Color,
    val yellowCardText: Color,
    val divider: Color,
    val activePill: Color,
    val activeIcon: Color
)

@Composable
fun rememberFindItColors(isDark: Boolean = isSystemInDarkTheme()): FindItColors {
    return remember(isDark) {
        if (isDark) {
            FindItColors(
                background = Color(0xFF140D12),
                surface = Color(0xFF22161F),
                textPrimary = Color(0xFFF7ECF2),
                textMuted = Color(0xFFBBA7B3),
                brandPink = Color(0xFF9E346B),
                brandDarkPink = Color(0xFFF09CC4),
                brandYellow = Color(0xFF4D3B0E),
                yellowCardText = Color(0xFFFDE68A),
                divider = Color(0xFF33222C),
                activePill = Color(0xFF4A2038),
                activeIcon = Color(0xFFF09CC4)
            )
        } else {
            FindItColors(
                background = Color(0xFFFFF6F9),
                surface = Color(0xFFFFFFFF),
                textPrimary = Color(0xFF3B1E2B),
                textMuted = Color(0xFF7A6472),
                brandPink = Color(0xFFEE85B5),
                brandDarkPink = Color(0xFF8A2E66),
                brandYellow = Color(0xFFFDE68A),
                yellowCardText = Color(0xFF3B1E2B),
                divider = Color(0xFFF3E8EE),
                activePill = Color(0xFFFCE7F3),
                activeIcon = Color(0xFFC94F89)
            )
        }
    }
}

// Font family using the files in res/font/
private val QuicksandFamily = FontFamily(
    Font(R.font.quicksandregular, FontWeight.Normal),
    Font(R.font.quicksand_bold, FontWeight.Bold),
    Font(R.font.quicksand_bold, FontWeight.SemiBold),
    Font(R.font.quicksand_bold, FontWeight.ExtraBold),
    Font(R.font.quicksand_bold, FontWeight.Medium)
)

private val FindItTypography = Typography(
    displayLarge = TextStyle(fontFamily = QuicksandFamily, fontWeight = FontWeight.Bold, fontSize = 34.sp),
    displayMedium = TextStyle(fontFamily = QuicksandFamily, fontWeight = FontWeight.Bold, fontSize = 30.sp),
    displaySmall = TextStyle(fontFamily = QuicksandFamily, fontWeight = FontWeight.ExtraBold, fontSize = 26.sp),
    headlineLarge = TextStyle(fontFamily = QuicksandFamily, fontWeight = FontWeight.Bold, fontSize = 28.sp),
    headlineMedium = TextStyle(fontFamily = QuicksandFamily, fontWeight = FontWeight.Bold, fontSize = 24.sp),
    headlineSmall = TextStyle(fontFamily = QuicksandFamily, fontWeight = FontWeight.Bold, fontSize = 22.sp),
    titleLarge = TextStyle(fontFamily = QuicksandFamily, fontWeight = FontWeight.Bold, fontSize = 20.sp),
    titleMedium = TextStyle(fontFamily = QuicksandFamily, fontWeight = FontWeight.Bold, fontSize = 18.sp),
    titleSmall = TextStyle(fontFamily = QuicksandFamily, fontWeight = FontWeight.Bold, fontSize = 16.sp),
    bodyLarge = TextStyle(fontFamily = QuicksandFamily, fontWeight = FontWeight.Normal, fontSize = 16.sp),
    bodyMedium = TextStyle(fontFamily = QuicksandFamily, fontWeight = FontWeight.Normal, fontSize = 14.sp),
    bodySmall = TextStyle(fontFamily = QuicksandFamily, fontWeight = FontWeight.Normal, fontSize = 12.sp),
    labelLarge = TextStyle(fontFamily = QuicksandFamily, fontWeight = FontWeight.Bold, fontSize = 14.sp),
    labelMedium = TextStyle(fontFamily = QuicksandFamily, fontWeight = FontWeight.Bold, fontSize = 12.sp),
    labelSmall = TextStyle(fontFamily = QuicksandFamily, fontWeight = FontWeight.Bold, fontSize = 11.sp)
)

private val LightColorScheme = lightColorScheme(
    primary = DarkPink,
    secondary = Yellow,
    tertiary = Pink,
    background = LightPink,
    surface = White,
    onPrimary = White,
    onSecondary = DarkText,
    onTertiary = DarkText,
    onBackground = DarkText,
    onSurface = DarkText
)

private val DarkColorScheme = darkColorScheme(
    primary = Pink,
    secondary = Yellow,
    tertiary = DarkPink,
    background = Color(0xFF140D12),
    surface = Color(0xFF22161F),
    onPrimary = Color(0xFF140D12),
    onSecondary = Color(0xFF140D12),
    onTertiary = White,
    onBackground = Color(0xFFF7ECF2),
    onSurface = Color(0xFFF7ECF2)
)

@Composable
fun FindItTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = FindItTypography,
        content = content
    )
}