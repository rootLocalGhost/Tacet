package dev.tacet.debloater.ui.components

import android.content.Intent
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeveloperMode
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import dev.tacet.debloater.core.shizuku.ShizukuManager
import dev.tacet.debloater.core.shizuku.model.PrivilegeStatus
import dev.tacet.debloater.ui.theme.TacetMotion

/**
 * Non-intrusive runtime recovery & status banner displayed in the main package workspace.
 * Automatically surfaces quick-recovery actions if Shizuku disconnects or permission is revoked.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ShizukuRecoveryBanner(
    status: PrivilegeStatus,
    onRequestPermission: () -> Unit,
    onRefreshStatus: () -> Unit,
    onOpenSetup: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current

    fun launchSafe(intent: Intent?) {
        if (intent == null) return
        runCatching { context.startActivity(intent) }
    }

    if (status is PrivilegeStatus.ShizukuReady || status is PrivilegeStatus.RootReady) {
        val label = when (status) {
            is PrivilegeStatus.ShizukuReady ->
                if (status.isSui) "Tacet Bridge: Sui / Root Active (v${status.version})"
                else "Tacet Bridge: Shizuku Ready (UID ${status.uid})"

            is PrivilegeStatus.RootReady ->
                "Tacet Bridge: Root Fallback (${status.suBanner ?: "uid=0"})"
        }

        Surface(
            modifier = modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    modifier = Modifier.weight(1f),
                )
                IconButton(
                    onClick = onRefreshStatus,
                    modifier = Modifier.size(34.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Refresh Shizuku status",
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
        return
    }

    val (title, subtitle) = when (status) {
        PrivilegeStatus.Checking ->
            "Checking Shizuku Bridge…" to "Probing binder status and optional root fallback."

        PrivilegeStatus.ShizukuNotInstalled ->
            "Shizuku Not Installed" to "Install Shizuku to uninstall or freeze apps without root."

        PrivilegeStatus.ShizukuNotRunning ->
            "Shizuku Service Stopped" to "Start Shizuku via Wireless Debugging to re-enable package actions."

        is PrivilegeStatus.PermissionRequired ->
            "Shizuku Permission Needed" to "Grant binder permission so Tacet can execute package commands."
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize(animationSpec = TacetMotion.bouncySpatialSpring()),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.tertiaryContainer,
        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.5f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.WarningAmber,
                    contentDescription = null,
                    modifier = Modifier.size(22.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                IconButton(onClick = onRefreshStatus, modifier = Modifier.size(36.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Re-check Shizuku connection",
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                when (status) {
                    is PrivilegeStatus.PermissionRequired -> {
                        Button(onClick = onRequestPermission) {
                            Icon(Icons.Rounded.Key, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Grant Permission")
                        }
                    }

                    PrivilegeStatus.ShizukuNotRunning -> {
                        Button(
                            onClick = {
                                launchSafe(
                                    context.packageManager.getLaunchIntentForPackage(ShizukuManager.SHIZUKU_PACKAGE),
                                )
                            },
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Open Shizuku")
                        }
                    }

                    PrivilegeStatus.ShizukuNotInstalled -> {
                        Button(
                            onClick = {
                                launchSafe(
                                    Intent(
                                        Intent.ACTION_VIEW,
                                        "https://shizuku.rikka.app/download/".toUri(),
                                    ),
                                )
                            },
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Get Shizuku")
                        }
                    }

                    PrivilegeStatus.Checking -> Unit
                }

                FilledTonalButton(
                    onClick = {
                        launchSafe(
                            Intent(android.provider.Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS),
                        )
                    },
                ) {
                    Icon(Icons.Rounded.DeveloperMode, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Wireless Debugging")
                }

                TextButton(onClick = onOpenSetup) {
                    Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Setup Guide")
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ShizukuOnboardingCard(
    status: PrivilegeStatus,
    rootFallbackEnabled: Boolean,
    onRequestPermission: () -> Unit,
    onRefreshStatus: () -> Unit,
    onToggleRootFallback: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current

    fun launchSafe(intent: Intent?) {
        if (intent == null) return
        runCatching { context.startActivity(intent) }
    }

    val (headline, body, isReady) = when (status) {
        is PrivilegeStatus.ShizukuReady -> Triple(
            if (status.isSui) "Connected via Sui / Root Bridge" else "Connected & Ready",
            "Shizuku binder authorized (UID ${status.uid}, API v${status.version}). Tacet can execute rootless package operations.",
            true,
        )

        is PrivilegeStatus.RootReady -> Triple(
            "Root Fallback Connected",
            "Running via su (${status.suBanner ?: "uid=0"}).",
            true,
        )

        PrivilegeStatus.Checking -> Triple(
            "Checking Privilege Bridge…",
            "Probing Shizuku binder and optional root fallback…",
            false,
        )

        PrivilegeStatus.ShizukuNotInstalled -> Triple(
            "Not Installed",
            "Install Shizuku and enable Wireless Debugging in Developer Options to silence bloat without root.",
            false,
        )

        PrivilegeStatus.ShizukuNotRunning -> Triple(
            "Service Stopped",
            "Shizuku is installed, but its background binder is not running. Enable Wireless Debugging, open Shizuku, and tap Start.",
            false,
        )

        is PrivilegeStatus.PermissionRequired -> Triple(
            "Permission Required",
            "Shizuku is running! Tap Grant Shizuku Permission below to authorize Tacet.",
            false,
        )
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize(animationSpec = TacetMotion.bouncySpatialSpring()),
        shape = MaterialTheme.shapes.extraLarge,
        color = if (isReady) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        },
        contentColor = if (isReady) {
            MaterialTheme.colorScheme.onPrimaryContainer
        } else {
            MaterialTheme.colorScheme.onSurface
        },
        border = BorderStroke(
            width = 1.dp,
            color = if (isReady) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    shape = if (isReady) MaterialShapes.Cookie9Sided.toShape() else MaterialTheme.shapes.large,
                    color = if (isReady) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.secondaryContainer
                    },
                    contentColor = if (isReady) {
                        MaterialTheme.colorScheme.onPrimary
                    } else {
                        MaterialTheme.colorScheme.onSecondaryContainer
                    },
                    modifier = Modifier.size(48.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (status == PrivilegeStatus.Checking) {
                            LoadingIndicator(modifier = Modifier.size(26.dp))
                        } else {
                            Icon(
                                imageVector = if (isReady) Icons.Rounded.CheckCircle else Icons.Rounded.AdminPanelSettings,
                                contentDescription = null,
                                modifier = Modifier.size(24.dp),
                            )
                        }
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = headline,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = body,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                IconButton(onClick = onRefreshStatus) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Re-check Shizuku connection",
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (status is PrivilegeStatus.PermissionRequired) {
                    Button(onClick = onRequestPermission, shapes = ButtonDefaults.shapes()) {
                        Icon(Icons.Rounded.Key, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Grant Shizuku Permission")
                    }
                } else if (status is PrivilegeStatus.ShizukuNotInstalled) {
                    Button(
                        onClick = {
                            launchSafe(
                                Intent(
                                    Intent.ACTION_VIEW,
                                    "https://shizuku.rikka.app/download/".toUri(),
                                ),
                            )
                        },
                        shapes = ButtonDefaults.shapes(),
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Get Shizuku")
                    }
                }

                if (status !is PrivilegeStatus.ShizukuNotInstalled) {
                    val launchIntent = context.packageManager.getLaunchIntentForPackage(ShizukuManager.SHIZUKU_PACKAGE)
                    if (status == PrivilegeStatus.ShizukuNotRunning) {
                        Button(onClick = { launchSafe(launchIntent) }, shapes = ButtonDefaults.shapes()) {
                            Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Open Shizuku")
                        }
                    } else {
                        FilledTonalButton(onClick = { launchSafe(launchIntent) }, shapes = ButtonDefaults.shapes()) {
                            Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Open Shizuku")
                        }
                    }
                }

                FilledTonalButton(
                    onClick = {
                        launchSafe(
                            Intent(android.provider.Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS),
                        )
                    },
                    shapes = ButtonDefaults.shapes(),
                ) {
                    Icon(Icons.Rounded.DeveloperMode, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Open Wireless Debugging")
                }

                OutlinedButton(onClick = onRefreshStatus, shapes = ButtonDefaults.shapes()) {
                    Text("Re-check")
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Terminal,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Column {
                        Text(
                            text = "Root (su) fallback executor",
                            style = MaterialTheme.typography.labelLarge,
                        )
                        Text(
                            text = "Optional for rooted devices when Shizuku is off",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
                Switch(
                    checked = rootFallbackEnabled,
                    onCheckedChange = onToggleRootFallback,
                )
            }
        }
    }
}
