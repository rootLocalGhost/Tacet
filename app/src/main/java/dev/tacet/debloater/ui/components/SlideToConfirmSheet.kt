package dev.tacet.debloater.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Dangerous
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import dev.tacet.debloater.core.shizuku.model.DependencyGuardrailReport
import dev.tacet.debloater.core.shizuku.model.PackageActionType
import dev.tacet.debloater.core.uad.model.DebloatPackageItem
import dev.tacet.debloater.ui.theme.TacetMonospaceStyles
import dev.tacet.debloater.ui.theme.TacetMotion
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SlideToConfirmSheet(
    targetPackages: List<DebloatPackageItem>,
    pendingAction: PackageActionType,
    guardrailReport: DependencyGuardrailReport?,
    onDismiss: () -> Unit,
    onConfirmed: () -> Unit,
) {
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
    )
    val primaryItem = targetPackages.firstOrNull() ?: return
    val isBatch = targetPackages.size > 1
    val actionLabel = when (pendingAction) {
        PackageActionType.UNINSTALL_USER_0 -> "Uninstall"
        PackageActionType.DISABLE_FREEZE -> "Freeze"
        PackageActionType.REINSTALL_USER_0 -> "Reinstall"
        PackageActionType.ENABLE_UNFREEZE -> "Unfreeze"
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.errorContainer,
        contentColor = MaterialTheme.colorScheme.onErrorContainer,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    shape = MaterialShapes.SoftBurst.toShape(),
                    color = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError,
                    modifier = Modifier.size(52.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Dangerous,
                            contentDescription = null,
                            modifier = Modifier.size(28.dp),
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isBatch) {
                            "High-Risk Batch $actionLabel (${targetPackages.size} apps)"
                        } else {
                            "Destructive Action Guardrail"
                        },
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = if (isBatch) {
                            "Selection includes Unsafe or Expert system packages."
                        } else {
                            primaryItem.appLabel
                        },
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
            }

            if (!isBatch) {
                Text(
                    text = primaryItem.packageName,
                    style = TacetMonospaceStyles.packageId,
                    color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.85f),
                )
            }

            if (guardrailReport?.requiresElevatedConfirmation == true) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Shield,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(20.dp),
                            )
                            Text(
                                text = "Bootloop Prevention Alert",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }

                        if (guardrailReport.criticalCategories.isNotEmpty()) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                guardrailReport.criticalCategories.forEach { category ->
                                    Surface(
                                        shape = MaterialTheme.shapes.small,
                                        color = MaterialTheme.colorScheme.errorContainer,
                                        contentColor = MaterialTheme.colorScheme.onErrorContainer,
                                    ) {
                                        Text(
                                            text = category.displayName,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        )
                                    }
                                }
                            }
                        }

                        if (guardrailReport.dependentPackages.isNotEmpty()) {
                            Text(
                                text = "Required by: ${guardrailReport.dependentPackages.take(4).joinToString(", ")}",
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }

                        Text(
                            text = "Removing or disabling this package can cause SystemUI crashes, missing keyboard/WebView, or bootloops.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            } else if (primaryItem.description.isNotBlank() && !isBatch) {
                Text(
                    text = primaryItem.description,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }

            SlideToConfirmTrack(
                label = "Slide to $actionLabel",
                onConfirm = onConfirmed,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(onClick = onDismiss) {
                    Text(
                        text = "Cancel",
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        fontWeight = FontWeight.SemiBold,
                    )
                }

                // Accessible single-tap fallback for Switch Access / TalkBack users
                OutlinedButton(
                    onClick = onConfirmed,
                    shapes = ButtonDefaults.shapes(),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.5f)),
                ) {
                    Text(
                        text = "Accessibility Confirm",
                        color = MaterialTheme.colorScheme.onErrorContainer,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SlideToConfirmTrack(
    label: String,
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val thumbSize = 56.dp
    val trackPadding = 4.dp
    val snapSpring = MaterialTheme.motionScheme.fastSpatialSpec<Float>()

    var thresholdHapticFired by remember { mutableStateOf(false) }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(64.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.error.copy(alpha = 0.22f))
            .padding(trackPadding)
            .semantics {
                contentDescription = "$label slider"
                customActions = listOf(
                    CustomAccessibilityAction(label) {
                        onConfirm()
                        true
                    },
                )
            },
        contentAlignment = Alignment.CenterStart,
    ) {
        val maxOffsetPx = with(density) {
            (maxWidth - thumbSize).toPx().coerceAtLeast(1f)
        }
        val offsetX = remember { Animatable(0f) }

        val progress = (offsetX.value / maxOffsetPx).coerceIn(0f, 1f)

        // Progress fill track
        Box(
            modifier = Modifier
                .fillMaxWidth(fraction = ((offsetX.value + with(density) { thumbSize.toPx() }) / (maxOffsetPx + with(density) { thumbSize.toPx() })).coerceIn(0f, 1f))
                .height(thumbSize)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.error.copy(alpha = 0.35f + 0.45f * progress)),
        )

        Text(
            text = if (progress > 0.85f) "Release to confirm" else label,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = (1f - progress * 0.6f).coerceIn(0.4f, 1f)),
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 64.dp),
        )

        val draggableState = rememberDraggableState { delta ->
            scope.launch {
                val next = (offsetX.value + delta).coerceIn(0f, maxOffsetPx)
                offsetX.snapTo(next)
                val fraction = next / maxOffsetPx
                if (fraction >= 0.85f && !thresholdHapticFired) {
                    thresholdHapticFired = true
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                } else if (fraction < 0.75f) {
                    thresholdHapticFired = false
                }
            }
        }

        Surface(
            modifier = Modifier
                .offset { IntOffset(offsetX.value.roundToInt(), 0) }
                .size(thumbSize)
                .draggable(
                    state = draggableState,
                    orientation = Orientation.Horizontal,
                    onDragStopped = {
                        if (offsetX.value >= maxOffsetPx * 0.85f) {
                            offsetX.animateTo(maxOffsetPx, snapSpring)
                            onConfirm()
                        } else {
                            thresholdHapticFired = false
                            offsetX.animateTo(0f, snapSpring)
                        }
                    },
                ),
            shape = RoundedCornerShape((28f - 12f * progress).dp),
            color = MaterialTheme.colorScheme.error,
            contentColor = MaterialTheme.colorScheme.onError,
            shadowElevation = 4.dp,
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                    modifier = Modifier.size(24.dp),
                )
            }
        }
    }
}
