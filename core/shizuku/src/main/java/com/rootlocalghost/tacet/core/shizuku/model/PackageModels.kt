package com.rootlocalghost.tacet.core.shizuku.model

enum class PackageActionType {
    UNINSTALL_USER_0,
    REINSTALL_USER_0,
    DISABLE_FREEZE,
    ENABLE_UNFREEZE,
}

sealed interface PackageOperationResult {
    data class Success(
        val packageName: String,
        val action: PackageActionType,
        val message: String,
    ) : PackageOperationResult

    data class Failure(
        val packageName: String,
        val action: PackageActionType,
        val reason: String,
        val exitCode: Int = -1,
    ) : PackageOperationResult
}

data class CommandResult(
    val exitCode: Int,
    val stdout: String,
    val stderr: String,
) {
    val isSuccess: Boolean get() = exitCode == 0
}

enum class CriticalSystemCategory(val displayName: String) {
    WEBVIEW("WebView Engine"),
    TRICHROME("Trichrome Library"),
    SYSTEM_UI("System UI"),
    LAUNCHER("Home Launcher"),
    INPUT_METHOD("Input Method / Keyboard"),
    PACKAGE_INSTALLER("Package Installer"),
    CORE_FRAMEWORK("Core Framework / Settings"),
}

data class DependencyGuardrailReport(
    val packageName: String,
    val isSystemCriticalProvider: Boolean,
    val criticalCategories: List<CriticalSystemCategory>,
    val dependentPackages: List<String>,
    val uadDependencies: List<String> = emptyList(),
    val uadNeededBy: List<String> = emptyList(),
    val installedNeededBy: List<String> = emptyList(),
    val sharedUserId: String?,
    val usesLibraries: List<String>,
    val rawExcerpt: String,
) {
    val requiresElevatedConfirmation: Boolean
        get() = isSystemCriticalProvider ||
            criticalCategories.isNotEmpty() ||
            dependentPackages.isNotEmpty() ||
            installedNeededBy.isNotEmpty()
}

data class InstalledPackageRaw(
    val packageName: String,
    val appLabel: String,
    val versionName: String,
    val versionCode: Long,
    val isSystemApp: Boolean,
    val isUpdatedSystemApp: Boolean,
    val isEnabled: Boolean,
    val isInstalledForUser0: Boolean,
    val apkPath: String,
    val targetSdk: Int,
    val minSdk: Int,
    val requestedPermissionsCount: Int,
)
