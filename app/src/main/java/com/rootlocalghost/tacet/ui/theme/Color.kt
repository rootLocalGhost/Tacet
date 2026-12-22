package com.rootlocalghost.tacet.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.expressiveLightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.rootlocalghost.tacet.core.uad.model.RemovalTier

// Static fallback tonal palette (used on pre-Android 12 or when dynamic color is unavailable)
val TacetLightColorScheme = expressiveLightColorScheme().copy(
    primary = Color(0xFF00677F),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFB6EAFF),
    onPrimaryContainer = Color(0xFF001F28),
    secondary = Color(0xFF4C626B),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFCFE6F1),
    onSecondaryContainer = Color(0xFF071E26),
    tertiary = Color(0xFF5A5B7E),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFE1E0FF),
    onTertiaryContainer = Color(0xFF171837),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    surface = Color(0xFFF6FAFC),
    onSurface = Color(0xFF171C1E),
    surfaceVariant = Color(0xFFDCE4E8),
    onSurfaceVariant = Color(0xFF40484C),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF0F4F7),
    surfaceContainer = Color(0xFFEAEFF1),
    surfaceContainerHigh = Color(0xFFE4E9EC),
    surfaceContainerHighest = Color(0xFFDFE3E6),
    outline = Color(0xFF70787D),
    outlineVariant = Color(0xFFC0C8CC),
)

val TacetDarkColorScheme = darkColorScheme(
    primary = Color(0xFF6ED2F5),
    onPrimary = Color(0xFF003544),
    primaryContainer = Color(0xFF004D61),
    onPrimaryContainer = Color(0xFFB6EAFF),
    secondary = Color(0xFFB3CAD5),
    onSecondary = Color(0xFF1E333C),
    secondaryContainer = Color(0xFF344A53),
    onSecondaryContainer = Color(0xFFCFE6F1),
    tertiary = Color(0xFFC3C3EB),
    onTertiary = Color(0xFF2C2D4D),
    tertiaryContainer = Color(0xFF424365),
    onTertiaryContainer = Color(0xFFE1E0FF),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    surface = Color(0xFF0F1417),
    onSurface = Color(0xFFDFE3E6),
    surfaceVariant = Color(0xFF40484C),
    onSurfaceVariant = Color(0xFFC0C8CC),
    surfaceContainerLowest = Color(0xFF0A0F12),
    surfaceContainerLow = Color(0xFF171C1F),
    surfaceContainer = Color(0xFF1B2023),
    surfaceContainerHigh = Color(0xFF252B2E),
    surfaceContainerHighest = Color(0xFF303639),
    outline = Color(0xFF8A9296),
    outlineVariant = Color(0xFF40484C),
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
    val unknown: RiskTierPalette,
) {
    fun forTier(tier: RemovalTier): RiskTierPalette = when (tier) {
        RemovalTier.RECOMMENDED -> recommended
        RemovalTier.ADVANCED -> advanced
        RemovalTier.EXPERT -> expert
        RemovalTier.UNSAFE -> unsafe
        RemovalTier.UNKNOWN -> unknown
    }
}

fun ColorScheme.toRiskTierColors(): RiskTierColors = RiskTierColors(
    recommended = RiskTierPalette(
        container = primaryContainer,
        onContainer = onPrimaryContainer,
        border = primary.copy(alpha = 0.55f),
    ),
    advanced = RiskTierPalette(
        container = secondaryContainer,
        onContainer = onSecondaryContainer,
        border = secondary.copy(alpha = 0.55f),
    ),
    expert = RiskTierPalette(
        container = tertiaryContainer,
        onContainer = onTertiaryContainer,
        border = tertiary.copy(alpha = 0.65f),
    ),
    unsafe = RiskTierPalette(
        container = errorContainer,
        onContainer = onErrorContainer,
        border = error,
    ),
    unknown = RiskTierPalette(
        container = surfaceContainerHigh,
        onContainer = onSurfaceVariant,
        border = outlineVariant,
    ),
)

val LocalRiskTierColors = staticCompositionLocalOf {
    TacetLightColorScheme.toRiskTierColors()
}
