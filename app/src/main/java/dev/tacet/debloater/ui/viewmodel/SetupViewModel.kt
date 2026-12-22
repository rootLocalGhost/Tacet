package com.rootlocalghost.tacet.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import com.rootlocalghost.tacet.core.shizuku.ShizukuManager
import com.rootlocalghost.tacet.core.shizuku.model.PrivilegeStatus
import com.rootlocalghost.tacet.core.uad.UserPreferencesRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SetupUiState(
    val onboardingCompleted: Boolean? = null,
    val riskAcknowledged: Boolean = false,
    val privilegeStatus: PrivilegeStatus = PrivilegeStatus.Checking,
    val rootFallbackEnabled: Boolean = false,
)

@HiltViewModel
class SetupViewModel @Inject constructor(
    private val shizukuManager: ShizukuManager,
    private val preferencesRepository: UserPreferencesRepository,
) : ViewModel() {

    val uiState: StateFlow<SetupUiState> = combine(
        preferencesRepository.onboardingCompleted,
        preferencesRepository.riskAcknowledged,
        shizukuManager.privilegeStatus,
        preferencesRepository.rootFallbackEnabled,
    ) { completed, riskAck, privilege, rootEnabled ->
        SetupUiState(
            onboardingCompleted = completed,
            riskAcknowledged = riskAck,
            privilegeStatus = privilege,
            rootFallbackEnabled = rootEnabled,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SetupUiState(),
    )

    fun onSetRiskAcknowledged(acknowledged: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setRiskAcknowledged(acknowledged)
        }
    }

    fun onRequestShizukuPermission() {
        shizukuManager.requestShizukuPermission()
    }

    fun onRefreshStatus() {
        viewModelScope.launch {
            shizukuManager.refreshStatus()
        }
    }

    fun onToggleRootFallback(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setRootFallbackEnabled(enabled)
            shizukuManager.setRootFallbackEnabled(enabled)
        }
    }

    fun onCompleteOnboarding(onDone: () -> Unit) {
        viewModelScope.launch {
            preferencesRepository.setOnboardingCompleted(true)
            onDone()
        }
    }
}
