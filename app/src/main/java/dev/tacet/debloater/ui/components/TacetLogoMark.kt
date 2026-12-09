package dev.tacet.debloater.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import dev.tacet.debloater.ui.theme.TacetTheme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Dynamic Material 3 Expressive brand emblem for Tacet ("Silence the bloat").
 * Uses live MaterialTheme.colorScheme roles so it always adapts to system Material You colors.
 */
@Composable
fun TacetLogoMark(
    modifier: Modifier = Modifier,
    showBadge: Boolean = true,
    arcProgress: Float = 1f,
    slashProgress: Float = 1f,
    wavePhase: Float = 0f,
    waveEnergy: Float = 0f,
    badgeMorph: Float = 0.42f,
    badgeRotationDeg: Float = 0f,
    badgeColor: Color = MaterialTheme.colorScheme.primaryContainer,
    badgeStrokeColor: Color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.08f),
    ringColor: Color = MaterialTheme.colorScheme.primary.copy(alpha = 0.72f),
    barsColor: Color = MaterialTheme.colorScheme.primary,
    slashColor: Color = MaterialTheme.colorScheme.tertiary,
) {
    Canvas(modifier = modifier) {
        val minDim = size.minDimension
        val scale = minDim / 108f
        val center = Offset(size.width / 2f, size.height / 2f)
        fun pt(x: Float, y: Float) = Offset(
            x = center.x + (x - 54f) * scale,
            y = center.y + (y - 54f) * scale,
        )

        if (showBadge) {
            val badgePath = Path()
            val steps = 96
            val baseRadius = 46.5f * scale
            val lobeAmp = (3.4f * badgeMorph.coerceIn(0f, 1.2f)) * scale
            for (i in 0..steps) {
                val theta = (i.toFloat() / steps) * (2f * PI.toFloat())
                val r = baseRadius + lobeAmp * cos(8f * theta)
                val px = center.x + r * cos(theta)
                val py = center.y + r * sin(theta)
                if (i == 0) badgePath.moveTo(px, py) else badgePath.lineTo(px, py)
            }
            badgePath.close()

            rotate(degrees = badgeRotationDeg, pivot = center) {
                drawPath(path = badgePath, color = badgeColor)
                drawPath(
                    path = badgePath,
                    color = badgeStrokeColor,
                    style = Stroke(width = 1.6f * scale),
                )
            }
        }

        // Outer orbital precision arcs (radius 29 on 108x108 virtual space)
        val clampedArc = arcProgress.coerceIn(0f, 1f)
        if (clampedArc > 0.01f) {
            val arcRadius = 29f * scale
            val arcTopLeft = Offset(center.x - arcRadius, center.y - arcRadius)
            val arcSize = Size(arcRadius * 2f, arcRadius * 2f)
            val sweep = 134f * clampedArc
            val arcStroke = Stroke(width = 3.5f * scale, cap = StrokeCap.Round)

            drawArc(
                color = ringColor,
                startAngle = 158f,
                sweepAngle = sweep,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = arcStroke,
            )
            drawArc(
                color = ringColor,
                startAngle = 338f,
                sweepAngle = sweep,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = arcStroke,
            )
        }

        // Harmonic bars with optional acoustic vibration before the silence slash settles them
        val barStroke = 5.5f * scale
        val energy = waveEnergy.coerceIn(0f, 1f)
        val leftLift = energy * 4.2f * sin(wavePhase)
        val centerPulse = energy * 3.0f * sin(wavePhase + 1.4f)
        val rightLift = energy * 4.2f * sin(wavePhase + 2.8f)

        // Left upper wave bar
        drawLine(
            color = barsColor,
            start = pt(41f, 43f - leftLift),
            end = pt(41f, 57f + leftLift * 0.5f),
            strokeWidth = barStroke,
            cap = StrokeCap.Round,
        )
        // Center upper wave bar
        drawLine(
            color = barsColor,
            start = pt(54f, 34f - centerPulse),
            end = pt(54f, 44f),
            strokeWidth = barStroke,
            cap = StrokeCap.Round,
        )
        // Center lower wave bar
        drawLine(
            color = barsColor,
            start = pt(54f, 64f),
            end = pt(54f, 74f + centerPulse),
            strokeWidth = barStroke,
            cap = StrokeCap.Round,
        )
        // Right lower wave bar
        drawLine(
            color = barsColor,
            start = pt(67f, 51f - rightLift * 0.5f),
            end = pt(67f, 65f + rightLift),
            strokeWidth = barStroke,
            cap = StrokeCap.Round,
        )

        // Diagonal precision silence slash from (36, 72) to (72, 36)
        val clampedSlash = slashProgress.coerceIn(0f, 1f)
        if (clampedSlash > 0.01f) {
            val startPt = pt(36f, 72f)
            val fullEnd = pt(72f, 36f)
            val currentEnd = Offset(
                x = startPt.x + (fullEnd.x - startPt.x) * clampedSlash,
                y = startPt.y + (fullEnd.y - startPt.y) * clampedSlash,
            )
            drawLine(
                color = slashColor,
                start = startPt,
                end = currentEnd,
                strokeWidth = 6.0f * scale,
                cap = StrokeCap.Round,
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun TacetLogoMarkPreview() {
    TacetTheme {
        Box(
            modifier = Modifier.padding(16.dp),
            contentAlignment = Alignment.Center,
        ) {
            TacetLogoMark(modifier = Modifier.size(108.dp))
        }
    }
}
