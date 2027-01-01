package com.rootlocalghost.tacet.core.uad.model

import com.rootlocalghost.tacet.core.shizuku.model.PackageActionType
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

enum class RemovalTier(
    val label: String,
    val sortPriority: Int,
    val riskSeverity: Int,
) {
    RECOMMENDED("Recommended", 0, 1),
    ADVANCED("Advanced", 1, 2),
    EXPERT("Expert", 2, 3),
    UNSAFE("Unsafe", 3, 4),
    DEVELOPER("Developer", 4, 5),
    UNKNOWN("Unclassified", 5, 0);

    companion object {
        fun fromRaw(raw: String?): RemovalTier = when (raw?.trim()?.lowercase()) {
            "recommended" -> RECOMMENDED
            "advanced" -> ADVANCED
            "expert" -> EXPERT
            "unsafe" -> UNSAFE
            "developer", "developer_app", "developer app", "trusted" -> DEVELOPER
            else -> UNKNOWN
        }
    }
}

enum class PackageFilterTab(val label: String) {
    ALL("All"),
    RECOMMENDED("Recommended"),
    DISABLED("Disabled"),
    UNINSTALLED("Uninstalled"),
}

enum class RuleConflictPolicy(val label: String, val subtitle: String) {
    STRICTEST_TIER(
        label = "Strictest risk wins",
        subtitle = "When multiple lists classify the same package, prefer the safer/stricter tier (Unsafe > Expert > Advanced > Recommended).",
    ),
    SOURCE_PRIORITY(
        label = "Source priority order",
        subtitle = "Prefer the highest-priority enabled source (UAD-ng first, then community & custom lists).",
    ),
}

enum class PackageSortOrder(val label: String) {
    RISK_TIER("Risk tier"),
    APP_NAME("App name (A–Z)"),
    PACKAGE_NAME("Package ID"),
}

data class FilterState(
    val searchQuery: String = "",
    val selectedTab: PackageFilterTab = PackageFilterTab.ALL,
    val selectedRiskFilter: RemovalTier? = null,
    val sortOrder: PackageSortOrder = PackageSortOrder.RISK_TIER,
    val showSystemOnly: Boolean = false,
    val showUninstalledOrDisabled: Boolean = true,
    val showUncategorized: Boolean = true,
)

@Serializable
data class UadRawEntry(
    val id: String? = null,
    val list: String = "",
    val listCategory: String = "",
    val description: String = "",
    val dependencies: List<String> = emptyList(),
    val neededBy: List<String> = emptyList(),
    val labels: List<String> = emptyList(),
    val removal: String = "",
    val removalTier: String = "",
    val sourceName: String = "",
)

data class PackageRule(
    val id: String,
    val listCategory: String,
    val description: String,
    val removalTier: RemovalTier,
    val dependencies: List<String> = emptyList(),
    val neededBy: List<String> = emptyList(),
    val labels: List<String> = emptyList(),
    val sourceId: String,
    val sourceName: String,
)

data class DefinitionSource(
    val id: String,
    val name: String,
    val description: String,
    val isBuiltIn: Boolean,
    val isEnabled: Boolean,
    val priority: Int,
    val remoteUrl: String?,
    val bundledAssetName: String?,
    val lastUpdatedEpochMs: Long,
    val ruleCount: Int,
    val lastSyncError: String?,
)

data class DebloatPackageItem(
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
    val removalTier: RemovalTier,
    val listCategory: String,
    val description: String,
    val dependencies: List<String>,
    val neededBy: List<String>,
    val labels: List<String>,
    val classifiedBySourceId: String? = null,
    val classifiedBySourceName: String = "Unclassified",
    val matchingSources: List<String> = emptyList(),
)

data class RollbackSnapshotItem(
    val id: Long,
    val packageName: String,
    val appLabel: String,
    val actionTaken: PackageActionType,
    val previousState: String,
    val timestampEpochMs: Long,
    val note: String,
)

@Serializable
data class SnapshotExportEntry(
    val packageName: String,
    val appLabel: String,
    val actionTaken: String,
    val previousState: String,
    val timestampEpochMs: Long,
    val note: String = "",
)

@Serializable
data class SnapshotExportBundle(
    @SerialName("schema_version") val schemaVersion: Int = 1,
    @SerialName("exported_at_epoch_ms") val exportedAtEpochMs: Long,
    val snapshots: List<SnapshotExportEntry>,
)

@Serializable
data class DebloatPresetProfile(
    val id: String,
    val name: String,
    @SerialName("oem_tag") val oemTag: String = "Generic",
    val description: String = "",
    @SerialName("created_at_epoch_ms") val createdAtEpochMs: Long,
    val packages: List<PresetPackageEntry>,
)

@Serializable
data class PresetPackageEntry(
    val packageName: String,
    val action: String, // "UNINSTALL_USER_0" or "DISABLE_FREEZE"
    val removalTier: String = "Recommended",
)

enum class UadSyncState {
    IDLE,
    SYNCING,
    SUCCESS,
    ERROR,
}
