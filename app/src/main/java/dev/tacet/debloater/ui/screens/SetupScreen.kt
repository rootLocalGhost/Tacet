package dev.tacet.debloater.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.tacet.debloater.ui.components.ShizukuOnboardingCard
import dev.tacet.debloater.ui.components.TacetLogoMark
import dev.tacet.debloater.ui.theme.TacetMotion
import dev.tacet.debloater.ui.viewmodel.SetupUiState
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SetupScreen(
    state: SetupUiState,
    canNavigateBack: Boolean,
    onSetRiskAcknowledged: (Boolean) -> Unit,
    onRequestShizukuPermission: () -> Unit,
    onRefreshStatus: () -> Unit,
    onToggleRootFallback: (Boolean) -> Unit,
    onCompleteSetup: () -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { 3 })
    val pagerSpatialSpring = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()

    // Prevent swiping past Step 2 without acknowledging the safety guardrail
    val allowUserSwipe = pagerState.currentPage != 1 || state.riskAcknowledged

    Scaffold(
        modifier = modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets.safeDrawing,
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                tonalElevation = 2.dp,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    // Expressive Spring Step Dots
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        repeat(3) { idx ->
                            val isActive = pagerState.currentPage == idx
                            val width by animateDpAsState(
                                targetValue = if (isActive) 28.dp else 10.dp,
                                animationSpec = TacetMotion.dpBouncySpring(),
                                label = "stepDotWidth",
                            )
                            val color by animateColorAsState(
                                targetValue = if (isActive) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant
                                },
                                animationSpec = TacetMotion.crispEffectsSpring(),
                                label = "stepDotColor",
                            )
                            Surface(
                                modifier = Modifier
                                    .padding(horizontal = 4.dp)
                                    .height(10.dp)
                                    .width(width),
                                shape = CircleShape,
                                color = color,
                            ) {}
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (pagerState.currentPage > 0) {
                            OutlinedButton(
                                onClick = {
                                    scope.launch {
                                        pagerState.animateScrollToPage(
                                            page = pagerState.currentPage - 1,
                                            animationSpec = pagerSpatialSpring,
                                        )
                                    }
                                },
                                shapes = ButtonDefaults.shapes(),
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Back")
                            }
                        } else if (canNavigateBack) {
                            TextButton(onClick = onNavigateBack) {
                                Text("Close")
                            }
                        } else {
                            Spacer(Modifier.width(1.dp))
                        }

                        when (pagerState.currentPage) {
                            0 -> {
                                Button(
                                    onClick = {
                                        scope.launch {
                                            pagerState.animateScrollToPage(
                                                page = 1,
                                                animationSpec = pagerSpatialSpring,
                                            )
                                        }
                                    },
                                    shapes = ButtonDefaults.shapes(),
                                ) {
                                    Text("Next: Safety Rules")
                                    Spacer(Modifier.width(8.dp))
                                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                                }
                            }

                            1 -> {
                                Button(
                                    onClick = {
                                        scope.launch {
                                            pagerState.animateScrollToPage(
                                                page = 2,
                                                animationSpec = pagerSpatialSpring,
                                            )
                                        }
                                    },
                                    enabled = state.riskAcknowledged,
                                    shapes = ButtonDefaults.shapes(),
                                ) {
                                    Text("Next: Connect Shizuku")
                                    Spacer(Modifier.width(8.dp))
                                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                                }
                            }

                            2 -> {
                                if (state.privilegeStatus.isOperational) {
                                    Button(
                                        onClick = onCompleteSetup,
                                        enabled = state.riskAcknowledged,
                                        shapes = ButtonDefaults.shapes(),
                                    ) {
                                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text("Start Using Tacet")
                                    }
                                } else {
                                    FilledTonalButton(
                                        onClick = onCompleteSetup,
                                        enabled = state.riskAcknowledged,
                                        shapes = ButtonDefaults.shapes(),
                                    ) {
                                        Text("Continue Read-Only")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
    ) { innerPadding ->
        HorizontalPager(
            state = pagerState,
            userScrollEnabled = allowUserSwipe,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) { page ->
            when (page) {
                0 -> SetupCapabilitiesPage()
                1 -> SetupRisksPage(
                    riskAcknowledged = state.riskAcknowledged,
                    onSetRiskAcknowledged = onSetRiskAcknowledged,
                )

                2 -> SetupShizukuPage(
                    state = state,
                    onRequestShizukuPermission = onRequestShizukuPermission,
                    onRefreshStatus = onRefreshStatus,
                    onToggleRootFallback = onToggleRootFallback,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SetupCapabilitiesPage() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                Text(
                    text = "Step 1 of 3 • Welcome to Tacet",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Surface(
                    shape = MaterialShapes.SoftBurst.toShape(),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                    modifier = Modifier.size(72.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        TacetLogoMark(modifier = Modifier.size(52.dp))
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Tacet",
                        style = MaterialTheme.typography.displaySmall,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    Text(
                        text = "Silence the bloat",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
            Text(
                text = "A rootless, offline-first system debloater and package manager powered by Shizuku and curated UAD-Next definition lists.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        FeatureHighlightCard(
            icon = Icons.Rounded.DeleteSweep,
            title = "Rootless Removal (--user 0)",
            description = "Uninstall preinstalled OEM & carrier bloat for your active user profile without unlocking your bootloader or rooting.",
        )

        FeatureHighlightCard(
            icon = Icons.Rounded.AcUnit,
            title = "Non-Destructive Freezing",
            description = "Disable background services and telemetry daemons cleanly with one tap, and unfreeze them anytime.",
        )

        FeatureHighlightCard(
            icon = Icons.Rounded.Shield,
            title = "Bidirectional Bootloop Guardrails",
            description = "Inspects dumpsys packages, WebView/Trichrome/SystemUI providers, and UAD-ng dependencies & neededBy links before removal.",
        )

        FeatureHighlightCard(
            icon = Icons.Rounded.History,
            title = "Instant JSON Rollback Snapshots",
            description = "Every change automatically saves a timestamped rollback snapshot so you can undo or export SAF JSON profiles.",
        )
    }
}

@Composable
private fun SetupRisksPage(
    riskAcknowledged: Boolean,
    onSetRiskAcknowledged: (Boolean) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.errorContainer,
            contentColor = MaterialTheme.colorScheme.onErrorContainer,
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(Icons.Rounded.WarningAmber, contentDescription = null, modifier = Modifier.size(18.dp))
                Text(
                    text = "Step 2 of 3 • Read Before Silencing",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                )
            }
        }

        Text(
            text = "Understand the Risks",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
        )

        RiskWarningCard(
            icon = Icons.Rounded.WarningAmber,
            title = "System Stability & Bootloop Risk",
            description = "Removing core Unsafe or Expert providers (such as SystemUI, WebView, Trichrome, Home Launcher, or InputMethod) can crash Android or cause a bootloop.",
        )

        RiskWarningCard(
            icon = Icons.Rounded.Shield,
            title = "OEM & Feature Breakage",
            description = "Silencing proprietary OEM services may break camera modes, push notifications, contactless pay, or system updates until reinstalled.",
        )

        RiskWarningCard(
            icon = Icons.Rounded.RestartAlt,
            title = "How --user 0 Recovery Works",
            description = "Uninstalled system apps remain in /system until a factory reset, which restores them automatically. You can also restore packages via Tacet Snapshots or ADB.",
        )

        // Explicit Acknowledgment Toggle Card with spatial shape morph
        val ackCorner by animateDpAsState(
            targetValue = if (riskAcknowledged) 28.dp else 16.dp,
            animationSpec = TacetMotion.dpBouncySpring(),
            label = "ackCorner",
        )
        val ackShape = RoundedCornerShape(ackCorner)
        val ackColor by animateColorAsState(
            targetValue = if (riskAcknowledged) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceContainerHigh
            },
            animationSpec = TacetMotion.crispEffectsSpring(),
            label = "ackColor",
        )
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clip(ackShape)
                .clickable { onSetRiskAcknowledged(!riskAcknowledged) },
            shape = ackShape,
            color = ackColor,
            contentColor = if (riskAcknowledged) {
                MaterialTheme.colorScheme.onPrimaryContainer
            } else {
                MaterialTheme.colorScheme.onSurface
            },
            border = BorderStroke(
                width = 1.5.dp,
                color = if (riskAcknowledged) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.outline
                },
            ),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "I understand the risks",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "Required before proceeding to Shizuku setup and package actions.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                Switch(
                    checked = riskAcknowledged,
                    onCheckedChange = onSetRiskAcknowledged,
                )
            }
        }
    }
}

@Composable
private fun SetupShizukuPage(
    state: SetupUiState,
    onRequestShizukuPermission: () -> Unit,
    onRefreshStatus: () -> Unit,
    onToggleRootFallback: (Boolean) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        ) {
            Text(
                text = "Step 3 of 3 • Privilege Bridge",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            )
        }

        Text(
            text = "Connect Shizuku",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
        )
        Text(
            text = "Tacet executes pm uninstall/disable commands through Shizuku's privileged ADB binder (or optional root su fallback).",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        ShizukuOnboardingCard(
            status = state.privilegeStatus,
            rootFallbackEnabled = state.rootFallbackEnabled,
            onRequestPermission = onRequestShizukuPermission,
            onRefreshStatus = onRefreshStatus,
            onToggleRootFallback = onToggleRootFallback,
        )

        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surfaceContainer,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = "Quick Wireless Debugging Steps",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "1. Tap Open Wireless Debugging above and enable it.\n2. Open Shizuku and pair/start via Wireless Debugging.\n3. Return here and tap Grant Shizuku Permission.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun FeatureHighlightCard(
    icon: ImageVector,
    title: String,
    description: String,
) {
    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Surface(
                shape = MaterialShapes.Clover4Leaf.toShape(),
                color = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.size(46.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, modifier = Modifier.size(22.dp))
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun RiskWarningCard(
    icon: ImageVector,
    title: String,
    description: String,
) {
    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.35f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.errorContainer,
                contentColor = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.size(42.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, modifier = Modifier.size(22.dp))
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
