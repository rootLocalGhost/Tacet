package com.rootlocalghost.tacet.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.rootlocalghost.tacet.core.uad.model.RemovalTier

// Signature Tacet Lime Light palette (:root)
val TacetLightColorScheme = lightColorScheme(
    primary = Color(0xFFB8F229), // --lime-accent
    onPrimary = Color(0xFF141F0D), // --on-lime
    primaryContainer = Color(0xFFE9F9C6), // --lime-soft
    onPrimaryContainer = Color(0xFF3B6300), // --lime-text
    secondary = Color(0xFF4A5A3E), // --text-secondary
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFEFF4E8), // --bg-elevated
    onSecondaryContainer = Color(0xFF141F0D), // --text-primary
    tertiary = Color(0xFF3B6300), // --lime-text
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFE9F9C6), // --lime-soft
    onTertiaryContainer = Color(0xFF141F0D),
    error = Color(0xFFC62828), // --danger
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFDE8E8),
    onErrorContainer = Color(0xFF7F1D1D),
    background = Color(0xFFF7F9F4), // --bg-canvas
    onBackground = Color(0xFF141F0D), // --text-primary
    surface = Color(0xFFF7F9F4), // --bg-canvas
    onSurface = Color(0xFF141F0D), // --text-primary
    surfaceVariant = Color(0xFFEFF4E8), // --bg-elevated
    onSurfaceVariant = Color(0xFF4A5A3E), // --text-secondary
    surfaceContainerLowest = Color(0xFFFFFFFF), // --bg-surface
    surfaceContainerLow = Color(0xFFFFFFFF), // --bg-surface
    surfaceContainer = Color(0xFFEFF4E8), // --bg-elevated
    surfaceContainerHigh = Color(0xFFE5ECDC),
    surfaceContainerHighest = Color(0xFFDCE5CF),
    outline = Color(0xFF4A5A3E), // high-contrast boundary/secondary text
    outlineVariant = Color(0xFFD8E2CA), // --border
)

// Signature Tacet Lime Dark palette ([data-theme="dark"])
val TacetDarkColorScheme = darkColorScheme(
    primary = Color(0xFFC3FF38), // --lime-accent
    onPrimary = Color(0xFF0D110A), // --on-lime
    primaryContainer = Color(0xFF253614), // --lime-soft
    onPrimaryContainer = Color(0xFFC3FF38), // --lime-text
    secondary = Color(0xFF9DB08E), // --text-secondary
    onSecondary = Color(0xFF0D110A),
    secondaryContainer = Color(0xFF1F2918), // --bg-elevated
    onSecondaryContainer = Color(0xFFF1F6EA), // --text-primary
    tertiary = Color(0xFFD2FF66), // --lime-hover
    onTertiary = Color(0xFF0D110A),
    tertiaryContainer = Color(0xFF253614),
    onTertiaryContainer = Color(0xFFF1F6EA),
    error = Color(0xFFFF6B6B), // --danger
    onError = Color(0xFF2B0707),
    errorContainer = Color(0xFF3E1414),
    onErrorContainer = Color(0xFFFFD6D6),
    background = Color(0xFF0D110A), // --bg-canvas
    onBackground = Color(0xFFF1F6EA), // --text-primary
    surface = Color(0xFF0D110A), // --bg-canvas
    onSurface = Color(0xFFF1F6EA), // --text-primary
    surfaceVariant = Color(0xFF1F2918), // --bg-elevated
    onSurfaceVariant = Color(0xFF9DB08E), // --text-secondary
    surfaceContainerLowest = Color(0xFF090C07),
    surfaceContainerLow = Color(0xFF151C10), // --bg-surface
    surfaceContainer = Color(0xFF151C10), // --bg-surface
    surfaceContainerHigh = Color(0xFF1F2918), // --bg-elevated
    surfaceContainerHighest = Color(0xFF28351F),
    outline = Color(0xFF566B46),
    outlineVariant = Color(0xFF2C3B22), // --border
)

// Signature Tacet Lime Black AMOLED palette ([data-theme="black"])
val TacetBlackColorScheme = darkColorScheme(
    primary = Color(0xFFC3FF38), // --lime-accent
    onPrimary = Color(0xFF000000), // --on-lime
    primaryContainer = Color(0xFF1A240E), // --lime-soft
    onPrimaryContainer = Color(0xFFC3FF38), // --lime-text
    secondary = Color(0xFFA3A3A3), // --text-secondary
    onSecondary = Color(0xFF000000),
    secondaryContainer = Color(0xFF141414), // --bg-elevated
    onSecondaryContainer = Color(0xFFF5F5F5), // --text-primary
    tertiary = Color(0xFFD2FF66), // --lime-hover
    onTertiary = Color(0xFF000000),
    tertiaryContainer = Color(0xFF1A240E),
    onTertiaryContainer = Color(0xFFF5F5F5),
    error = Color(0xFFFF6B6B), // --danger
    onError = Color(0xFF000000),
    errorContainer = Color(0xFF2E1111),
    onErrorContainer = Color(0xFFFFD6D6),
    background = Color(0xFF000000), // --bg-canvas
    onBackground = Color(0xFFF5F5F5), // --text-primary
    surface = Color(0xFF000000), // --bg-canvas
    onSurface = Color(0xFFF5F5F5), // --text-primary
    surfaceVariant = Color(0xFF141414), // --bg-elevated
    onSurfaceVariant = Color(0xFFA3A3A3), // --text-secondary
    surfaceContainerLowest = Color(0xFF000000),
    surfaceContainerLow = Color(0xFF0A0A0A), // --bg-surface
    surfaceContainer = Color(0xFF0A0A0A), // --bg-surface
    surfaceContainerHigh = Color(0xFF141414), // --bg-elevated
    surfaceContainerHighest = Color(0xFF1E1E1E),
    outline = Color(0xFF525252),
    outlineVariant = Color(0xFF262626), // --border
)

