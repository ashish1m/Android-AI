package com.example.androidai.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme = darkColorScheme(
    primary = Purple80,
    secondary = PurpleGrey80,
    tertiary = Pink80
)

private val LightColorScheme = lightColorScheme(
    primary = Purple40,
    secondary = PurpleGrey40,
    tertiary = Pink40
)

private val NotebookLightColors = lightColorScheme(
    primary = NotebookPrimaryLight,
    onPrimary = Color.White,
    secondary = NotebookSecondaryLight,
    background = NotebookBackgroundLight,
    onBackground = NotebookOnBackgroundLight,
    surface = NotebookBackgroundLight,
    onSurface = NotebookOnBackgroundLight,
    surfaceVariant = NotebookSurfaceVariantLight,
    onSurfaceVariant = NotebookOnSurfaceVariantLight,
    outline = NotebookOutlineLight,
    error = NotebookErrorLight,
    tertiary = NotebookErrorLight,
)

private val NotebookDarkColors = darkColorScheme(
    primary = NotebookPrimaryDark,
    onPrimary = NotebookOnPrimaryDark,
    secondary = NotebookSecondaryDark,
    background = NotebookBackgroundDark,
    onBackground = NotebookOnBackgroundDark,
    surface = NotebookSurfaceDark,
    onSurface = NotebookOnBackgroundDark,
    surfaceVariant = NotebookSurfaceVariantDark,
    onSurfaceVariant = NotebookOnSurfaceVariantDark,
    outline = NotebookOutlineDark,
    error = NotebookErrorDark,
    tertiary = NotebookErrorDark,
)

@Composable
fun AndroidAITheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    useNotebookPalette: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        useNotebookPalette -> if (darkTheme) NotebookDarkColors else NotebookLightColors
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }

        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
    ) {
        if (useNotebookPalette) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = MaterialTheme.colorScheme.background,
                content = content,
            )
        } else {
            content()
        }
    }
}
