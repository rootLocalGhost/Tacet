package com.rootlocalghost.tacet.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.core.view.WindowCompat
import com.rootlocalghost.tacet.core.uad.model.FontPreset
import com.rootlocalghost.tacet.core.uad.model.ThemeMode

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
object TacetMotion {
    @Composable
    fun <T> fastSpatialSpring(): FiniteAnimationSpec<T> =
        MaterialTheme.motionScheme.fastSpatialSpec()

    @Composable
    fun <T> bouncySpatialSpring(): FiniteAnimationSpec<T> =
        MaterialTheme.motionScheme.defaultSpatialSpec()

    @Composable
    fun <T> slowSpatialSpring(): FiniteAnimationSpec<T> =
        MaterialTheme.motionScheme.slowSpatialSpec()

    @Composable
    fun dpBouncySpring(): FiniteAnimationSpec<Dp> =
        MaterialTheme.motionScheme.fastSpatialSpec()

    @Composable
    fun <T> crispEffectsSpring(): FiniteAnimationSpec<T> =
        MaterialTheme.motionScheme.fastEffectsSpec()

    @Composable
    fun <T> defaultEffectsSpring(): FiniteAnimationSpec<T> =
        MaterialTheme.motionScheme.defaultEffectsSpec()
}

@Composable
fun TacetTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    dynamicColor: Boolean = false,
    fontPreset: FontPreset = FontPreset.GOOGLE_SANS_ROUNDED,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val systemDark = isSystemInDarkTheme()
    val useDark = when (themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.BLACK -> true
    }
    val useBlack = themeMode == ThemeMode.BLACK

    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && useBlack ->
            dynamicDarkColorScheme(context).copy(
                background = TacetBlackColorScheme.background,
                surface = TacetBlackColorScheme.surface,
                surfaceContainerLowest = TacetBlackColorScheme.surfaceContainerLowest,
                surfaceContainerLow = TacetBlackColorScheme.surfaceContainerLow,
                surfaceContainer = TacetBlackColorScheme.surfaceContainer,
                surfaceContainerHigh = TacetBlackColorScheme.surfaceContainerHigh,
                surfaceContainerHighest = TacetBlackColorScheme.surfaceContainerHighest,
            )

        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && useDark ->
            dynamicDarkColorScheme(context)

        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
            dynamicLightColorScheme(context)

        useBlack -> TacetBlackColorScheme
        useDark -> TacetDarkColorScheme
        else -> TacetLightColorScheme
    }

    val semanticColors = when {
        useBlack -> BlackTacetSemanticColors
        useDark -> DarkTacetSemanticColors
        else -> LightTacetSemanticColors
    }

    val riskColors = remember(colorScheme, semanticColors, useDark) {
        colorScheme.toRiskTierColors(semantic = semanticColors, isDark = useDark)
    }

    val typography = remember(fontPreset) {
        buildTacetTypography(fontPreset)
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val insetsController = WindowCompat.getInsetsController(window, view)
            insetsController.isAppearanceLightStatusBars = !useDark
            insetsController.isAppearanceLightNavigationBars = !useDark
        }
    }

    CompositionLocalProvider(
        LocalTacetSemanticColors provides semanticColors,
        LocalRiskTierColors provides riskColors,
    ) {
        MaterialExpressiveTheme(
            colorScheme = colorScheme,
            motionScheme = MotionScheme.expressive(),
            shapes = TacetShapes,
            typography = typography,
            content = content,
        )
    }
}
