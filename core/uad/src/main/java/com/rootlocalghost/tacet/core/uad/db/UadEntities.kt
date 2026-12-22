package com.rootlocalghost.tacet.core.uad.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "definition_sources")
data class DefinitionSourceEntity(
    @PrimaryKey val id: String,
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

@Entity(
    tableName = "uad_rules",
    primaryKeys = ["sourceId", "packageName"],
    indices = [Index(value = ["packageName"])],
)
data class UadRuleEntity(
    val sourceId: String,
    val packageName: String,
    val listCategory: String,
    val description: String,
    val removalTier: String,
    val dependenciesJson: String,
    val neededByJson: String,
    val labelsJson: String,
    val updatedAtEpochMs: Long,
)

@Entity(tableName = "rollback_snapshots")
data class RollbackSnapshotEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val packageName: String,
    val appLabel: String,
    val actionTaken: String,
    val previousState: String,
    val timestampEpochMs: Long,
    val note: String,
)

@Entity(tableName = "debloat_presets")
data class DebloatPresetEntity(
    @PrimaryKey val id: String,
    val name: String,
    val oemTag: String,
    val description: String,
    val packagesJson: String,
    val createdAtEpochMs: Long,
)
