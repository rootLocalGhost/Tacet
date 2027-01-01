package com.rootlocalghost.tacet.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Dangerous
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.rootlocalghost.tacet.core.uad.model.RemovalTier
import com.rootlocalghost.tacet.ui.theme.LocalRiskTierColors

@Composable
fun RiskBadgeContainer(
    tier: RemovalTier,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    val palette = LocalRiskTierColors.current.forTier(tier)
    val icon: ImageVector = when (tier) {
        RemovalTier.RECOMMENDED -> Icons.Rounded.CheckCircle
        RemovalTier.ADVANCED -> Icons.Rounded.Tune
        RemovalTier.EXPERT -> Icons.Rounded.WarningAmber
        RemovalTier.UNSAFE -> Icons.Rounded.Dangerous
        RemovalTier.DEVELOPER -> Icons.Rounded.Code
        RemovalTier.UNKNOWN -> Icons.AutoMirrored.Rounded.HelpOutline
    }

    val shape = when (tier) {
        RemovalTier.RECOMMENDED, RemovalTier.DEVELOPER -> CircleShape
        RemovalTier.UNSAFE -> MaterialTheme.shapes.extraSmall // Sharp tension for critical risk
        else -> MaterialTheme.shapes.small
    }

    Surface(
        modifier = modifier,
        shape = shape,
        color = palette.container,
        contentColor = palette.onContainer,
        border = BorderStroke(
            width = if (tier == RemovalTier.UNSAFE) 1.5.dp else 1.dp,
            color = palette.border,
        ),
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = if (compact) 8.dp else 10.dp,
                vertical = if (compact) 3.dp else 5.dp,
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(if (compact) 14.dp else 16.dp),
            )
            Text(
                text = tier.label,
                style = if (compact) {
                    MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                } else {
                    MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                },
                maxLines = 1,
            )
        }
    }
}
