package com.rootlocalghost.tacet.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import com.rootlocalghost.tacet.core.shizuku.ShizukuManager
import com.rootlocalghost.tacet.core.shizuku.model.DependencyGuardrailReport
import com.rootlocalghost.tacet.core.shizuku.model.PackageActionType
import com.rootlocalghost.tacet.core.shizuku.model.PackageOperationResult
import com.rootlocalghost.tacet.core.shizuku.model.PrivilegeStatus
import com.rootlocalghost.tacet.core.uad.PackageRepository
import com.rootlocalghost.tacet.core.uad.UserPreferencesRepository
import com.rootlocalghost.tacet.core.uad.model.DebloatPackageItem
import com.rootlocalghost.tacet.core.uad.model.DebloatPresetProfile
import com.rootlocalghost.tacet.core.uad.model.FilterState
import com.rootlocalghost.tacet.core.uad.model.PackageFilterTab
import com.rootlocalghost.tacet.core.uad.model.PackageSortOrder
import com.rootlocalghost.tacet.core.uad.model.RemovalTier
import com.rootlocalghost.tacet.core.uad.model.UadSyncState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flowOn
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
    val inspectedPermissionCount: Int? = null,
    val isInspectingDependencies: Boolean = false,
    val pendingConfirmation: PendingDestructiveConfirmation? = null,
    val hasSelectedActive: Boolean = false,
    val hasSelectedFrozen: Boolean = false,
    val hasSelectedUninstalled: Boolean = false,
) {
    val searchQuery: String get() = filterState.searchQuery
    val selectedTab: PackageFilterTab get() = filterState.selectedTab
    val selectedRiskFilter: RemovalTier? get() = filterState.selectedRiskFilter
    val sortOrder: PackageSortOrder get() = filterState.sortOrder
    val showSystemOnly: Boolean get() = filterState.showSystemOnly
    val showUninstalledOrDisabled: Boolean get() = filterState.showUninstalledOrDisabled
    val showUncategorized: Boolean get() = filterState.showUncategorized

    val activeFilterCount: Int
        get() = listOf(
            selectedRiskFilter != null,
            showSystemOnly,
            !showUninstalledOrDisabled,
            !showUncategorized,
            sortOrder != PackageSortOrder.RISK_TIER,
        ).count { it }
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
    val inspectedPermissionCount: Int?,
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

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery
    private val selectedTab = MutableStateFlow(PackageFilterTab.ALL)
    private val selectedRiskFilter = MutableStateFlow<RemovalTier?>(null)
    private val sortOrder = MutableStateFlow(PackageSortOrder.RISK_TIER)
    private val selectedPackages = MutableStateFlow<Set<String>>(emptySet())

    @Volatile
    private var allPackagesCache: List<DebloatPackageItem> = emptyList()

    private val isLoading = MutableStateFlow(true)
    private val isBusyAction = MutableStateFlow(false)
    private val syncState = MutableStateFlow(UadSyncState.IDLE)
    private val inspectedPackageName = MutableStateFlow<String?>(null)
    private val inspectedGuardrail = MutableStateFlow<DependencyGuardrailReport?>(null)
    private val inspectedPermissionCount = MutableStateFlow<Int?>(null)
    private val isInspectingDependencies = MutableStateFlow(false)
    private val pendingConfirmation = MutableStateFlow<PendingDestructiveConfirmation?>(null)

    private var inspectJob: Job? = null

    private val _events = Channel<DebloaterEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    @OptIn(FlowPreview::class)
    private val filterStateFlow = combine(
        _searchQuery.debounce(150),
        selectedTab,
        selectedRiskFilter,
        sortOrder,
        combine(
            preferencesRepository.showSystemOnly,
            preferencesRepository.showUninstalledOrDisabled,
            preferencesRepository.showUncategorized,
        ) { systemOnly, showUninstalled, showUncategorized ->
            Triple(systemOnly, showUninstalled, showUncategorized)
        },
    ) { query, tab, risk, sort, toggles ->
        FilterState(
            searchQuery = query,
            selectedTab = tab,
            selectedRiskFilter = risk,
            sortOrder = sort,
            showSystemOnly = toggles.first,
            showUninstalledOrDisabled = toggles.second,
            showUncategorized = toggles.third,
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
            inspectedPermissionCount,
            isInspectingDependencies,
            pendingConfirmation,
            selectedPackages,
        ) { permCount, inspecting, pending, selected ->
            Pair(permCount to inspecting, pending to selected)
        },
    ) { left, right ->
        SheetAndSelectionInputs(
            isLoading = left.first.first,
            isBusyAction = left.first.second,
            syncState = left.first.third,
            inspectedPackageName = left.second,
            inspectedGuardrail = left.third,
            inspectedPermissionCount = right.first.first,
            isInspectingDependencies = right.first.second,
            pendingConfirmation = right.second.first,
            selectedPackages = right.second.second,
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
        allPackagesCache = allPackages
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
            when (filters.sortOrder) {
                PackageSortOrder.RISK_TIER ->
                    compareBy<DebloatPackageItem> { it.removalTier.sortPriority }
                        .thenBy { it.appLabel.lowercase() }

                PackageSortOrder.APP_NAME ->
                    compareBy<DebloatPackageItem> { it.appLabel.lowercase() }
                        .thenBy { it.packageName }

                PackageSortOrder.PACKAGE_NAME ->
                    compareBy { it.packageName }
            },
        )

        val resolvedInspected = sheet.inspectedPackageName?.let { name ->
            allPackages.firstOrNull { it.packageName == name }?.let { pkg ->
                val perms = sheet.inspectedPermissionCount
                if (perms != null) pkg.copy(requestedPermissionsCount = perms) else pkg
            }
        }

        val selectedItems = if (sheet.selectedPackages.isEmpty()) {
            emptyList()
        } else {
            allPackages.filter { it.packageName in sheet.selectedPackages }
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
            inspectedPermissionCount = sheet.inspectedPermissionCount,
            isInspectingDependencies = sheet.isInspectingDependencies,
            pendingConfirmation = sheet.pendingConfirmation,
            hasSelectedActive = selectedItems.any { it.isInstalledForUser0 && it.isEnabled },
            hasSelectedFrozen = selectedItems.any { it.isInstalledForUser0 && !it.isEnabled },
            hasSelectedUninstalled = selectedItems.any { !it.isInstalledForUser0 },
        )
    }.flowOn(Dispatchers.Default).stateIn(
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
        }
    }

    fun onSearchQueryChanged(query: String) {
        _searchQuery.value = query
    }

    fun onClearSearchAndFilters() {
        _searchQuery.value = ""
        selectedRiskFilter.value = null
        sortOrder.value = PackageSortOrder.RISK_TIER
        selectedTab.value = PackageFilterTab.ALL
        viewModelScope.launch {
            preferencesRepository.setShowSystemOnly(false)
            preferencesRepository.setShowUninstalledOrDisabled(true)
            preferencesRepository.setShowUncategorized(true)
        }
    }

    fun onFilterTabSelected(tab: PackageFilterTab) {
        selectedTab.value = tab
    }

    fun onRiskFilterSelected(tier: RemovalTier?) {
        selectedRiskFilter.value = if (selectedRiskFilter.value == tier) null else tier
    }

    fun onSortOrderSelected(order: PackageSortOrder) {
        sortOrder.value = order
    }

    fun onSelectAllFiltered() {
        val visibleNames = uiState.value.packages.map { it.packageName }.toSet()
        if (visibleNames.isEmpty()) return
        val current = selectedPackages.value
        selectedPackages.value = if (visibleNames.all { it in current }) {
            current - visibleNames
        } else {
            current + visibleNames
        }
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
        inspectJob?.cancel()
        inspectedPackageName.value = item.packageName
        inspectedGuardrail.value = null
        inspectedPermissionCount.value = null
        inspectJob = viewModelScope.launch {
            isInspectingDependencies.value = true
            val permCount = packageRepository.getRequestedPermissionsCount(item.packageName)
            if (inspectedPackageName.value == item.packageName) {
                inspectedPermissionCount.value = permCount
            }
            val report = packageRepository.inspectDependencies(item)
            if (inspectedPackageName.value == item.packageName) {
                inspectedGuardrail.value = report
            }
            isInspectingDependencies.value = false
        }
    }

    fun onDismissInspectPackage() {
        inspectJob?.cancel()
        inspectJob = null
        inspectedPackageName.value = null
        inspectedGuardrail.value = null
        inspectedPermissionCount.value = null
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
        val sourcePackages = allPackagesCache.ifEmpty { uiState.value.packages }
        val targets = sourcePackages.filter { it.packageName in selectedNames }
        if (targets.isEmpty()) return

        val isDestructive = action == PackageActionType.UNINSTALL_USER_0 ||
            action == PackageActionType.DISABLE_FREEZE

        if (!isDestructive) {
            executeBatch(targets, action)
            return
        }

        viewModelScope.launch {
            isBusyAction.value = true
            var elevatedReport: DependencyGuardrailReport? = null
            for (target in targets) {
                val report = packageRepository.inspectDependencies(target)
                if (report.requiresElevatedConfirmation) {
                    elevatedReport = report
                    break
                }
            }
            isBusyAction.value = false

            val hasHighRisk = targets.any {
                it.removalTier == RemovalTier.UNSAFE ||
                    it.removalTier == RemovalTier.EXPERT ||
                    it.removalTier == RemovalTier.UNKNOWN
            }

            if (hasHighRisk || elevatedReport != null) {
                val fallbackTarget = targets.firstOrNull { it.removalTier == RemovalTier.UNSAFE }
                    ?: targets.first()
                val finalReport = elevatedReport ?: packageRepository.inspectDependencies(fallbackTarget)
                pendingConfirmation.value = PendingDestructiveConfirmation(
                    packages = targets,
                    action = action,
                    guardrailReport = finalReport,
                )
            } else {
                executeBatch(targets, action)
            }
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
        val sourcePackages = allPackagesCache.ifEmpty { uiState.value.packages }
        val targets = sourcePackages.filter { it.packageName in selectedNames }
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
                action == PackageActionType.ENABLE_UNFREEZE -> "Batch Unfreeze Complete"
                action == PackageActionType.REINSTALL_USER_0 -> "Batch Restore Complete"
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
