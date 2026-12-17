package com.nafiz.expensetracker.core.designsystem

import androidx.compose.ui.graphics.Color

data class SectionAccent(
    val main: Color,
    val soft: Color
)

data class AppColors(
    val isDark: Boolean,
    val primary: Color,
    val primarySoft: Color,
    val primaryText: Color,
    val background: Color,
    val surface: Color,
    val surfaceTranslucent: Color,
    val surfaceElevated: Color,
    val border: Color,
    val text: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val income: Color,
    val incomeSoft: Color,
    val expense: Color,
    val expenseSoft: Color,
    val warning: Color,
    val warningSoft: Color,
    val reports: Color,
    val reportsSoft: Color,
    val settings: Color,
    val settingsSoft: Color,
    val tabBarBg: Color,
    val wallpaperTint: Color,
    val dashboardAccent: SectionAccent,
    val incomeAccent: SectionAccent,
    val expenseAccent: SectionAccent,
    val reportsAccent: SectionAccent,
    val budgetAccent: SectionAccent,
    val settingsAccent: SectionAccent
)

val LightAppColors = AppColors(
    isDark = false,
    primary = Color(0xFF6C3CE9),
    primarySoft = Color(0xFFF2EEFD),
    primaryText = Color(0xFFFFFFFF),
    background = Color(0xFFF9F8FD),
    surface = Color(0xFFFFFFFF),
    surfaceTranslucent = Color(0xEBFFFFFF),
    surfaceElevated = Color(0xFFF3F1FA),
    border = Color(0xFFE9E6F5),
    text = Color(0xFF1A1824),
    textSecondary = Color(0xFF7B788A),
    textMuted = Color(0xFFA09DB0),
    income = Color(0xFF6C3CE9),
    incomeSoft = Color(0xFFF2EEFD),
    expense = Color(0xFFF46B45),
    expenseSoft = Color(0xFFFDF0EB),
    warning = Color(0xFFE9A23B),
    warningSoft = Color(0xFFFDF3E2),
    reports = Color(0xFF6C3CE9),
    reportsSoft = Color(0xFFF2EEFD),
    settings = Color(0xFF64748B),
    settingsSoft = Color(0xFFF1F3F8),
    tabBarBg = Color(0xFFFFFFFF),
    wallpaperTint = Color(0xFFF9F8FD),
    dashboardAccent = SectionAccent(Color(0xFF6C3CE9), Color(0xFFF2EEFD)),
    incomeAccent = SectionAccent(Color(0xFF16A085), Color(0xFFE3F6F2)),
    expenseAccent = SectionAccent(Color(0xFFF46B45), Color(0xFFFDF0EB)),
    reportsAccent = SectionAccent(Color(0xFF6C3CE9), Color(0xFFF2EEFD)),
    budgetAccent = SectionAccent(Color(0xFFE9A23B), Color(0xFFFDF3E2)),
    settingsAccent = SectionAccent(Color(0xFF64748B), Color(0xFFF1F3F8))
)

val DarkAppColors = AppColors(
    isDark = true,
    primary = Color(0xFF8B62FF),
    primarySoft = Color(0xFF282044),
    primaryText = Color(0xFFFFFFFF),
    background = Color(0xFF13111C),
    surface = Color(0xFF1C1928),
    surfaceTranslucent = Color(0xEB1C1928),
    surfaceElevated = Color(0xFF252136),
    border = Color(0xFF2F2A42),
    text = Color(0xFFF4F3FA),
    textSecondary = Color(0xFF9C98B0),
    textMuted = Color(0xFF6E6A82),
    income = Color(0xFF8B62FF),
    incomeSoft = Color(0xFF282044),
    expense = Color(0xFFFF7D5A),
    expenseSoft = Color(0xFF3D2322),
    warning = Color(0xFFF2AE49),
    warningSoft = Color(0xFF3B2E1B),
    reports = Color(0xFF8B62FF),
    reportsSoft = Color(0xFF282044),
    settings = Color(0xFF94A3B8),
    settingsSoft = Color(0xFF252136),
    tabBarBg = Color(0xFF181523),
    wallpaperTint = Color(0xFF13111C),
    dashboardAccent = SectionAccent(Color(0xFF8B62FF), Color(0xFF282044)),
    incomeAccent = SectionAccent(Color(0xFF1ABC9C), Color(0xFF153835)),
    expenseAccent = SectionAccent(Color(0xFFFF7D5A), Color(0xFF3D2322)),
    reportsAccent = SectionAccent(Color(0xFF8B62FF), Color(0xFF282044)),
    budgetAccent = SectionAccent(Color(0xFFF2AE49), Color(0xFF3B2E1B)),
    settingsAccent = SectionAccent(Color(0xFF94A3B8), Color(0xFF252136))
)

fun parseColorHexOrDefault(hex: String?, fallback: Color): Color {
    if (hex.isNullOrBlank()) return fallback
    return try {
        val cleaned = hex.removePrefix("#")
        val value = cleaned.toLong(16)
        when (cleaned.length) {
            6 -> Color(0xFF000000L or value)
            8 -> Color(value)
            else -> fallback
        }
    } catch (_: Exception) {
        fallback
    }
}
