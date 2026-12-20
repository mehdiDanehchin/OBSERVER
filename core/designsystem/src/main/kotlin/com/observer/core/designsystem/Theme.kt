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
    displaySmall = TextStyle(fontFamily = Vazirmatn, fontWeight = FontWeight.Bold, fontSize = 34.sp, lineHeight = 46.sp, letterSpacing = 0.2.sp),
    headlineLarge = TextStyle(fontFamily = Vazirmatn, fontWeight = FontWeight.Bold, fontSize = 28.sp, lineHeight = 40.sp),
    headlineMedium = TextStyle(fontFamily = Vazirmatn, fontWeight = FontWeight.Bold, fontSize = 24.sp, lineHeight = 36.sp),
    headlineSmall = TextStyle(fontFamily = Vazirmatn, fontWeight = FontWeight.Bold, fontSize = 21.sp, lineHeight = 32.sp),
    titleLarge = TextStyle(fontFamily = Vazirmatn, fontWeight = FontWeight.Bold, fontSize = 20.sp, lineHeight = 31.sp),
    titleMedium = TextStyle(fontFamily = Vazirmatn, fontWeight = FontWeight.Medium, fontSize = 16.sp, lineHeight = 27.sp),
    titleSmall = TextStyle(fontFamily = Vazirmatn, fontWeight = FontWeight.Medium, fontSize = 14.sp, lineHeight = 22.sp),
    bodyLarge = TextStyle(fontFamily = Vazirmatn, fontSize = 16.sp, lineHeight = 28.sp),
    bodyMedium = TextStyle(fontFamily = Vazirmatn, fontSize = 14.sp, lineHeight = 24.sp),
    bodySmall = TextStyle(fontFamily = Vazirmatn, fontSize = 12.sp, lineHeight = 20.sp),
    labelLarge = TextStyle(fontFamily = Vazirmatn, fontWeight = FontWeight.Medium, fontSize = 15.sp, lineHeight = 24.sp),
    labelMedium = TextStyle(fontFamily = Vazirmatn, fontWeight = FontWeight.Medium, fontSize = 13.sp, lineHeight = 20.sp),
    labelSmall = TextStyle(fontFamily = Vazirmatn, fontWeight = FontWeight.Medium, fontSize = 11.sp, lineHeight = 16.sp, letterSpacing = 0.6.sp),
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
    tertiary = ObserverTokens.warning,
    onTertiary = ObserverTokens.background,
    outline = ObserverTokens.border,
    outlineVariant = ObserverTokens.borderSubtle,
    surfaceContainerLowest = ObserverTokens.backgroundDeep,
    surfaceContainerLow = ObserverTokens.surfaceInset,
    surfaceContainer = ObserverTokens.surface,
    surfaceContainerHigh = ObserverTokens.surfaceRaised,
    surfaceContainerHighest = ObserverTokens.surfaceHigh,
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
    tertiary = ObserverTokens.lightWarning,
    onTertiary = ObserverTokens.lightSurface,
    outline = ObserverTokens.lightBorder,
    outlineVariant = ObserverTokens.lightBorderSubtle,
    surfaceContainerLowest = ObserverTokens.lightBackgroundDeep,
    surfaceContainerLow = ObserverTokens.lightSurfaceInset,
    surfaceContainer = ObserverTokens.lightSurface,
    surfaceContainerHigh = ObserverTokens.lightSurfaceRaised,
    surfaceContainerHighest = ObserverTokens.lightSurfaceHigh,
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
