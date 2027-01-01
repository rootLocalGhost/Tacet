package com.rootlocalghost.tacet.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import com.rootlocalghost.tacet.core.shizuku.ShizukuManager
import com.rootlocalghost.tacet.core.shizuku.model.PackageActionType
import com.rootlocalghost.tacet.core.shizuku.model.PackageOperationResult
import com.rootlocalghost.tacet.core.shizuku.model.PrivilegeStatus
import com.rootlocalghost.tacet.core.uad.PackageRepository
import com.rootlocalghost.tacet.core.uad.UserPreferencesRepository
import com.rootlocalghost.tacet.core.uad.model.DebloatPresetProfile
import com.rootlocalghost.tacet.core.uad.model.RemovalTier
import com.rootlocalghost.tacet.core.uad.model.RollbackSnapshotItem
import com.rootlocalghost.tacet.core.uad.model.UadSyncState
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SnapshotsUiState(
    val snapshots: List<RollbackSnapshotItem> = emptyList(),
    val presets: List<DebloatPresetProfile> = emptyList(),
    val privilegeStatus: PrivilegeStatus = PrivilegeStatus.Checking,
    val syncState: UadSyncState = UadSyncState.IDLE,
    val lastSyncEpochMs: Long = 0L,
    val isBusy: Boolean = false,
)

sealed interface SnapshotsEvent {
    data class ShowMessage(
        val title: String,
        val message: String,
        val isError: Boolean = false,
    ) : SnapshotsEvent

    data class RequestSafWriteJson(val suggestedFileName: String, val jsonContent: String) : SnapshotsEvent
}

