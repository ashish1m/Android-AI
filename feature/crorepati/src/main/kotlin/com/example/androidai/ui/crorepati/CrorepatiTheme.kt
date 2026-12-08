package com.example.androidai.ui.crorepati

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

private val CrorepatiNavyDark = Color(0xFF0B1D3A)
private val CrorepatiCardDark = Color(0xFF13294B)
private val CrorepatiCardVariantDark = Color(0xFF1B3660)
private val CrorepatiOutlineDark = Color(0xFF2D4A77)
private val CrorepatiTextMutedDark = Color(0xFFC7D3E8)

private val CrorepatiBgLight = Color(0xFFF3F6FB)
private val CrorepatiCardLight = Color(0xFFFFFFFF)
private val CrorepatiCardVariantLight = Color(0xFFE4ECF7)
private val CrorepatiOutlineLight = Color(0xFFC2D0E5)
private val CrorepatiTextMutedLight = Color(0xFF425777)

private val CrorepatiGold = Color(0xFFF2C14E)
private val CrorepatiGoldTextLight = Color(0xFF9A6B00)
private val CrorepatiCorrect = Color(0xFF2E9E62)
private val CrorepatiWrong = Color(0xFFD9534F)

@Immutable
data class CrorepatiColors(
    val goldAccent: Color,
    val onGoldAccent: Color,
    val prizeGoldText: Color,
    val correct: Color,
    val onCorrect: Color,
    val wrong: Color,
    val onWrong: Color,
    val cardBackground: Color,
    val cardBorder: Color,
    val ladderUpcoming: Color,
    val disabledContainer: Color,
    val disabledContent: Color,
)

private val DarkCrorepatiColors = CrorepatiColors(
    goldAccent = CrorepatiGold,
    onGoldAccent = CrorepatiNavyDark,
    prizeGoldText = CrorepatiGold,
    correct = CrorepatiCorrect,
    onCorrect = Color.White,
    wrong = CrorepatiWrong,
    onWrong = Color.White,
    cardBackground = CrorepatiCardDark,
    cardBorder = CrorepatiOutlineDark,
    ladderUpcoming = CrorepatiCardVariantDark,
    disabledContainer = Color(0xFF192B48),
    disabledContent = Color(0xFF7D90B0),
)

private val LightCrorepatiColors = CrorepatiColors(
    goldAccent = CrorepatiGold,
    onGoldAccent = CrorepatiNavyDark,
    prizeGoldText = CrorepatiGoldTextLight,
    correct = CrorepatiCorrect,
    onCorrect = Color.White,
    wrong = CrorepatiWrong,
    onWrong = Color.White,
    cardBackground = CrorepatiCardLight,
    cardBorder = CrorepatiOutlineLight,
    ladderUpcoming = CrorepatiCardVariantLight,
    disabledContainer = Color(0xFFE2E7F0),
    disabledContent = Color(0xFF7D8BA1),
)

private val LocalCrorepatiColors = staticCompositionLocalOf { DarkCrorepatiColors }

object CrorepatiTheme {
    val colors: CrorepatiColors
        @Composable
        @ReadOnlyComposable
        get() = LocalCrorepatiColors.current
}

private val CrorepatiDarkColorScheme = darkColorScheme(
    primary = CrorepatiGold,
    onPrimary = CrorepatiNavyDark,
    secondary = CrorepatiCorrect,
    onSecondary = Color.White,
    background = CrorepatiNavyDark,
    onBackground = Color.White,
    surface = CrorepatiCardDark,
    onSurface = Color.White,
    surfaceVariant = CrorepatiCardVariantDark,
    onSurfaceVariant = CrorepatiTextMutedDark,
    outline = CrorepatiOutlineDark,
    error = CrorepatiWrong,
    onError = Color.White,
)

private val CrorepatiLightColorScheme = lightColorScheme(
    primary = CrorepatiGold,
    onPrimary = CrorepatiNavyDark,
    secondary = CrorepatiCorrect,
    onSecondary = Color.White,
    background = CrorepatiBgLight,
    onBackground = CrorepatiNavyDark,
    surface = CrorepatiCardLight,
    onSurface = CrorepatiNavyDark,
    surfaceVariant = CrorepatiCardVariantLight,
    onSurfaceVariant = CrorepatiTextMutedLight,
    outline = CrorepatiOutlineLight,
    error = CrorepatiWrong,
    onError = Color.White,
)

private val CrorepatiTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 34.sp,
        lineHeight = 42.sp,
    ),
    headlineLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Bold,
        fontSize = 30.sp,
        lineHeight = 36.sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 32.sp,
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 28.sp,
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 24.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 22.sp,
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 22.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 20.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Medium,
        fontSize = 16.sp,
        lineHeight = 20.sp,
    ),
)

@Composable
fun AiCrorepatiTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) CrorepatiDarkColorScheme else CrorepatiLightColorScheme
    val semanticColors = if (darkTheme) DarkCrorepatiColors else LightCrorepatiColors

    CompositionLocalProvider(LocalCrorepatiColors provides semanticColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = CrorepatiTypography,
        ) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = MaterialTheme.colorScheme.background,
                content = content,
            )
        }
    }
}
