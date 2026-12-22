package com.rootlocalghost.tacet.core.uad.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface DefinitionSourceDao {
    @Query("SELECT * FROM definition_sources ORDER BY priority ASC, name ASC")
    fun observeAll(): Flow<List<DefinitionSourceEntity>>

    @Query("SELECT * FROM definition_sources ORDER BY priority ASC, name ASC")
    suspend fun getAll(): List<DefinitionSourceEntity>

    @Query("SELECT * FROM definition_sources WHERE id = :id")
    suspend fun getById(id: String): DefinitionSourceEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(source: DefinitionSourceEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIfAbsent(sources: List<DefinitionSourceEntity>)

    @Query("UPDATE definition_sources SET isEnabled = :enabled WHERE id = :id")
    suspend fun setEnabled(id: String, enabled: Boolean)

    @Query("UPDATE definition_sources SET ruleCount = :ruleCount, lastUpdatedEpochMs = :updatedAtMs, lastSyncError = :error WHERE id = :id")
    suspend fun updateSyncMetadata(id: String, ruleCount: Int, updatedAtMs: Long, error: String?)

    @Query("UPDATE definition_sources SET lastSyncError = :error WHERE id = :id")
    suspend fun updateSyncError(id: String, error: String?)

    @Query("DELETE FROM definition_sources WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface UadRuleDao {
    @Query("SELECT * FROM uad_rules")
    fun observeAll(): Flow<List<UadRuleEntity>>

    @Query("SELECT COUNT(*) FROM uad_rules")
    suspend fun count(): Int

    @Query("SELECT COUNT(*) FROM uad_rules WHERE sourceId = :sourceId")
    suspend fun countForSource(sourceId: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(rules: List<UadRuleEntity>)

    @Query("DELETE FROM uad_rules WHERE sourceId = :sourceId")
    suspend fun deleteForSource(sourceId: String)

    @Transaction
    suspend fun replaceForSource(sourceId: String, rules: List<UadRuleEntity>) {
        deleteForSource(sourceId)
        if (rules.isNotEmpty()) {
            upsertAll(rules)
        }
    }

    @Query("DELETE FROM uad_rules")
    suspend fun clearAll()
}

@Dao
interface SnapshotDao {
    @Query("SELECT * FROM rollback_snapshots ORDER BY timestampEpochMs DESC")
    fun observeAll(): Flow<List<RollbackSnapshotEntity>>

    @Query("SELECT * FROM rollback_snapshots ORDER BY timestampEpochMs DESC")
    suspend fun getAll(): List<RollbackSnapshotEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(snapshot: RollbackSnapshotEntity): Long

    @Query("DELETE FROM rollback_snapshots WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM rollback_snapshots")
    suspend fun clearAll()
}

@Dao
interface PresetDao {
    @Query("SELECT * FROM debloat_presets ORDER BY createdAtEpochMs DESC")
    fun observeAll(): Flow<List<DebloatPresetEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(preset: DebloatPresetEntity)

    @Query("DELETE FROM debloat_presets WHERE id = :id")
    suspend fun deleteById(id: String)
}
