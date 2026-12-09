package dev.tacet.debloater.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.tacet.debloater.core.shizuku.ShizukuManager
import dev.tacet.debloater.core.shizuku.model.DependencyGuardrailReport
import dev.tacet.debloater.core.shizuku.model.PackageActionType
import dev.tacet.debloater.core.shizuku.model.PackageOperationResult
import dev.tacet.debloater.core.shizuku.model.PrivilegeStatus
import dev.tacet.debloater.core.uad.PackageRepository
import dev.tacet.debloater.core.uad.UserPreferencesRepository
import dev.tacet.debloater.core.uad.model.DebloatPackageItem
import dev.tacet.debloater.core.uad.model.DebloatPresetProfile
import dev.tacet.debloater.core.uad.model.FilterState
import dev.tacet.debloater.core.uad.model.PackageFilterTab
import dev.tacet.debloater.core.uad.model.RemovalTier
import dev.tacet.debloater.core.uad.model.UadSyncState
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class PendingDestructiveConfirmation(
    val packages: List<DebloatPackageItem>,
    val action: PackageActionType,
    val guardrailReport: DependencyGuardrailReport?,
)

data class DebloaterUiState(
    val isLoading: Boolean = true,
    val isBusyAction: Boolean = false,
    val privilegeStatus: PrivilegeStatus = PrivilegeStatus.Checking,
    val rootFallbackEnabled: Boolean = false,
    val syncState: UadSyncState = UadSyncState.IDLE,
    val lastSyncEpochMs: Long = 0L,
    val filterState: FilterState = FilterState(),
    val packages: List<DebloatPackageItem> = emptyList(),
    val tabCounts: Map<PackageFilterTab, Int> = emptyMap(),
    val unclassifiedCount: Int = 0,
    val selectedPackages: Set<String> = emptySet(),
    val inspectedPackage: DebloatPackageItem? = null,
    val inspectedGuardrail: DependencyGuardrailReport? = null,
    val isInspectingDependencies: Boolean = false,
    val pendingConfirmation: PendingDestructiveConfirmation? = null,
) {
    val searchQuery: String get() = filterState.searchQuery
    val selectedTab: PackageFilterTab get() = filterState.selectedTab
    val selectedRiskFilter: RemovalTier? get() = filterState.selectedRiskFilter
    val showSystemOnly: Boolean get() = filterState.showSystemOnly
    val showUninstalledOrDisabled: Boolean get() = filterState.showUninstalledOrDisabled
    val showUncategorized: Boolean get() = filterState.showUncategorized
}

sealed interface DebloaterEvent {
    data class ShowMessage(
        val title: String,
        val message: String,
        val isError: Boolean = false,
        val actionType: PackageActionType? = null,
        val undoTarget: DebloatPackageItem? = null,
        val undoAction: PackageActionType? = null,
    ) : DebloaterEvent

    data class RequestSafPresetExport(val suggestedFileName: String, val jsonContent: String) : DebloaterEvent
}

private data class SheetAndSelectionInputs(
    val isLoading: Boolean,
    val isBusyAction: Boolean,
    val syncState: UadSyncState,
    val inspectedPackageName: String?,
    val inspectedGuardrail: DependencyGuardrailReport?,
    val isInspectingDependencies: Boolean,
    val pendingConfirmation: PendingDestructiveConfirmation?,
    val selectedPackages: Set<String>,
)