@HiltViewModel
class SnapshotsViewModel @Inject constructor(
    private val packageRepository: PackageRepository,
    private val shizukuManager: ShizukuManager,
    private val preferencesRepository: UserPreferencesRepository,
) : ViewModel() {

    private val syncState = MutableStateFlow(UadSyncState.IDLE)
    private val isBusy = MutableStateFlow(false)

    private val _events = Channel<SnapshotsEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    val uiState: StateFlow<SnapshotsUiState> = combine(
        packageRepository.snapshotsFlow,
        packageRepository.presetsFlow,
        shizukuManager.privilegeStatus,
        preferencesRepository.lastUadSyncEpochMs,
        combine(syncState, isBusy) { s, b -> s to b },
    ) { snapshots, presets, priv, lastSync, syncBusy ->
        SnapshotsUiState(
            snapshots = snapshots,
            presets = presets,
            privilegeStatus = priv,
            syncState = syncBusy.first,
            lastSyncEpochMs = lastSync,
            isBusy = syncBusy.second,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SnapshotsUiState(),
    )

    fun onRollbackSnapshot(snapshot: RollbackSnapshotItem) {
        if (!uiState.value.privilegeStatus.isOperational) {
            viewModelScope.launch {
                _events.send(
                    SnapshotsEvent.ShowMessage(
                        title = "Privilege Bridge Required",
                        message = "Connect Shizuku or enable Root fallback first.",
                        isError = true,
                    ),
                )
            }
            return
        }
        viewModelScope.launch {
            isBusy.value = true
            when (val res = packageRepository.rollbackSnapshot(snapshot)) {
                is PackageOperationResult.Success -> {
                    _events.send(
                        SnapshotsEvent.ShowMessage(
                            title = "Snapshot Restored",
                            message = "${snapshot.appLabel} • ${res.message}",
                        ),
                    )
                }

                is PackageOperationResult.Failure -> {
                    _events.send(
                        SnapshotsEvent.ShowMessage(
                            title = "Rollback Failed",
                            message = res.reason,
                            isError = true,
                        ),
                    )
                }
            }
            isBusy.value = false
        }
    }

    fun onExportSnapshotsJson() {
        viewModelScope.launch {
            val json = packageRepository.exportSnapshotsJson()
            _events.send(
                SnapshotsEvent.RequestSafWriteJson(
                    suggestedFileName = "tacet_snapshot_${System.currentTimeMillis()}.json",
                    jsonContent = json,
                ),
            )
        }
    }

    fun onExportPresetJson(preset: DebloatPresetProfile) {
        viewModelScope.launch {
            val json = packageRepository.exportPresetJson(preset)
            val safeName = preset.name.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_')
            _events.send(
                SnapshotsEvent.RequestSafWriteJson(
                    suggestedFileName = "tacet_preset_${safeName.ifBlank { "profile" }}.json",
                    jsonContent = json,
                ),
            )
        }
    }

    fun onImportPresetJson(rawJson: String) {
        viewModelScope.launch {
            packageRepository.importPresetJson(rawJson)
                .onSuccess { imported ->
                    _events.send(
                        SnapshotsEvent.ShowMessage(
                            title = "Preset Imported",
                            message = "\"${imported.name}\" (${imported.packages.size} apps)",
                        ),
                    )
                }
                .onFailure { err ->
                    _events.send(
                        SnapshotsEvent.ShowMessage(
                            title = "Invalid Preset JSON",
                            message = err.message ?: "Could not parse preset",
                            isError = true,
                        ),
                    )
                }
        }
    }

    fun onApplyPreset(preset: DebloatPresetProfile) {
        if (!uiState.value.privilegeStatus.isOperational) {
            viewModelScope.launch {
                _events.send(
                    SnapshotsEvent.ShowMessage(
                        title = "Privilege Bridge Required",
                        message = "Connect Shizuku or enable Root fallback first.",
                        isError = true,
                    ),
                )
            }
            return
        }
        viewModelScope.launch {
            isBusy.value = true
            val installedMap = packageRepository.packagesFlow.first().associateBy { it.packageName }
            var applied = 0
            var skipped = 0
            for (entry in preset.packages) {
                val pkg = installedMap[entry.packageName]
                if (pkg == null || pkg.removalTier == RemovalTier.UNSAFE || pkg.removalTier == RemovalTier.DEVELOPER) {
                    skipped++
                    continue
                }
                val action = runCatching { PackageActionType.valueOf(entry.action) }
                    .getOrDefault(PackageActionType.UNINSTALL_USER_0)
                val res = packageRepository.executePackageAction(
                    item = pkg,
                    action = action,
                    note = "Preset: ${preset.name}",
                )
                if (res is PackageOperationResult.Success) applied++ else skipped++
            }
            _events.send(
                SnapshotsEvent.ShowMessage(
                    title = "Preset Applied",
                    message = "\"${preset.name}\": $applied silenced, $skipped skipped (unsafe/missing)",
                ),
            )
            isBusy.value = false
        }
    }

    fun onCreateRecommendedPreset() {
        viewModelScope.launch {
            val recommended = packageRepository.packagesFlow.first().filter {
                it.isSystemApp &&
                    it.isInstalledForUser0 &&
                    it.isEnabled &&
                    it.removalTier == RemovalTier.RECOMMENDED
            }
            if (recommended.isEmpty()) {
                _events.send(
                    SnapshotsEvent.ShowMessage(
                        title = "Nothing to Generate",
                        message = "No active Recommended bloatware packages detected.",
                    ),
                )
                return@launch
            }
            val oem = android.os.Build.MANUFACTURER.replaceFirstChar { it.uppercase() }
            packageRepository.savePresetFromSelection(
                name = "$oem Safe Recommended",
                oemTag = oem,
                description = "Auto-generated from active Recommended UAD packages",
                selectedItems = recommended,
                action = PackageActionType.UNINSTALL_USER_0,
            )
            _events.send(
                SnapshotsEvent.ShowMessage(
                    title = "Preset Created",
                    message = "Saved $oem preset with ${recommended.size} Recommended packages.",
                ),
            )
        }
    }

    fun onDeletePreset(presetId: String) {
        viewModelScope.launch {
            packageRepository.deletePreset(presetId)
            _events.send(
                SnapshotsEvent.ShowMessage(
                    title = "Preset Removed",
                    message = "Debloat preset deleted from local storage.",
                ),
            )
        }
    }

    fun onSyncUadFromGitHub() {
        if (syncState.value == UadSyncState.SYNCING) return
        viewModelScope.launch {
            syncState.value = UadSyncState.SYNCING
            packageRepository.syncAllEnabledSources()
                .onSuccess { count ->
                    syncState.value = UadSyncState.SUCCESS
                    _events.send(
                        SnapshotsEvent.ShowMessage(
                            title = "Definitions Synced",
                            message = "Updated $count rules across active sources.",
                        ),
                    )
                }
                .onFailure { err ->
                    syncState.value = UadSyncState.ERROR
                    _events.send(
                        SnapshotsEvent.ShowMessage(
                            title = "Sync Failed",
                            message = err.message ?: "Offline cache preserved",
                            isError = true,
                        ),
                    )
                }
        }
    }
}
