package com.observer.core.designsystem

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val Vazirmatn = FontFamily(
    Font(R.font.vazirmatn_regular, FontWeight.Normal),
    Font(R.font.vazirmatn_medium, FontWeight.Medium),
    Font(R.font.vazirmatn_bold, FontWeight.Bold),
)

private val ObserverTypography = Typography(
    displaySmall = TextStyle(fontFamily = Vazirmatn, fontWeight = FontWeight.Bold, fontSize = 32.sp, lineHeight = 44.sp),
    headlineMedium = TextStyle(fontFamily = Vazirmatn, fontWeight = FontWeight.Bold, fontSize = 24.sp, lineHeight = 36.sp),
    titleLarge = TextStyle(fontFamily = Vazirmatn, fontWeight = FontWeight.Medium, fontSize = 20.sp, lineHeight = 32.sp),
    titleMedium = TextStyle(fontFamily = Vazirmatn, fontWeight = FontWeight.Medium, fontSize = 16.sp, lineHeight = 28.sp),
    bodyLarge = TextStyle(fontFamily = Vazirmatn, fontSize = 16.sp, lineHeight = 28.sp),
    bodyMedium = TextStyle(fontFamily = Vazirmatn, fontSize = 14.sp, lineHeight = 24.sp),
    bodySmall = TextStyle(fontFamily = Vazirmatn, fontSize = 12.sp, lineHeight = 20.sp),
    labelLarge = TextStyle(fontFamily = Vazirmatn, fontWeight = FontWeight.Medium, fontSize = 15.sp, lineHeight = 24.sp),
)

private fun darkScheme() = darkColorScheme(
    background = ObserverTokens.background,
    surface = ObserverTokens.surface,
    surfaceVariant = ObserverTokens.surfaceHigh,
    primary = ObserverTokens.primary,
    onPrimary = ObserverTokens.onPrimary,
    onBackground = ObserverTokens.textPrimary,
    onSurface = ObserverTokens.textPrimary,
    onSurfaceVariant = ObserverTokens.textSecondary,
    error = ObserverTokens.error,
    outline = ObserverTokens.border,
)

private fun lightScheme() = lightColorScheme(
    background = ObserverTokens.lightBackground,
    surface = ObserverTokens.lightSurface,
    surfaceVariant = ObserverTokens.lightSurfaceHigh,
    primary = ObserverTokens.lightPrimary,
    onPrimary = ObserverTokens.lightOnPrimary,
    onBackground = ObserverTokens.lightTextPrimary,
    onSurface = ObserverTokens.lightTextPrimary,
    onSurfaceVariant = ObserverTokens.lightTextSecondary,
    error = ObserverTokens.lightError,
    outline = ObserverTokens.lightBorder,
)

@Composable
fun ObserverTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) darkScheme() else lightScheme(),
        typography = ObserverTypography,
        content = content,
    )
}

@Composable
fun isDark(): Boolean = isSystemInDarkTheme()
