package com.nafiz.expensetracker.core.designsystem

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.nafiz.expensetracker.domain.model.ThemePreference

val LocalAppColors = staticCompositionLocalOf { LightAppColors }
val LocalHasWallpaper = staticCompositionLocalOf { false }

private val AppTypography = Typography(
    displaySmall = TextStyle(
        fontSize = 32.sp,
        lineHeight = 38.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.5).sp,
        fontFeatureSettings = "tnum"
    ),
    headlineMedium = TextStyle(
        fontSize = 24.sp,
        lineHeight = 30.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.3).sp,
        fontFeatureSettings = "tnum"
    ),
    titleLarge = TextStyle(
        fontSize = 20.sp,
        lineHeight = 26.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.2).sp
    ),
    titleMedium = TextStyle(
        fontSize = 16.sp,
        lineHeight = 22.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.1).sp
    ),
    bodyLarge = TextStyle(
        fontSize = 15.sp,
        lineHeight = 21.sp,
        fontWeight = FontWeight.Normal
    ),
    bodyMedium = TextStyle(
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.Normal
    ),
    labelMedium = TextStyle(
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = 0.2.sp
    ),
    labelSmall = TextStyle(
        fontSize = 11.sp,
        lineHeight = 14.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = 0.3.sp
    )
)

@Composable
fun MyExpenseTrackerTheme(
    themePreference: ThemePreference = ThemePreference.SYSTEM,
    hasWallpaper: Boolean = false,
    content: @Composable () -> Unit
) {
    val isDark = when (themePreference) {
        ThemePreference.LIGHT -> false
        ThemePreference.DARK -> true
        ThemePreference.SYSTEM -> isSystemInDarkTheme()
    }
    val appColors = if (isDark) DarkAppColors else LightAppColors

    val materialColorScheme = if (isDark) {
        darkColorScheme(
            primary = appColors.primary,
            onPrimary = appColors.primaryText,
            primaryContainer = appColors.primarySoft,
            background = appColors.background,
            onBackground = appColors.text,
            surface = appColors.surface,
            onSurface = appColors.text,
            surfaceVariant = appColors.surfaceElevated,
            onSurfaceVariant = appColors.textSecondary,
            outline = appColors.border,
            error = appColors.expense
        )
    } else {
        lightColorScheme(
            primary = appColors.primary,
            onPrimary = appColors.primaryText,
            primaryContainer = appColors.primarySoft,
            background = appColors.background,
            onBackground = appColors.text,
            surface = appColors.surface,
            onSurface = appColors.text,
            surfaceVariant = appColors.surfaceElevated,
            onSurfaceVariant = appColors.textSecondary,
            outline = appColors.border,
            error = appColors.expense
        )
    }

    CompositionLocalProvider(
        LocalAppColors provides appColors,
        LocalHasWallpaper provides hasWallpaper
    ) {
        ProvideAdaptiveInfo {
            MaterialTheme(
                colorScheme = materialColorScheme,
                typography = AppTypography,
                shapes = AppShapes,
                content = content
            )
        }
    }
}
