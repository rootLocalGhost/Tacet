package com.rootlocalghost.tacet

import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.OpenableColumns
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.FrameRateCategory
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.preferredFrameRate
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import dagger.hilt.android.AndroidEntryPoint
import com.rootlocalghost.tacet.core.shizuku.model.PackageActionType
import com.rootlocalghost.tacet.ui.components.TacetLaunchOverlay
import com.rootlocalghost.tacet.ui.components.TacetNotificationHost
import com.rootlocalghost.tacet.ui.components.TacetNotificationIcon
import com.rootlocalghost.tacet.ui.components.TacetNotificationTone
import com.rootlocalghost.tacet.ui.components.rememberTacetNotificationState
import com.rootlocalghost.tacet.ui.screens.ChangelogScreen
import com.rootlocalghost.tacet.ui.screens.DefinitionListsScreen
import com.rootlocalghost.tacet.ui.screens.PackageListScreen
import com.rootlocalghost.tacet.ui.screens.SettingsScreen
import com.rootlocalghost.tacet.ui.screens.SetupScreen
import com.rootlocalghost.tacet.ui.screens.SnapshotManagerScreen
import com.rootlocalghost.tacet.ui.theme.TacetTheme
import com.rootlocalghost.tacet.ui.viewmodel.DebloaterEvent
import com.rootlocalghost.tacet.ui.viewmodel.MainViewModel
import com.rootlocalghost.tacet.ui.viewmodel.SettingsEvent
import com.rootlocalghost.tacet.ui.viewmodel.SettingsViewModel
import com.rootlocalghost.tacet.ui.viewmodel.SetupViewModel
import com.rootlocalghost.tacet.ui.viewmodel.SnapshotsEvent
import com.rootlocalghost.tacet.ui.viewmodel.SnapshotsViewModel
import kotlinx.serialization.Serializable

@Serializable
private data object SetupRoute : NavKey

@Serializable
private data object PackagesRoute : NavKey

@Serializable
private data object SnapshotsRoute : NavKey

@Serializable
private data object SettingsRoute : NavKey

@Serializable
private data object DefinitionListsRoute : NavKey

@Serializable
private data object ChangelogRoute : NavKey

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    private var maxSupportedRefreshRate: Float = 120f

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        var keepOsSplash = true
        splashScreen.setKeepOnScreenCondition { keepOsSplash }
        splashScreen.setOnExitAnimationListener { splashProvider ->
            splashProvider.view.animate()
                .alpha(0f)
                .setDuration(140L)
                .withEndAction { splashProvider.remove() }
                .start()
        }

        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        maxSupportedRefreshRate = unlockHighestDisplayRefreshRate()
        setContent {
            val settingsViewModel: SettingsViewModel = hiltViewModel()
            val settingsState by settingsViewModel.uiState.collectAsStateWithLifecycle()
            TacetTheme(
                themeMode = settingsState.themeMode,
                dynamicColor = settingsState.dynamicColorEnabled,
                fontPreset = settingsState.fontPreset,
            ) {
                TacetApp(
                    preferredRefreshRateHz = maxSupportedRefreshRate,
                    settingsViewModel = settingsViewModel,
                    onInitialRouteReady = { keepOsSplash = false },
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        maxSupportedRefreshRate = unlockHighestDisplayRefreshRate()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            maxSupportedRefreshRate = unlockHighestDisplayRefreshRate()
        }
    }

    /**
     * Requests the highest native display refresh rate (e.g., 120Hz/144Hz) and opts out of
     * Android 15+ Adaptive Refresh Rate power-saving downclocking and OEM 90Hz caps (e.g. Infinix XOS).
     */
    private fun unlockHighestDisplayRefreshRate(): Float {
        val activeDisplay = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            display
        } else {
            @Suppress("DEPRECATION")
            windowManager.defaultDisplay
        } ?: return 120f

        val currentMode = activeDisplay.mode
        val supportedModes = activeDisplay.supportedModes
        val bestMode = supportedModes
            .filter {
                it.physicalWidth == currentMode.physicalWidth &&
                    it.physicalHeight == currentMode.physicalHeight
            }
            .maxByOrNull { it.refreshRate }
            ?: supportedModes.maxByOrNull { it.refreshRate }
            ?: currentMode

        val params = window.attributes
        if (params.preferredDisplayModeId != bestMode.modeId ||
            params.preferredRefreshRate != bestMode.refreshRate
        ) {
            params.preferredDisplayModeId = bestMode.modeId
            params.preferredRefreshRate = bestMode.refreshRate
            window.attributes = params
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
            window.setFrameRateBoostOnTouchEnabled(true)
            window.setFrameRatePowerSavingsBalanced(false)
        }

        return bestMode.refreshRate.coerceAtLeast(60f)
    }
}