/**
 * Extra semantic tokens aligned with the Tacet Lime design system.
 */
@Immutable
data class TacetSemanticColors(
    val limeAccent: Color,
    val limeHover: Color,
    val limeText: Color,
    val limeSoft: Color,
    val onLime: Color,
    val success: Color,
    val warning: Color,
    val danger: Color,
)

val LightTacetSemanticColors = TacetSemanticColors(
    limeAccent = Color(0xFFB8F229),
    limeHover = Color(0xFFA3E018),
    limeText = Color(0xFF3B6300),
    limeSoft = Color(0xFFE9F9C6),
    onLime = Color(0xFF141F0D),
    success = Color(0xFF1E7E34),
    warning = Color(0xFFB45309),
    danger = Color(0xFFC62828),
)

val DarkTacetSemanticColors = TacetSemanticColors(
    limeAccent = Color(0xFFC3FF38),
    limeHover = Color(0xFFD2FF66),
    limeText = Color(0xFFC3FF38),
    limeSoft = Color(0xFF253614),
    onLime = Color(0xFF0D110A),
    success = Color(0xFF5CE07B),
    warning = Color(0xFFFBBF24),
    danger = Color(0xFFFF6B6B),
)

val BlackTacetSemanticColors = TacetSemanticColors(
    limeAccent = Color(0xFFC3FF38),
    limeHover = Color(0xFFD2FF66),
    limeText = Color(0xFFC3FF38),
    limeSoft = Color(0xFF1A240E),
    onLime = Color(0xFF000000),
    success = Color(0xFF5CE07B),
    warning = Color(0xFFFBBF24),
    danger = Color(0xFFFF6B6B),
)

@Immutable
data class RiskTierPalette(
    val container: Color,
    val onContainer: Color,
    val border: Color,
)

@Immutable
data class RiskTierColors(
    val recommended: RiskTierPalette,
    val advanced: RiskTierPalette,
    val expert: RiskTierPalette,
    val unsafe: RiskTierPalette,
    val developer: RiskTierPalette,
    val unknown: RiskTierPalette,
) {
    fun forTier(tier: RemovalTier): RiskTierPalette = when (tier) {
        RemovalTier.RECOMMENDED -> recommended
        RemovalTier.ADVANCED -> advanced
        RemovalTier.EXPERT -> expert
        RemovalTier.UNSAFE -> unsafe
        RemovalTier.DEVELOPER -> developer
        RemovalTier.UNKNOWN -> unknown
    }
}

fun ColorScheme.toRiskTierColors(
    semantic: TacetSemanticColors,
    isDark: Boolean,
): RiskTierColors = RiskTierColors(
    recommended = RiskTierPalette(
        container = if (isDark) semantic.success.copy(alpha = 0.16f) else semantic.success.copy(alpha = 0.12f),
        onContainer = semantic.success,
        border = semantic.success.copy(alpha = 0.55f),
    ),
    advanced = RiskTierPalette(
        container = primaryContainer,
        onContainer = onPrimaryContainer,
        border = semantic.limeText.copy(alpha = 0.45f),
    ),
    expert = RiskTierPalette(
        container = if (isDark) semantic.warning.copy(alpha = 0.16f) else semantic.warning.copy(alpha = 0.12f),
        onContainer = semantic.warning,
        border = semantic.warning.copy(alpha = 0.60f),
    ),
    unsafe = RiskTierPalette(
        container = errorContainer,
        onContainer = onErrorContainer,
        border = semantic.danger,
    ),
    developer = RiskTierPalette(
        container = if (isDark) Color(0xFF0E2F38) else Color(0xFFE0F4F8),
        onContainer = if (isDark) Color(0xFF5EEAD4) else Color(0xFF0F766E),
        border = if (isDark) Color(0xFF2DD4BF).copy(alpha = 0.55f) else Color(0xFF0D9488).copy(alpha = 0.50f),
    ),
    unknown = RiskTierPalette(
        container = surfaceContainerHigh,
        onContainer = onSurfaceVariant,
        border = outlineVariant,
    ),
)

val LocalTacetSemanticColors = staticCompositionLocalOf {
    LightTacetSemanticColors
}

val LocalRiskTierColors = staticCompositionLocalOf {
    TacetLightColorScheme.toRiskTierColors(LightTacetSemanticColors, isDark = false)
}
