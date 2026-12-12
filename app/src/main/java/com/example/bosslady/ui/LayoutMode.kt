package com.example.bosslady.ui

import android.app.Activity
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.WindowHeightSizeClass
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext

enum class LayoutMode {
    PHONE_PORTRAIT,
    PHONE_LANDSCAPE,
    TABLET,
}

val LocalLayoutMode = staticCompositionLocalOf { LayoutMode.PHONE_PORTRAIT }

@OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
@Composable
fun rememberLayoutMode(): LayoutMode {
    val activity = LocalContext.current as Activity
    val size = calculateWindowSizeClass(activity)
    return when {
        size.heightSizeClass == WindowHeightSizeClass.Compact -> LayoutMode.PHONE_LANDSCAPE
        size.widthSizeClass == WindowWidthSizeClass.Compact -> LayoutMode.PHONE_PORTRAIT
        else -> LayoutMode.TABLET
    }
}
