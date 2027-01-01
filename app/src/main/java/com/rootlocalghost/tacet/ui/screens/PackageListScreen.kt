package com.rootlocalghost.tacet.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MediumFlexibleTopAppBar
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.FrameRateCategory
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.preferredFrameRate
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.rootlocalghost.tacet.core.shizuku.model.PackageActionType
import com.rootlocalghost.tacet.core.uad.model.DebloatPackageItem
import com.rootlocalghost.tacet.core.uad.model.PackageFilterTab
import com.rootlocalghost.tacet.core.uad.model.PackageSortOrder
import com.rootlocalghost.tacet.core.uad.model.RemovalTier
import com.rootlocalghost.tacet.core.uad.model.UadSyncState
import com.rootlocalghost.tacet.ui.components.ConnectedFilterBar
import com.rootlocalghost.tacet.ui.components.ExpressiveFloatingToolbar
import com.rootlocalghost.tacet.ui.components.RiskBadgeContainer
import com.rootlocalghost.tacet.ui.components.ShizukuRecoveryBanner
import com.rootlocalghost.tacet.ui.components.SlideToConfirmSheet
import com.rootlocalghost.tacet.ui.icons.AppIcon
import com.rootlocalghost.tacet.ui.theme.TacetMonospaceStyles
import com.rootlocalghost.tacet.ui.theme.TacetMotion
import com.rootlocalghost.tacet.ui.theme.LocalRiskTierColors
import com.rootlocalghost.tacet.ui.viewmodel.DebloaterUiState

