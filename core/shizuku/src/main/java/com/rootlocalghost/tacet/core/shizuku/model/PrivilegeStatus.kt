package com.rootlocalghost.tacet.core.shizuku.model

enum class ExecutionBackend {
    SHIZUKU,
    ROOT,
    NONE,
}

sealed interface PrivilegeStatus {
    val backend: ExecutionBackend
        get() = when (this) {
            is ShizukuReady -> ExecutionBackend.SHIZUKU
            is RootReady -> ExecutionBackend.ROOT
            else -> ExecutionBackend.NONE
        }

    val isOperational: Boolean
        get() = backend != ExecutionBackend.NONE

    data object Checking : PrivilegeStatus
    data object ShizukuNotInstalled : PrivilegeStatus
    data object ShizukuNotRunning : PrivilegeStatus
    data class PermissionRequired(val shouldShowRationale: Boolean) : PrivilegeStatus
    data class ShizukuReady(
        val uid: Int,
        val version: Int,
        val isSui: Boolean,
    ) : PrivilegeStatus

    data class RootReady(val suBanner: String?) : PrivilegeStatus
}
