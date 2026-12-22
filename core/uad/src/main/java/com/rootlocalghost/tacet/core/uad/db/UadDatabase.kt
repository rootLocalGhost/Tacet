package com.rootlocalghost.tacet.core.uad.db

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [
        DefinitionSourceEntity::class,
        UadRuleEntity::class,
        RollbackSnapshotEntity::class,
        DebloatPresetEntity::class,
    ],
    version = 2,
    exportSchema = true,
)
abstract class UadDatabase : RoomDatabase() {
    abstract fun definitionSourceDao(): DefinitionSourceDao
    abstract fun uadRuleDao(): UadRuleDao
    abstract fun snapshotDao(): SnapshotDao
    abstract fun presetDao(): PresetDao
}
