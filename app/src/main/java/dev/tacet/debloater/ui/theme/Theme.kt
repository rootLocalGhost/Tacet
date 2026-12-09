package dev.tacet.debloater.ui.theme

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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp

/**
 * Official Material 3 Expressive MotionScheme bridge.
 * Delegates spatial (bounds, position, rotation, corner radius) and effects (color, alpha)
 * animations to the active device-aware MaterialTheme.motionScheme.
 */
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
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && darkTheme ->
            dynamicDarkColorScheme(context)

        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
            dynamicLightColorScheme(context)

        darkTheme -> TacetDarkColorScheme
        else -> TacetLightColorScheme
    }

    val riskColors = colorScheme.toRiskTierColors()

    CompositionLocalProvider(
        LocalRiskTierColors provides riskColors,
    ) {
        MaterialExpressiveTheme(
            colorScheme = colorScheme,
            motionScheme = MotionScheme.expressive(),
            shapes = TacetShapes,
            typography = TacetTypography,
            content = content,
        )
    }
}