@Composable
private fun TacetApp(
    preferredRefreshRateHz: Float,
    settingsViewModel: SettingsViewModel,
    onInitialRouteReady: () -> Unit,
) {
    val setupViewModel: SetupViewModel = hiltViewModel()
    val setupState by setupViewModel.uiState.collectAsStateWithLifecycle()
    var showLaunchAnimation by rememberSaveable { mutableStateOf(true) }

    // Wait for first DataStore emission so OS splash hands off cleanly with zero flicker
    val onboardingCompleted = setupState.onboardingCompleted
    LaunchedEffect(onboardingCompleted) {
        if (onboardingCompleted != null) {
            onInitialRouteReady()
        }
    }

    if (onboardingCompleted == null) {
        Box(modifier = Modifier.fillMaxSize())
        return
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .preferredFrameRate(preferredRefreshRateHz)
            .preferredFrameRate(FrameRateCategory.High),
    ) {
        TacetNavHost(
            startRoute = if (onboardingCompleted) PackagesRoute else SetupRoute,
            setupViewModel = setupViewModel,
            settingsViewModel = settingsViewModel,
        )

        if (showLaunchAnimation) {
            TacetLaunchOverlay(
                onFinished = { showLaunchAnimation = false },
            )
        }
    }
}

@Composable
private fun TacetNavHost(
    startRoute: NavKey,
    setupViewModel: SetupViewModel,
    settingsViewModel: SettingsViewModel,
) {
    val context = LocalContext.current
    val notificationState = rememberTacetNotificationState()
    val backStack = rememberNavBackStack(startRoute)

    var pendingSafJsonContent by remember { mutableStateOf<String?>(null) }
    var pendingImportedListJson by remember { mutableStateOf<Pair<String, String>?>(null) }

    val mainViewModel: MainViewModel = hiltViewModel()
    val snapshotsViewModel: SnapshotsViewModel = hiltViewModel()

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        mainViewModel.onRefreshPrivilegeStatus()
        settingsViewModel.onRefreshPrivilegeStatus()
        setupViewModel.onRefreshStatus()
    }

    val safCreateLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        val content = pendingSafJsonContent
        pendingSafJsonContent = null
        if (uri != null && content != null) {
            runCatching {
                val stream = context.contentResolver.openOutputStream(uri)
                    ?: error("Unable to open destination file")
                stream.bufferedWriter().use { writer ->
                    writer.write(content)
                }
            }.onSuccess {
                notificationState.show(
                    title = "Export Saved",
                    message = "Saved JSON via Storage Access Framework",
                    tone = TacetNotificationTone.SUCCESS,
                )
            }.onFailure { err ->
                notificationState.show(
                    title = "Export Failed",
                    message = err.message ?: "Unable to write JSON file",
                    tone = TacetNotificationTone.ERROR,
                )
            }
        }
    }

    val safOpenPresetLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.onSuccess { rawJson ->
                if (!rawJson.isNullOrBlank()) {
                    snapshotsViewModel.onImportPresetJson(rawJson)
                }
            }.onFailure { err ->
                notificationState.show(
                    title = "Read Failed",
                    message = err.message ?: "Could not open preset file",
                    tone = TacetNotificationTone.ERROR,
                )
            }
        }
    }

    val safOpenDefinitionListLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            runCatching {
                val rawJson = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                val fileName = resolveDisplayName(context.contentResolver, uri)
                    ?.removeSuffix(".json")
                    ?.ifBlank { "Custom Imported List" }
                    ?: "Custom Imported List"
                fileName to rawJson.orEmpty()
            }.onSuccess { (suggestedName, rawJson) ->
                if (rawJson.isNotBlank()) {
                    pendingImportedListJson = suggestedName to rawJson
                }
            }.onFailure { err ->
                notificationState.show(
                    title = "Read Failed",
                    message = err.message ?: "Could not open JSON list",
                    tone = TacetNotificationTone.ERROR,
                )
            }
        }
    }

    LaunchedEffect(mainViewModel) {
        mainViewModel.events.collect { event ->
            when (event) {
                is DebloaterEvent.ShowMessage -> {
                    val tone = if (event.isError) TacetNotificationTone.ERROR else TacetNotificationTone.SUCCESS
                    val iconType = when {
                        event.isError -> TacetNotificationIcon.ERROR
                        event.actionType == PackageActionType.UNINSTALL_USER_0 -> TacetNotificationIcon.UNINSTALL
                        event.actionType == PackageActionType.DISABLE_FREEZE -> TacetNotificationIcon.FREEZE
                        event.actionType == PackageActionType.REINSTALL_USER_0 ||
                            event.actionType == PackageActionType.ENABLE_UNFREEZE -> TacetNotificationIcon.RESTORE
                        else -> TacetNotificationIcon.CHECK
                    }
                    val target = event.undoTarget
                    val undoAct = event.undoAction
                    notificationState.show(
                        title = event.title,
                        message = event.message,
                        tone = tone,
                        iconType = iconType,
                        actionLabel = if (target != null && undoAct != null) "Undo" else null,
                        onAction = if (target != null && undoAct != null) {
                            { mainViewModel.onUndoQuickAction(target, undoAct) }
                        } else {
                            null
                        },
                    )
                }

                is DebloaterEvent.RequestSafPresetExport -> {
                    pendingSafJsonContent = event.jsonContent
                    safCreateLauncher.launch(event.suggestedFileName)
                }
            }
        }
    }

    LaunchedEffect(snapshotsViewModel) {
        snapshotsViewModel.events.collect { event ->
            when (event) {
                is SnapshotsEvent.ShowMessage -> {
                    notificationState.show(
                        title = event.title,
                        message = event.message,
                        tone = if (event.isError) TacetNotificationTone.ERROR else TacetNotificationTone.SUCCESS,
                    )
                }

                is SnapshotsEvent.RequestSafWriteJson -> {
                    pendingSafJsonContent = event.jsonContent
                    safCreateLauncher.launch(event.suggestedFileName)
                }
            }
        }
    }

    LaunchedEffect(settingsViewModel) {
        settingsViewModel.events.collect { event ->
            when (event) {
                is SettingsEvent.ShowMessage -> {
                    notificationState.show(
                        title = event.title,
                        message = event.message,
                        tone = if (event.isError) TacetNotificationTone.ERROR else TacetNotificationTone.SUCCESS,
                    )
                }
            }
        }
    }

    val spatialSpec = MaterialTheme.motionScheme.defaultSpatialSpec<androidx.compose.ui.unit.IntOffset>()
    val scaleSpec = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
    val effectsSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()

    Box(modifier = Modifier.fillMaxSize()) {
        NavDisplay(
            backStack = backStack,
            onBack = { backStack.removeLastOrNull() },
            transitionSpec = {
                (slideInHorizontally(animationSpec = spatialSpec) { it / 4 } +
                    fadeIn(animationSpec = effectsSpec)) togetherWith
                    (slideOutHorizontally(animationSpec = spatialSpec) { -it / 6 } +
                        fadeOut(animationSpec = effectsSpec))
            },
            popTransitionSpec = {
                (slideInHorizontally(animationSpec = spatialSpec) { -it / 6 } +
                    fadeIn(animationSpec = effectsSpec)) togetherWith
                    (slideOutHorizontally(animationSpec = spatialSpec) { it / 4 } +
                        scaleOut(animationSpec = scaleSpec, targetScale = 0.96f) +
                        fadeOut(animationSpec = effectsSpec))
            },
            predictivePopTransitionSpec = {
                (slideInHorizontally(animationSpec = spatialSpec) { -it / 6 } +
                    fadeIn(animationSpec = effectsSpec)) togetherWith
                    (slideOutHorizontally(animationSpec = spatialSpec) { it / 4 } +
                        scaleOut(animationSpec = scaleSpec, targetScale = 0.94f) +
                        fadeOut(animationSpec = effectsSpec))
            },
            entryDecorators = listOf(
                rememberSaveableStateHolderNavEntryDecorator(),
                rememberViewModelStoreNavEntryDecorator(),
            ),
            entryProvider = entryProvider {
                entry<SetupRoute> {
                    val state by setupViewModel.uiState.collectAsStateWithLifecycle()
                    val canNavigateBack = backStack.size > 1
                    SetupScreen(
                        state = state,
                        canNavigateBack = canNavigateBack,
                        onSetRiskAcknowledged = setupViewModel::onSetRiskAcknowledged,
                        onRequestShizukuPermission = setupViewModel::onRequestShizukuPermission,
                        onRefreshStatus = setupViewModel::onRefreshStatus,
                        onToggleRootFallback = setupViewModel::onToggleRootFallback,
                        onCompleteSetup = {
                            setupViewModel.onCompleteOnboarding {
                                if (backStack.size > 1) {
                                    backStack.removeLastOrNull()
                                } else {
                                    backStack.clear()
                                    backStack.add(PackagesRoute)
                                }
                            }
                        },
                        onNavigateBack = { backStack.removeLastOrNull() },
                    )
                }

                entry<PackagesRoute> {
                    val state by mainViewModel.uiState.collectAsStateWithLifecycle()
                    val searchQuery by mainViewModel.searchQuery.collectAsStateWithLifecycle()
                    PackageListScreen(
                        state = state,
                        searchQuery = searchQuery,
                        onSearchQueryChanged = mainViewModel::onSearchQueryChanged,
                        onClearSearchAndFilters = mainViewModel::onClearSearchAndFilters,
                        onFilterTabSelected = mainViewModel::onFilterTabSelected,
                        onRiskFilterSelected = mainViewModel::onRiskFilterSelected,
                        onSortOrderSelected = mainViewModel::onSortOrderSelected,
                        onToggleShowSystemOnly = mainViewModel::onToggleShowSystemOnly,
                        onToggleShowUninstalledOrDisabled = mainViewModel::onToggleShowUninstalledOrDisabled,
                        onToggleShowUncategorized = mainViewModel::onToggleShowUncategorized,
                        onTogglePackageSelection = mainViewModel::onTogglePackageSelection,
                        onSelectAllFiltered = mainViewModel::onSelectAllFiltered,
                        onClearSelection = mainViewModel::onClearSelection,
                        onInspectPackage = mainViewModel::onInspectPackage,
                        onDismissInspectPackage = mainViewModel::onDismissInspectPackage,
                        onRequestPackageAction = mainViewModel::onRequestPackageAction,
                        onRequestBatchAction = mainViewModel::onRequestBatchAction,
                        onExportSelectedPreset = mainViewModel::onExportSelectedAsPreset,
                        onConfirmPendingDestructive = mainViewModel::onConfirmPendingDestructive,
                        onDismissPendingDestructive = mainViewModel::onDismissPendingDestructive,
                        onRequestShizukuPermission = mainViewModel::onRequestShizukuPermission,
                        onRefresh = mainViewModel::onRefresh,
                        onOpenSnapshots = {
                            if (backStack.lastOrNull() != SnapshotsRoute) {
                                backStack.add(SnapshotsRoute)
                            }
                        },
                        onOpenSettings = {
                            if (backStack.lastOrNull() != SettingsRoute) {
                                backStack.add(SettingsRoute)
                            }
                        },
                        onOpenSetup = {
                            if (backStack.lastOrNull() != SetupRoute) {
                                backStack.add(SetupRoute)
                            }
                        },
                    )
                }

                entry<SnapshotsRoute> {
                    val state by snapshotsViewModel.uiState.collectAsStateWithLifecycle()
                    SnapshotManagerScreen(
                        state = state,
                        onNavigateBack = { backStack.removeLastOrNull() },
                        onSyncUadFromGitHub = snapshotsViewModel::onSyncUadFromGitHub,
                        onCreateRecommendedPreset = snapshotsViewModel::onCreateRecommendedPreset,
                        onImportPresetJsonClick = {
                            safOpenPresetLauncher.launch(arrayOf("application/json", "text/plain"))
                        },
                        onApplyPreset = snapshotsViewModel::onApplyPreset,
                        onExportPreset = snapshotsViewModel::onExportPresetJson,
                        onDeletePreset = snapshotsViewModel::onDeletePreset,
                        onExportAllSnapshots = snapshotsViewModel::onExportSnapshotsJson,
                        onRollbackSnapshot = snapshotsViewModel::onRollbackSnapshot,
                    )
                }

                entry<SettingsRoute> {
                    val state by settingsViewModel.uiState.collectAsStateWithLifecycle()
                    SettingsScreen(
                        state = state,
                        onNavigateBack = { backStack.removeLastOrNull() },
                        onOpenDefinitionLists = {
                            if (backStack.lastOrNull() != DefinitionListsRoute) {
                                backStack.add(DefinitionListsRoute)
                            }
                        },
                        onOpenSetup = {
                            if (backStack.lastOrNull() != SetupRoute) {
                                backStack.add(SetupRoute)
                            }
                        },
                        onOpenSnapshots = {
                            if (backStack.lastOrNull() != SnapshotsRoute) {
                                backStack.add(SnapshotsRoute)
                            }
                        },
                        onOpenChangelog = {
                            if (backStack.lastOrNull() != ChangelogRoute) {
                                backStack.add(ChangelogRoute)
                            }
                        },
                        onSetThemeMode = settingsViewModel::onSetThemeMode,
                        onSetDynamicColorEnabled = settingsViewModel::onSetDynamicColorEnabled,
                        onSetFontPreset = settingsViewModel::onSetFontPreset,
                        onRequestShizukuPermission = settingsViewModel::onRequestShizukuPermission,
                        onRefreshPrivilegeStatus = settingsViewModel::onRefreshPrivilegeStatus,
                        onToggleRootFallback = settingsViewModel::onToggleRootFallback,
                    )
                }

                entry<DefinitionListsRoute> {
                    val state by settingsViewModel.uiState.collectAsStateWithLifecycle()
                    DefinitionListsScreen(
                        state = state,
                        onNavigateBack = { backStack.removeLastOrNull() },
                        onSyncAllSources = settingsViewModel::onSyncAllSources,
                        onSyncSource = settingsViewModel::onSyncSource,
                        onToggleSourceEnabled = settingsViewModel::onToggleSourceEnabled,
                        onSetConflictPolicy = settingsViewModel::onSetConflictPolicy,
                        onAddRemoteUrlSource = settingsViewModel::onAddCustomRemoteSource,
                        onRequestImportLocalJson = {
                            safOpenDefinitionListLauncher.launch(arrayOf("application/json", "text/plain"))
                        },
                        onDeleteCustomSource = settingsViewModel::onDeleteCustomSource,
                    )
                }

                entry<ChangelogRoute> {
                    ChangelogScreen(
                        onNavigateBack = { backStack.removeLastOrNull() },
                    )
                }
            },
        )

        // Keep the notification overlay clear of bottom toolbars.
        TacetNotificationHost(
            state = notificationState,
            modifier = Modifier.align(Alignment.TopCenter),
        )
    }

    pendingImportedListJson?.let { (suggestedName, rawJson) ->
        NameImportedListDialog(
            initialName = suggestedName,
            onDismiss = { pendingImportedListJson = null },
            onConfirm = { finalName ->
                pendingImportedListJson = null
                settingsViewModel.onImportCustomJsonSource(finalName, rawJson)
            },
        )
    }
}

@Composable
private fun NameImportedListDialog(
    initialName: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var listName by remember(initialName) { mutableStateOf(initialName) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Name Imported Definition List") },
        text = {
            OutlinedTextField(
                value = listName,
                onValueChange = { listName = it },
                label = { Text("Source Display Name") },
                singleLine = true,
            )
        },
        confirmButton = {
            @OptIn(ExperimentalMaterial3ExpressiveApi::class)
            Button(
                onClick = { onConfirm(listName) },
                enabled = listName.isNotBlank(),
                shapes = ButtonDefaults.shapes(),
            ) {
                Text("Import List")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}

private fun resolveDisplayName(
    contentResolver: android.content.ContentResolver,
    uri: Uri,
): String? {
    return runCatching {
        contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) cursor.getString(idx) else null
                } else {
                    null
                }
            }
    }.getOrNull()
}
