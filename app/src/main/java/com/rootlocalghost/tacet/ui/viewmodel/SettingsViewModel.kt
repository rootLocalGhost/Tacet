package com.rootlocalghost.tacet.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import com.rootlocalghost.tacet.core.shizuku.ShizukuManager
import com.rootlocalghost.tacet.core.shizuku.model.PrivilegeStatus
import com.rootlocalghost.tacet.core.uad.PackageRepository
import com.rootlocalghost.tacet.core.uad.UserPreferencesRepository
import com.rootlocalghost.tacet.core.uad.model.DefinitionSource
import com.rootlocalghost.tacet.core.uad.model.RuleConflictPolicy
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SettingsUiState(
    val sources: List<DefinitionSource> = emptyList(),
    val conflictPolicy: RuleConflictPolicy = RuleConflictPolicy.STRICTEST_TIER,
    val privilegeStatus: PrivilegeStatus = PrivilegeStatus.Checking,
    val rootFallbackEnabled: Boolean = false,
    val isSyncingAll: Boolean = false,
    val syncingSourceId: String? = null,
) {
    val enabledSourceCount: Int get() = sources.count { it.isEnabled }
    val totalEnabledRules: Int get() = sources.filter { it.isEnabled }.sumOf { it.ruleCount }
}

sealed interface SettingsEvent {
    data class ShowMessage(
        val title: String,
        val message: String,
        val isError: Boolean = false,
    ) : SettingsEvent
}

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val packageRepository: PackageRepository,
    private val preferencesRepository: UserPreferencesRepository,
    private val shizukuManager: ShizukuManager,
) : ViewModel() {

    private val isSyncingAll = MutableStateFlow(false)
    private val syncingSourceId = MutableStateFlow<String?>(null)

    private val _events = Channel<SettingsEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    val uiState: StateFlow<SettingsUiState> = combine(
        packageRepository.definitionSourcesFlow,
        preferencesRepository.ruleConflictPolicy,
        shizukuManager.privilegeStatus,
        preferencesRepository.rootFallbackEnabled,
        combine(isSyncingAll, syncingSourceId) { all, one -> all to one },
    ) { sources, policy, privilege, rootEnabled, syncPair ->
        SettingsUiState(
            sources = sources,
            conflictPolicy = policy,
            privilegeStatus = privilege,
            rootFallbackEnabled = rootEnabled,
            isSyncingAll = syncPair.first,
            syncingSourceId = syncPair.second,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SettingsUiState(),
    )

    fun onToggleRootFallback(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setRootFallbackEnabled(enabled)
        }
    }

    fun onRequestShizukuPermission() {
        shizukuManager.requestShizukuPermission()
    }

    fun onRefreshPrivilegeStatus() {
        viewModelScope.launch {
            shizukuManager.refreshStatus()
        }
    }

    fun onSetConflictPolicy(policy: RuleConflictPolicy) {
        viewModelScope.launch {
            preferencesRepository.setRuleConflictPolicy(policy)
        }
    }

    fun onToggleSourceEnabled(sourceId: String, enabled: Boolean) {
        viewModelScope.launch {
            packageRepository.setSourceEnabled(sourceId, enabled)
        }
    }

    fun onSyncAllSources() {
        if (isSyncingAll.value) return
        viewModelScope.launch {
            isSyncingAll.value = true
            packageRepository.syncAllEnabledSources()
                .onSuccess { total ->
                    _events.send(
                        SettingsEvent.ShowMessage(
                            title = "Lists Updated",
                            message = "Synced $total rules across active sources.",
                        ),
                    )
                }
                .onFailure { err ->
                    _events.send(
                        SettingsEvent.ShowMessage(
                            title = "Sync Failed",
                            message = "Offline cache preserved (${err.message})",
                            isError = true,
                        ),
                    )
                }
            isSyncingAll.value = false
        }
    }

    fun onSyncSource(sourceId: String) {
        if (syncingSourceId.value != null) return
        viewModelScope.launch {
            syncingSourceId.value = sourceId
            packageRepository.syncSource(sourceId)
                .onSuccess { count ->
                    _events.send(
                        SettingsEvent.ShowMessage(
                            title = "Source Updated",
                            message = "Loaded $count rules.",
                        ),
                    )
                }
                .onFailure { err ->
                    _events.send(
                        SettingsEvent.ShowMessage(
                            title = "Source Sync Failed",
                            message = "Offline cache preserved (${err.message})",
                            isError = true,
                        ),
                    )
                }
            syncingSourceId.value = null
        }
    }

    fun onAddCustomRemoteSource(name: String, url: String, description: String) {
        viewModelScope.launch {
            isSyncingAll.value = true
            packageRepository.addCustomRemoteSource(name, url, description)
                .onSuccess { added ->
                    _events.send(
                        SettingsEvent.ShowMessage(
                            title = "Remote List Added",
                            message = "\"${added.name}\" (${added.ruleCount} rules)",
                        ),
                    )
                }
                .onFailure { err ->
                    _events.send(
                        SettingsEvent.ShowMessage(
                            title = "Failed to Add List",
                            message = err.message ?: "Invalid URL or JSON",
                            isError = true,
                        ),
                    )
                }
            isSyncingAll.value = false
        }
    }

    fun onImportCustomJsonSource(name: String, rawJson: String) {
        viewModelScope.launch {
            packageRepository.importCustomJsonSource(name = name, rawJson = rawJson)
                .onSuccess { added ->
                    _events.send(
                        SettingsEvent.ShowMessage(
                            title = "List Imported",
                            message = "\"${added.name}\" (${added.ruleCount} rules)",
                        ),
                    )
                }
                .onFailure { err ->
                    _events.send(
                        SettingsEvent.ShowMessage(
                            title = "Invalid Definition JSON",
                            message = err.message ?: "Could not parse JSON",
                            isError = true,
                        ),
                    )
                }
        }
    }

    fun onDeleteCustomSource(sourceId: String) {
        viewModelScope.launch {
            packageRepository.deleteCustomSource(sourceId)
            _events.send(
                SettingsEvent.ShowMessage(
                    title = "Source Removed",
                    message = "Custom definition list removed.",
                ),
            )
        }
    }
}
