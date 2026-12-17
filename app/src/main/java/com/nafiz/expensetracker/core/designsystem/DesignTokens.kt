package com.nafiz.expensetracker.core.designsystem

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

object AppSpacing {
    val xxs = 2.dp
    val xs = 4.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 20.dp
    val xxl = 24.dp
}

object AppDimensions {
    val cardPadding = 16.dp
    val cardCornerRadius = 16.dp
    val controlCornerRadius = 12.dp
    val iconBadgeSize = 40.dp
    val minTouchTarget = 48.dp
    val maxFormWidth = 680.dp
    val maxListWidth = 840.dp
    val maxContentWidth = 1140.dp
}

val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(20.dp)
)
