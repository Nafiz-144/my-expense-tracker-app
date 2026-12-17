package com.nafiz.expensetracker.core.designsystem

import android.content.res.Configuration
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

enum class WindowWidthClass {
    COMPACT,  // < 600dp
    MEDIUM,   // 600dp .. 839dp
    EXPANDED  // >= 840dp
}

enum class WindowHeightClass {
    COMPACT,  // < 480dp
    MEDIUM,   // 480dp .. 899dp
    EXPANDED  // >= 900dp
}

data class AppAdaptiveInfo(
    val widthClass: WindowWidthClass = WindowWidthClass.COMPACT,
    val heightClass: WindowHeightClass = WindowHeightClass.MEDIUM,
    val screenWidthDp: Dp = 360.dp,
    val screenHeightDp: Dp = 800.dp,
    val isLandscape: Boolean = false
) {
    val useNavigationRail: Boolean
        get() = widthClass != WindowWidthClass.COMPACT

    val isTwoColumnCapable: Boolean
        get() = widthClass != WindowWidthClass.COMPACT
}

val LocalAdaptiveInfo = staticCompositionLocalOf { AppAdaptiveInfo() }

@Composable
fun ProvideAdaptiveInfo(content: @Composable () -> Unit) {
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val widthDp = maxWidth
        val heightDp = maxHeight
        val widthClass = when {
            widthDp < 600.dp -> WindowWidthClass.COMPACT
            widthDp < 840.dp -> WindowWidthClass.MEDIUM
            else -> WindowWidthClass.EXPANDED
        }
        val heightClass = when {
            heightDp < 480.dp -> WindowHeightClass.COMPACT
            heightDp < 900.dp -> WindowHeightClass.MEDIUM
            else -> WindowHeightClass.EXPANDED
        }
        val info = AppAdaptiveInfo(
            widthClass = widthClass,
            heightClass = heightClass,
            screenWidthDp = widthDp,
            screenHeightDp = heightDp,
            isLandscape = isLandscape
        )
        CompositionLocalProvider(LocalAdaptiveInfo provides info) {
            content()
        }
    }
}

@Composable
fun ResponsiveMaxWidthContainer(
    maxWidth: Dp = AppDimensions.maxContentWidth,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.TopCenter
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = maxWidth),
            content = content
        )
    }
}
