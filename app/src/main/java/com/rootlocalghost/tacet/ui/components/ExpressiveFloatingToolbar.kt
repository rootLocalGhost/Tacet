package com.rootlocalghost.tacet.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RestoreFromTrash
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material3.Badge
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.rootlocalghost.tacet.ui.theme.TacetMotion

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ExpressiveFloatingToolbar(
    selectedCount: Int,
    hasSelectedActive: Boolean,
    hasSelectedFrozen: Boolean,
    hasSelectedUninstalled: Boolean,
    onFreezeSelected: () -> Unit,
    onUnfreezeSelected: () -> Unit,
    onRestoreSelected: () -> Unit,
    onUninstallSelected: () -> Unit,
    onExportPreset: () -> Unit,
    onSelectAll: () -> Unit,
    onClearSelection: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val showRestorePrimary = hasSelectedUninstalled && !hasSelectedActive && !hasSelectedFrozen
    val showUnfreezePrimary = hasSelectedFrozen && !hasSelectedActive && !hasSelectedUninstalled

    AnimatedVisibility(
        visible = selectedCount > 0,
        modifier = modifier,
        enter = slideInVertically(
            animationSpec = TacetMotion.bouncySpatialSpring(),
            initialOffsetY = { it },
        ) + scaleIn(
            animationSpec = TacetMotion.bouncySpatialSpring(),
            initialScale = 0.85f,
        ) + fadeIn(animationSpec = TacetMotion.crispEffectsSpring()),
        exit = slideOutVertically(
            animationSpec = TacetMotion.crispEffectsSpring(),
            targetOffsetY = { it },
        ) + scaleOut(
            animationSpec = TacetMotion.crispEffectsSpring(),
            targetScale = 0.9f,
        ) + fadeOut(animationSpec = TacetMotion.crispEffectsSpring()),
    ) {
        HorizontalFloatingToolbar(
            expanded = selectedCount > 0,
            colors = FloatingToolbarDefaults.vibrantFloatingToolbarColors(),
            floatingActionButton = {
                FloatingToolbarDefaults.VibrantFloatingActionButton(
                    onClick = when {
                        showRestorePrimary -> onRestoreSelected
                        showUnfreezePrimary -> onUnfreezeSelected
                        else -> onUninstallSelected
                    },
                ) {
                    Icon(
                        imageVector = when {
                            showRestorePrimary -> Icons.Rounded.RestoreFromTrash
                            showUnfreezePrimary -> Icons.Rounded.PlayArrow
                            else -> Icons.Rounded.DeleteForever
                        },
                        contentDescription = when {
                            showRestorePrimary -> "Restore selected packages"
                            showUnfreezePrimary -> "Unfreeze selected packages"
                            else -> "Uninstall selected packages"
                        },
                    )
                }
            },
            content = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(horizontal = 4.dp),
                ) {
                    Badge(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ) {
                        Text(
                            text = selectedCount.toString(),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                        )
                    }

                    Spacer(Modifier.width(2.dp))

                    if (hasSelectedActive) {
                        FilledTonalIconButton(
                            onClick = onFreezeSelected,
                            shapes = IconButtonDefaults.shapes(),
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                contentColor = MaterialTheme.colorScheme.onSurface,
                            ),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AcUnit,
                                contentDescription = "Freeze selected packages",
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }

                    if (hasSelectedFrozen && !showUnfreezePrimary) {
                        FilledTonalIconButton(
                            onClick = onUnfreezeSelected,
                            shapes = IconButtonDefaults.shapes(),
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                contentColor = MaterialTheme.colorScheme.onSurface,
                            ),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = "Unfreeze selected packages",
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }

                    if (hasSelectedUninstalled && !showRestorePrimary) {
                        FilledTonalIconButton(
                            onClick = onRestoreSelected,
                            shapes = IconButtonDefaults.shapes(),
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                contentColor = MaterialTheme.colorScheme.onSurface,
                            ),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.RestoreFromTrash,
                                contentDescription = "Restore selected packages",
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }

                    IconButton(
                        onClick = onSelectAll,
                        shapes = IconButtonDefaults.shapes(),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SelectAll,
                            contentDescription = "Select or deselect all filtered packages",
                        )
                    }

                    IconButton(
                        onClick = onExportPreset,
                        shapes = IconButtonDefaults.shapes(),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FileUpload,
                            contentDescription = "Export selection as JSON preset",
                        )
                    }

                    IconButton(
                        onClick = onClearSelection,
                        shapes = IconButtonDefaults.shapes(),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Clear selection",
                        )
                    }
                }
            },
        )
    }
}