private val IdlePackageRowShape = RoundedCornerShape(16.dp)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class, ExperimentalLayoutApi::class)
@Composable
fun PackageListScreen(
    state: DebloaterUiState,
    searchQuery: String,
    onSearchQueryChanged: (String) -> Unit,
    onClearSearchAndFilters: () -> Unit,
    onFilterTabSelected: (PackageFilterTab) -> Unit,
    onRiskFilterSelected: (RemovalTier?) -> Unit,
    onSortOrderSelected: (PackageSortOrder) -> Unit,
    onToggleShowSystemOnly: () -> Unit,
    onToggleShowUninstalledOrDisabled: () -> Unit,
    onToggleShowUncategorized: () -> Unit,
    onTogglePackageSelection: (String) -> Unit,
    onSelectAllFiltered: () -> Unit,
    onClearSelection: () -> Unit,
    onInspectPackage: (DebloatPackageItem) -> Unit,
    onDismissInspectPackage: () -> Unit,
    onRequestPackageAction: (DebloatPackageItem, PackageActionType) -> Unit,
    onRequestBatchAction: (PackageActionType) -> Unit,
    onExportSelectedPreset: () -> Unit,
    onConfirmPendingDestructive: () -> Unit,
    onDismissPendingDestructive: () -> Unit,
    onRequestShizukuPermission: () -> Unit,
    onRefresh: () -> Unit,
    onOpenSnapshots: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenSetup: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val focusManager = LocalFocusManager.current
    var showFilterSheet by remember { mutableStateOf(false) }

    BackHandler(enabled = state.selectedPackages.isNotEmpty() || searchQuery.isNotEmpty()) {
        if (state.selectedPackages.isNotEmpty()) {
            onClearSelection()
        } else {
            onSearchQueryChanged("")
            focusManager.clearFocus()
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        Scaffold(
            modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
            contentWindowInsets = WindowInsets.safeDrawing.only(
                WindowInsetsSides.Top + WindowInsetsSides.Horizontal,
            ),
            topBar = {
                MediumFlexibleTopAppBar(
                    title = {
                        Text(
                            text = if (state.selectedPackages.isNotEmpty()) {
                                "${state.selectedPackages.size} selected"
                            } else {
                                "Tacet"
                            },
                            fontWeight = FontWeight.Bold,
                        )
                    },
                    subtitle = {
                        Text(
                            text = when {
                                state.selectedPackages.isNotEmpty() ->
                                    "Tap icon to inspect • Tap row to toggle"
                                searchQuery.isNotBlank() ->
                                    "${state.packages.size} matching packages"
                                else ->
                                    "Silence the bloat • ${state.packages.size} packages"
                            },
                            style = MaterialTheme.typography.labelLarge,
                        )
                    },
                    actions = {
                        IconButton(onClick = onRefresh, shapes = IconButtonDefaults.shapes()) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "Refresh installed packages",
                            )
                        }
                        IconButton(onClick = onOpenSnapshots, shapes = IconButtonDefaults.shapes()) {
                            Icon(
                                imageVector = Icons.Rounded.History,
                                contentDescription = "Snapshots and Presets",
                            )
                        }
                        IconButton(onClick = onOpenSettings, shapes = IconButtonDefaults.shapes()) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = "Settings and Definition Lists",
                            )
                        }
                    },
                    scrollBehavior = scrollBehavior,
                )
            },
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.TopCenter,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 840.dp),
                ) {
                    if (state.isBusyAction || state.syncState == UadSyncState.SYNCING) {
                        LinearWavyProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TextField(
                            value = searchQuery,
                            onValueChange = onSearchQueryChanged,
                            placeholder = {
                                Text(
                                    text = "Search apps...",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            },
                            leadingIcon = {
                                Icon(Icons.Rounded.Search, contentDescription = null)
                            },
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(
                                        onClick = { onSearchQueryChanged("") },
                                        shapes = IconButtonDefaults.shapes(),
                                    ) {
                                        Icon(Icons.Rounded.Clear, contentDescription = "Clear search")
                                    }
                                }
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(
                                onSearch = { focusManager.clearFocus() },
                            ),
                            shape = CircleShape,
                            colors = TextFieldDefaults.colors(
                                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                focusedIndicatorColor = Color.Transparent,
                                unfocusedIndicatorColor = Color.Transparent,
                                disabledIndicatorColor = Color.Transparent,
                            ),
                            modifier = Modifier.weight(1f),
                        )

                        BadgedBox(
                            badge = {
                                if (state.activeFilterCount > 0) {
                                    Badge(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary,
                                    ) {
                                        Text(state.activeFilterCount.toString())
                                    }
                                }
                            },
                        ) {
                            FilledTonalIconButton(
                                onClick = { showFilterSheet = true },
                                shapes = IconButtonDefaults.shapes(),
                                modifier = Modifier.size(52.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Tune,
                                    contentDescription = "Filter and sort packages",
                                )
                            }
                        }
                    }

                    ConnectedFilterBar(
                        selectedTab = state.selectedTab,
                        tabCounts = state.tabCounts,
                        onTabSelected = onFilterTabSelected,
                        modifier = Modifier.padding(top = 4.dp, bottom = 6.dp),
                    )

                    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .preferredFrameRate(FrameRateCategory.High),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 4.dp,
                            bottom = navBarBottom + if (state.selectedPackages.isNotEmpty()) 112.dp else 24.dp,
                        ),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        if (!state.privilegeStatus.isOperational) {
                            item(key = "shizuku_recovery_banner", contentType = "banner") {
                                ShizukuRecoveryBanner(
                                    status = state.privilegeStatus,
                                    onRequestPermission = onRequestShizukuPermission,
                                    onRefreshStatus = onRefresh,
                                    onOpenSetup = onOpenSetup,
                                    modifier = Modifier.padding(bottom = 4.dp),
                                )
                            }
                        }

                    if (state.isLoading && state.packages.isEmpty()) {
                        item(key = "loading_indicator", contentType = "loading") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 48.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                LoadingIndicator(modifier = Modifier.size(56.dp))
                            }
                        }
                    } else if (state.packages.isEmpty()) {
                        item(key = "empty_state", contentType = "empty") {
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 24.dp),
                                shape = MaterialTheme.shapes.extraLarge,
                                color = MaterialTheme.colorScheme.surfaceContainer,
                            ) {
                                Column(
                                    modifier = Modifier.padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Text(
                                        text = "No matching packages",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    Text(
                                        text = if (!state.showUncategorized && state.unclassifiedCount > 0) {
                                            "Unclassified packages (${state.unclassifiedCount}) are currently hidden to keep the list clean."
                                        } else {
                                            "Try clearing your search query or adjusting filter toggles."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    if (!state.showUncategorized && state.unclassifiedCount > 0) {
                                        FilledTonalButton(
                                            onClick = onToggleShowUncategorized,
                                            shapes = ButtonDefaults.shapes(),
                                        ) {
                                            Text("Show Unclassified Packages")
                                        }
                                    }
                                    if (searchQuery.isNotBlank() || state.activeFilterCount > 0) {
                                        TextButton(onClick = onClearSearchAndFilters) {
                                            Text("Clear search & filters")
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        items(
                            items = state.packages,
                            key = { it.packageName },
                            contentType = { "package_row" },
                        ) { item ->
                            val isSelected = item.packageName in state.selectedPackages
                            PackageRowItem(
                                item = item,
                                isSelected = isSelected,
                                inSelectionMode = state.selectedPackages.isNotEmpty(),
                                onInspect = { onInspectPackage(item) },
                                onEnterSelectionMode = { onTogglePackageSelection(item.packageName) },
                                onToggleSelect = { onTogglePackageSelection(item.packageName) },
                            )
                        }
                    }
                }
                }
            }
        }

        ExpressiveFloatingToolbar(
            selectedCount = state.selectedPackages.size,
            hasSelectedActive = state.hasSelectedActive,
            hasSelectedFrozen = state.hasSelectedFrozen,
            hasSelectedUninstalled = state.hasSelectedUninstalled,
            onFreezeSelected = { onRequestBatchAction(PackageActionType.DISABLE_FREEZE) },
            onUnfreezeSelected = { onRequestBatchAction(PackageActionType.ENABLE_UNFREEZE) },
            onRestoreSelected = { onRequestBatchAction(PackageActionType.REINSTALL_USER_0) },
            onUninstallSelected = { onRequestBatchAction(PackageActionType.UNINSTALL_USER_0) },
            onExportPreset = onExportSelectedPreset,
            onSelectAll = onSelectAllFiltered,
            onClearSelection = onClearSelection,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .imePadding()
                .padding(bottom = 16.dp),
        )
    }

    if (showFilterSheet) {
        FilterAndSortSheet(
            state = state,
            onRiskFilterSelected = onRiskFilterSelected,
            onSortOrderSelected = onSortOrderSelected,
            onToggleShowSystemOnly = onToggleShowSystemOnly,
            onToggleShowUninstalledOrDisabled = onToggleShowUninstalledOrDisabled,
            onToggleShowUncategorized = onToggleShowUncategorized,
            onDismiss = { showFilterSheet = false },
        )
    }

    state.inspectedPackage?.let { inspected ->
        PackageDetailSheet(
            item = inspected,
            guardrailReport = state.inspectedGuardrail,
            isInspecting = state.isInspectingDependencies,
            isPrivilegedReady = state.privilegeStatus.isOperational,
            onDismiss = onDismissInspectPackage,
            onAction = { action -> onRequestPackageAction(inspected, action) },
        )
    }

    state.pendingConfirmation?.let { pending ->
        SlideToConfirmSheet(
            targetPackages = pending.packages,
            pendingAction = pending.action,
            guardrailReport = pending.guardrailReport,
            onDismiss = onDismissPendingDestructive,
            onConfirmed = onConfirmPendingDestructive,
        )
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun PackageRowItem(
    item: DebloatPackageItem,
    isSelected: Boolean,
    inSelectionMode: Boolean,
    onInspect: () -> Unit,
    onEnterSelectionMode: () -> Unit,
    onToggleSelect: () -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    val riskPalette = LocalRiskTierColors.current.forTier(item.removalTier)

    val cornerRadius by animateDpAsState(
        targetValue = if (isSelected) 24.dp else 16.dp,
        animationSpec = TacetMotion.dpBouncySpring(),
        label = "rowCorner",
    )

    val containerColor by animateColorAsState(
        targetValue = if (isSelected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        animationSpec = TacetMotion.crispEffectsSpring(),
        label = "rowContainer",
    )

    val iconScale by animateFloatAsState(
        targetValue = if (isSelected) 1.08f else 1.0f,
        animationSpec = TacetMotion.bouncySpatialSpring(),
        label = "checkScale",
    )

    val borderStroke = when {
        isSelected -> BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
        item.removalTier == RemovalTier.UNSAFE -> BorderStroke(1.dp, riskPalette.border.copy(alpha = 0.6f))
        else -> null
    }

    val shape = if (cornerRadius == 16.dp) IdlePackageRowShape else RoundedCornerShape(cornerRadius)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .then(
                if (!inSelectionMode) {
                    Modifier.combinedClickable(
                        onClick = onInspect,
                        onLongClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onEnterSelectionMode()
                        },
                    )
                } else {
                    Modifier
                },
            ),
        shape = shape,
        color = containerColor,
        border = borderStroke,
    ) {
        if (!inSelectionMode) {
            // Normal Mode: tapping anywhere on the card opens Package Details; long-press selects
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                PackageAppIcon(
                    item = item,
                    inSelectionMode = false,
                )

                PackageRowDetails(
                    item = item,
                    modifier = Modifier.weight(1f),
                )
            }
        } else {
            // Selection Mode: split horizontal hitbox (~24% left inspect icon zone | ~76% right selection toggle zone)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Zone 1 (~24% width): Tap opens Package Details Sheet without exiting Selection Mode
                Box(
                    modifier = Modifier
                        .weight(0.24f)
                        .fillMaxHeight()
                        .background(
                            MaterialTheme.colorScheme.surfaceContainerHighest.copy(
                                alpha = if (isSelected) 0.25f else 0.45f,
                            ),
                        )
                        .clickable(
                            role = Role.Button,
                            onClickLabel = "Inspect ${item.appLabel} details",
                            onClick = onInspect,
                        )
                        .semantics {
                            contentDescription = "Inspect ${item.appLabel} details"
                        }
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    PackageAppIcon(
                        item = item,
                        inSelectionMode = true,
                    )
                }

                // Subtle visual separation between inspect zone and toggle zone
                VerticalDivider(
                    modifier = Modifier
                        .fillMaxHeight()
                        .padding(vertical = 10.dp),
                    thickness = 1.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f),
                )

                // Zone 2 (~76% width): Tap anywhere toggles item selection with spring feedback
                Row(
                    modifier = Modifier
                        .weight(0.76f)
                        .fillMaxHeight()
                        .combinedClickable(
                            onClick = onToggleSelect,
                            onLongClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onToggleSelect()
                            },
                        )
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    PackageRowDetails(
                        item = item,
                        modifier = Modifier.weight(1f),
                    )

                    val selectionSpatialSpec = MaterialTheme.motionScheme.fastSpatialSpec<Float>()
                    val selectionEffectsSpec = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
                    AnimatedContent(
                        targetState = isSelected,
                        transitionSpec = {
                            (scaleIn(selectionSpatialSpec) + fadeIn(selectionEffectsSpec)) togetherWith
                                (scaleOut(selectionEffectsSpec) + fadeOut(selectionEffectsSpec))
                        },
                        label = "selectionIcon",
                    ) { checked ->
                        if (checked) {
                            Surface(
                                shape = MaterialShapes.Cookie6Sided.toShape(),
                                color = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier
                                    .size(28.dp)
                                    .graphicsLayer {
                                        scaleX = iconScale
                                        scaleY = iconScale
                                    },
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = "Selected ${item.appLabel}",
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.RadioButtonUnchecked,
                                contentDescription = "Select ${item.appLabel}",
                                tint = MaterialTheme.colorScheme.outline,
                                modifier = Modifier
                                    .size(26.dp)
                                    .graphicsLayer {
                                        scaleX = iconScale
                                        scaleY = iconScale
                                    },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PackageAppIcon(
    item: DebloatPackageItem,
    inSelectionMode: Boolean,
) {
    Box(contentAlignment = Alignment.Center) {
        if (inSelectionMode) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                border = BorderStroke(
                    width = 1.5.dp,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
                ),
                modifier = Modifier.size(54.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    AsyncImage(
                        model = AppIcon(item.packageName),
                        contentDescription = "${item.appLabel} icon",
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape),
                    )
                }
            }
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(18.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Info,
                    contentDescription = null,
                    modifier = Modifier.padding(2.dp),
                )
            }
        } else {
            AsyncImage(
                model = AppIcon(item.packageName),
                contentDescription = "${item.appLabel} icon",
                modifier = Modifier
                    .size(44.dp)
                    .clip(MaterialTheme.shapes.medium),
            )
        }
    }
}

@Composable
private fun PackageRowDetails(
    item: DebloatPackageItem,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = item.appLabel,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
            if (!item.isInstalledForUser0) {
                StatusTag("Uninstalled")
            } else if (!item.isEnabled) {
                StatusTag("Frozen")
            }
        }

        Text(
            text = item.packageName,
            style = TacetMonospaceStyles.packageId,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )

        Spacer(Modifier.height(2.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            RiskBadgeContainer(tier = item.removalTier, compact = true)
            Text(
                text = item.listCategory,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun StatusTag(text: String) {
    Surface(
        shape = MaterialTheme.shapes.extraSmall,
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun FilterAndSortSheet(
    state: DebloaterUiState,
    onRiskFilterSelected: (RemovalTier?) -> Unit,
    onSortOrderSelected: (PackageSortOrder) -> Unit,
    onToggleShowSystemOnly: () -> Unit,
    onToggleShowUninstalledOrDisabled: () -> Unit,
    onToggleShowUncategorized: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
    )
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Filter & Sort",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                )
                if (state.activeFilterCount > 0) {
                    TextButton(
                        onClick = {
                            if (state.selectedRiskFilter != null) onRiskFilterSelected(null)
                            if (state.sortOrder != PackageSortOrder.RISK_TIER) onSortOrderSelected(PackageSortOrder.RISK_TIER)
                            if (state.showSystemOnly) onToggleShowSystemOnly()
                            if (!state.showUninstalledOrDisabled) onToggleShowUninstalledOrDisabled()
                            if (!state.showUncategorized) onToggleShowUncategorized()
                        },
                    ) {
                        Text("Reset")
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Sort by",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    PackageSortOrder.entries.forEach { order ->
                        FilterChip(
                            selected = state.sortOrder == order,
                            onClick = { onSortOrderSelected(order) },
                            label = { Text(order.label) },
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Risk tier",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(
                        RemovalTier.RECOMMENDED,
                        RemovalTier.ADVANCED,
                        RemovalTier.EXPERT,
                        RemovalTier.UNSAFE,
                        RemovalTier.DEVELOPER,
                        RemovalTier.UNKNOWN,
                    ).forEach { tier ->
                        FilterChip(
                            selected = state.selectedRiskFilter == tier,
                            onClick = { onRiskFilterSelected(tier) },
                            label = { Text(tier.label) },
                        )
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                FilterToggleRow(
                    title = "System apps only",
                    subtitle = "Hide user-installed third-party apps",
                    checked = state.showSystemOnly,
                    onCheckedChange = { onToggleShowSystemOnly() },
                )
                FilterToggleRow(
                    title = "Show uninstalled / frozen",
                    subtitle = "Include packages already disabled or removed for User 0",
                    checked = state.showUninstalledOrDisabled,
                    onCheckedChange = { onToggleShowUninstalledOrDisabled() },
                )
                FilterToggleRow(
                    title = "Show unclassified (${state.unclassifiedCount})",
                    subtitle = "Include packages not matched by any enabled definition list",
                    checked = state.showUncategorized,
                    onCheckedChange = { onToggleShowUncategorized() },
                )
            }
        }
    }
}

@Composable
private fun FilterToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
        )
    }
}