@HiltViewModel
class MainViewModel @Inject constructor(
    private val shizukuManager: ShizukuManager,
    private val packageRepository: PackageRepository,
    private val preferencesRepository: UserPreferencesRepository,
) : ViewModel() {

    private val searchQuery = MutableStateFlow("")
    private val selectedTab = MutableStateFlow(PackageFilterTab.ALL)
    private val selectedRiskFilter = MutableStateFlow<RemovalTier?>(null)
    private val selectedPackages = MutableStateFlow<Set<String>>(emptySet())

    private val isLoading = MutableStateFlow(true)
    private val isBusyAction = MutableStateFlow(false)
    private val syncState = MutableStateFlow(UadSyncState.IDLE)
    private val inspectedPackageName = MutableStateFlow<String?>(null)
    private val inspectedGuardrail = MutableStateFlow<DependencyGuardrailReport?>(null)
    private val isInspectingDependencies = MutableStateFlow(false)
    private val pendingConfirmation = MutableStateFlow<PendingDestructiveConfirmation?>(null)

    private val _events = Channel<DebloaterEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    private val filterStateFlow = combine(
        searchQuery,
        selectedTab,
        selectedRiskFilter,
        preferencesRepository.showSystemOnly,
        combine(
            preferencesRepository.showUninstalledOrDisabled,
            preferencesRepository.showUncategorized,
        ) { showUninstalled, showUncategorized -> showUninstalled to showUncategorized },
    ) { query, tab, risk, systemOnly, toggles ->
        FilterState(
            searchQuery = query,
            selectedTab = tab,
            selectedRiskFilter = risk,
            showSystemOnly = systemOnly,
            showUninstalledOrDisabled = toggles.first,
            showUncategorized = toggles.second,
        )
    }

    private val sheetInputs = combine(
        isLoading,
        isBusyAction,
        syncState,
        inspectedPackageName,
        inspectedGuardrail,
    ) { loading, busy, sync, pkgName, guardrail ->
        Triple(Triple(loading, busy, sync), pkgName, guardrail)
    }.combine(
        combine(
            isInspectingDependencies,
            pendingConfirmation,
            selectedPackages,
        ) { inspecting, pending, selected -> Triple(inspecting, pending, selected) },
    ) { left, right ->
        SheetAndSelectionInputs(
            isLoading = left.first.first,
            isBusyAction = left.first.second,
            syncState = left.first.third,
            inspectedPackageName = left.second,
            inspectedGuardrail = left.third,
            isInspectingDependencies = right.first,
            pendingConfirmation = right.second,
            selectedPackages = right.third,
        )
    }

    val uiState: StateFlow<DebloaterUiState> = combine(
        packageRepository.packagesFlow,
        shizukuManager.privilegeStatus,
        preferencesRepository.rootFallbackEnabled,
        preferencesRepository.lastUadSyncEpochMs,
        filterStateFlow,
    ) { allPackages, privilege, rootEnabled, lastSync, filters ->
        Triple(allPackages, Triple(privilege, rootEnabled, lastSync), filters)
    }.combine(sheetInputs) { base, sheet ->
        val (allPackages, privBundle, filters) = base
        val (privilege, rootEnabled, lastSync) = privBundle

        val scopePackages = if (filters.showSystemOnly) {
            allPackages.filter { it.isSystemApp }
        } else {
            allPackages
        }

        val unclassifiedCount = scopePackages.count { it.removalTier == RemovalTier.UNKNOWN }

        val allTabBase = scopePackages.filter { item ->
            val passesInstallState = filters.showUninstalledOrDisabled ||
                (item.isInstalledForUser0 && item.isEnabled)
            val passesClassification = filters.showUncategorized ||
                filters.selectedRiskFilter == RemovalTier.UNKNOWN ||
                item.removalTier != RemovalTier.UNKNOWN
            passesInstallState && passesClassification
        }

        val counts = mapOf(
            PackageFilterTab.ALL to allTabBase.size,
            PackageFilterTab.RECOMMENDED to scopePackages.count {
                it.removalTier == RemovalTier.RECOMMENDED && it.isInstalledForUser0 && it.isEnabled
            },
            PackageFilterTab.DISABLED to scopePackages.count {
                it.isInstalledForUser0 && !it.isEnabled
            },
            PackageFilterTab.UNINSTALLED to scopePackages.count {
                !it.isInstalledForUser0
            },
        )

        val q = filters.searchQuery.trim().lowercase()
        val filtered = scopePackages.filter { item ->
            val matchesTab = when (filters.selectedTab) {
                PackageFilterTab.ALL -> {
                    val passesInstallState = filters.showUninstalledOrDisabled ||
                        (item.isInstalledForUser0 && item.isEnabled)
                    val passesClassification = filters.showUncategorized ||
                        filters.selectedRiskFilter == RemovalTier.UNKNOWN ||
                        item.removalTier != RemovalTier.UNKNOWN
                    passesInstallState && passesClassification
                }

                PackageFilterTab.RECOMMENDED ->
                    item.removalTier == RemovalTier.RECOMMENDED && item.isInstalledForUser0 && item.isEnabled

                PackageFilterTab.DISABLED -> item.isInstalledForUser0 && !item.isEnabled

                PackageFilterTab.UNINSTALLED -> !item.isInstalledForUser0
            }
            val matchesTier = filters.selectedRiskFilter == null || item.removalTier == filters.selectedRiskFilter
            val matchesQuery = q.isEmpty() ||
                item.appLabel.lowercase().contains(q) ||
                item.packageName.lowercase().contains(q) ||
                item.listCategory.lowercase().contains(q) ||
                item.classifiedBySourceName.lowercase().contains(q)
            matchesTab && matchesTier && matchesQuery
        }.sortedWith(
            compareBy<DebloatPackageItem> { it.removalTier.sortPriority }
                .thenBy { it.appLabel.lowercase() },
        )

        val resolvedInspected = sheet.inspectedPackageName?.let { name ->
            allPackages.firstOrNull { it.packageName == name }
        }

        DebloaterUiState(
            isLoading = sheet.isLoading,
            isBusyAction = sheet.isBusyAction,
            privilegeStatus = privilege,
            rootFallbackEnabled = rootEnabled,
            syncState = sheet.syncState,
            lastSyncEpochMs = lastSync,
            filterState = filters,
            packages = filtered,
            tabCounts = counts,
            unclassifiedCount = unclassifiedCount,
            selectedPackages = sheet.selectedPackages,
            inspectedPackage = resolvedInspected,
            inspectedGuardrail = sheet.inspectedGuardrail,
            isInspectingDependencies = sheet.isInspectingDependencies,
            pendingConfirmation = sheet.pendingConfirmation,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = DebloaterUiState(),
    )

    init {
        viewModelScope.launch {
            preferencesRepository.rootFallbackEnabled.collect { enabled ->
                shizukuManager.setRootFallbackEnabled(enabled)
            }
        }
        viewModelScope.launch {
            isLoading.value = true
            packageRepository.initializeOfflineRulesAndPackages()
            isLoading.value = false

            // Auto-sync full remote UAD-ng rules & stale sources in background without blocking UI
            syncState.value = UadSyncState.SYNCING
            packageRepository.syncStaleRemoteSources()
                .onSuccess { syncedCount ->
                    syncState.value = if (syncedCount > 0) UadSyncState.SUCCESS else UadSyncState.IDLE
                    if (syncedCount > 0) {
                        _events.send(
                            DebloaterEvent.ShowMessage(
                                title = "Debloat Lists Synced",
                                message = "Loaded $syncedCount rules from active remote sources.",
                            ),
                        )
                    }
                }
                .onFailure {
                    // Stay silently on offline cache when offline
                    syncState.value = UadSyncState.IDLE
                }
        }
    }

    fun onSearchQueryChanged(query: String) {
        searchQuery.value = query
    }

    fun onFilterTabSelected(tab: PackageFilterTab) {
        selectedTab.value = tab
    }

    fun onRiskFilterSelected(tier: RemovalTier?) {
        selectedRiskFilter.value = if (selectedRiskFilter.value == tier) null else tier
    }

    fun onToggleShowSystemOnly() {
        val next = !uiState.value.showSystemOnly
        viewModelScope.launch { preferencesRepository.setShowSystemOnly(next) }
    }

    fun onToggleShowUninstalledOrDisabled() {
        val next = !uiState.value.showUninstalledOrDisabled
        viewModelScope.launch { preferencesRepository.setShowUninstalledOrDisabled(next) }
    }

    fun onToggleShowUncategorized() {
        val next = !uiState.value.showUncategorized
        viewModelScope.launch { preferencesRepository.setShowUncategorized(next) }
    }

    fun onTogglePackageSelection(packageName: String) {
        val current = selectedPackages.value
        selectedPackages.value = if (packageName in current) {
            current - packageName
        } else {
            current + packageName
        }
    }

    fun onClearSelection() {
        selectedPackages.value = emptySet()
    }

    fun onRefresh() {
        viewModelScope.launch {
            isLoading.value = true
            shizukuManager.refreshStatus()
            packageRepository.refreshInstalledPackages()
            isLoading.value = false
        }
    }

    fun onRefreshPrivilegeStatus() {
        viewModelScope.launch {
            shizukuManager.refreshStatus()
        }
    }

    fun onRequestShizukuPermission() {
        shizukuManager.requestShizukuPermission()
    }

    fun onToggleRootFallback(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setRootFallbackEnabled(enabled)
        }
    }

    fun onSyncUadRules() {
        if (syncState.value == UadSyncState.SYNCING) return
        viewModelScope.launch {
            syncState.value = UadSyncState.SYNCING
            val result = packageRepository.syncAllEnabledSources()
            result.onSuccess { count ->
                syncState.value = UadSyncState.SUCCESS
                _events.send(
                    DebloaterEvent.ShowMessage(
                        title = "Definitions Synced",
                        message = "Updated $count rules across active definition lists.",
                    ),
                )
            }.onFailure { err ->
                syncState.value = UadSyncState.ERROR
                _events.send(
                    DebloaterEvent.ShowMessage(
                        title = "Sync Failed",
                        message = err.message ?: "Offline cache preserved",
                        isError = true,
                    ),
                )
            }
        }
    }

    fun onInspectPackage(item: DebloatPackageItem) {
        inspectedPackageName.value = item.packageName
        inspectedGuardrail.value = null
        viewModelScope.launch {
            isInspectingDependencies.value = true
            val report = packageRepository.inspectDependencies(item)
            if (inspectedPackageName.value == item.packageName) {
                inspectedGuardrail.value = report
            }
            isInspectingDependencies.value = false
        }
    }

    fun onDismissInspectPackage() {
        inspectedPackageName.value = null
        inspectedGuardrail.value = null
        isInspectingDependencies.value = false
    }

    fun onRequestPackageAction(item: DebloatPackageItem, action: PackageActionType) {
        if (!uiState.value.privilegeStatus.isOperational) {
            viewModelScope.launch {
                _events.send(
                    DebloaterEvent.ShowMessage(
                        title = "Privilege Bridge Required",
                        message = "Connect Shizuku or enable Root fallback first.",
                        isError = true,
                    ),
                )
            }
            return
        }

        val isDestructive = action == PackageActionType.UNINSTALL_USER_0 ||
            action == PackageActionType.DISABLE_FREEZE

        if (!isDestructive) {
            executeSingleAction(item, action)
            return
        }

        viewModelScope.launch {
            isInspectingDependencies.value = true
            val report = packageRepository.inspectDependencies(item)
            isInspectingDependencies.value = false

            val requiresSlideConfirm = item.removalTier == RemovalTier.UNSAFE ||
                item.removalTier == RemovalTier.EXPERT ||
                report.requiresElevatedConfirmation

            if (requiresSlideConfirm) {
                pendingConfirmation.value = PendingDestructiveConfirmation(
                    packages = listOf(item),
                    action = action,
                    guardrailReport = report,
                )
            } else {
                executeSingleAction(item, action)
            }
        }
    }

    fun onRequestBatchAction(action: PackageActionType) {
        if (!uiState.value.privilegeStatus.isOperational) {
            viewModelScope.launch {
                _events.send(
                    DebloaterEvent.ShowMessage(
                        title = "Privilege Bridge Required",
                        message = "Connect Shizuku or enable Root fallback first.",
                        isError = true,
                    ),
                )
            }
            return
        }
        val selectedNames = selectedPackages.value
        val targets = uiState.value.packages.filter { it.packageName in selectedNames }
        if (targets.isEmpty()) return

        val hasHighRisk = targets.any {
            it.removalTier == RemovalTier.UNSAFE ||
                it.removalTier == RemovalTier.EXPERT ||
                it.removalTier == RemovalTier.UNKNOWN
        }

        if (hasHighRisk) {
            viewModelScope.launch {
                val primaryHighRisk = targets.firstOrNull { it.removalTier == RemovalTier.UNSAFE }
                    ?: targets.first()
                val report = packageRepository.inspectDependencies(primaryHighRisk)
                pendingConfirmation.value = PendingDestructiveConfirmation(
                    packages = targets,
                    action = action,
                    guardrailReport = report,
                )
            }
        } else {
            executeBatch(targets, action)
        }
    }

    fun onConfirmPendingDestructive() {
        val pending = pendingConfirmation.value ?: return
        pendingConfirmation.value = null
        if (pending.packages.size == 1) {
            executeSingleAction(pending.packages.first(), pending.action)
        } else {
            executeBatch(pending.packages, pending.action)
        }
    }

    fun onDismissPendingDestructive() {
        pendingConfirmation.value = null
    }

    fun onExportSelectedAsPreset() {
        val selectedNames = selectedPackages.value
        val targets = uiState.value.packages.filter { it.packageName in selectedNames }
        if (targets.isEmpty()) return
        viewModelScope.launch {
            val profile: DebloatPresetProfile = packageRepository.savePresetFromSelection(
                name = "Tacet Selection (${targets.size} apps)",
                oemTag = android.os.Build.MANUFACTURER.replaceFirstChar { it.uppercase() },
                description = "Exported from Tacet selection",
                selectedItems = targets,
            )
            val json = packageRepository.exportPresetJson(profile)
            selectedPackages.value = emptySet()
            _events.send(
                DebloaterEvent.RequestSafPresetExport(
                    suggestedFileName = "tacet_preset_${System.currentTimeMillis()}.json",
                    jsonContent = json,
                ),
            )
        }
    }

    fun onUndoQuickAction(item: DebloatPackageItem, inverseAction: PackageActionType) {
        executeSingleAction(item, inverseAction, allowUndo = false)
    }

    private fun executeSingleAction(
        item: DebloatPackageItem,
        action: PackageActionType,
        allowUndo: Boolean = true,
    ) {
        viewModelScope.launch {
            isBusyAction.value = true
            when (val res = packageRepository.executePackageAction(item, action)) {
                is PackageOperationResult.Success -> {
                    selectedPackages.value = selectedPackages.value - item.packageName
                    val title = when (action) {
                        PackageActionType.UNINSTALL_USER_0 -> "App Silenced"
                        PackageActionType.DISABLE_FREEZE -> "App Frozen"
                        PackageActionType.REINSTALL_USER_0 -> "App Restored"
                        PackageActionType.ENABLE_UNFREEZE -> "App Unfrozen"
                    }
                    val inverse = when (action) {
                        PackageActionType.UNINSTALL_USER_0 -> PackageActionType.REINSTALL_USER_0
                        PackageActionType.DISABLE_FREEZE -> PackageActionType.ENABLE_UNFREEZE
                        PackageActionType.REINSTALL_USER_0 -> PackageActionType.UNINSTALL_USER_0
                        PackageActionType.ENABLE_UNFREEZE -> PackageActionType.DISABLE_FREEZE
                    }
                    _events.send(
                        DebloaterEvent.ShowMessage(
                            title = title,
                            message = "${item.appLabel} • ${res.message}",
                            actionType = action,
                            undoTarget = if (allowUndo) item else null,
                            undoAction = if (allowUndo) inverse else null,
                        ),
                    )
                }

                is PackageOperationResult.Failure -> {
                    _events.send(
                        DebloaterEvent.ShowMessage(
                            title = "Action Failed",
                            message = "${item.appLabel}: ${res.reason}",
                            isError = true,
                            actionType = action,
                        ),
                    )
                }
            }
            isBusyAction.value = false
        }
    }

    private fun executeBatch(targets: List<DebloatPackageItem>, action: PackageActionType) {
        viewModelScope.launch {
            isBusyAction.value = true
            val results = packageRepository.executeBatchAction(targets, action)
            val ok = results.count { it is PackageOperationResult.Success }
            val fail = results.size - ok
            selectedPackages.value = emptySet()
            val title = when {
                fail > 0 && ok == 0 -> "Batch Action Failed"
                action == PackageActionType.DISABLE_FREEZE -> "Batch Freeze Complete"
                else -> "Batch Silence Complete"
            }
            val summary = if (fail == 0) {
                "Applied to $ok package(s)."
            } else {
                "$ok succeeded, $fail failed."
            }
            _events.send(
                DebloaterEvent.ShowMessage(
                    title = title,
                    message = summary,
                    isError = fail > 0 && ok == 0,
                    actionType = action,
                ),
            )
            isBusyAction.value = false
        }
    }
}
